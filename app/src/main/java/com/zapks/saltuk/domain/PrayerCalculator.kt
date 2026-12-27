package com.zapks.saltuk.domain

import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.CalculationParameters
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.Madhab
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import com.zapks.saltuk.data.SavedCity
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

data class DayTimes(val date: LocalDate, val times: Map<Prayer, ZonedDateTime>)

/** حساب المواقيت محلياً بمكتبة Adhan، دون أي اتصال بالإنترنت. */
object PrayerCalculator {

    /** طريقة افتراضية حسب دولة المدينة عندما لا يختار المستخدم طريقة. */
    fun defaultMethod(countryCode: String): CalculationMethod = when (countryCode) {
        "SA", "YE" -> CalculationMethod.UMM_AL_QURA
        "EG", "SD", "LY", "SY", "LB", "IQ", "DZ", "TN" -> CalculationMethod.EGYPTIAN
        "PK", "IN", "BD", "AF" -> CalculationMethod.KARACHI
        "AE", "OM" -> CalculationMethod.DUBAI
        "KW", "BH" -> CalculationMethod.KUWAIT
        "QA" -> CalculationMethod.QATAR
        "SG", "MY", "ID", "BN" -> CalculationMethod.SINGAPORE
        "US", "CA" -> CalculationMethod.NORTH_AMERICA
        else -> CalculationMethod.MUSLIM_WORLD_LEAGUE
    }

    /** المرجع التلقائي حسب الدولة: المغرب يتبع الأوقاف. */
    fun defaultAuthority(countryCode: String): String? =
        if (countryCode == "MA") Authorities.MA_HABOUS else null

    /** المرجع الفعلي: اختيار المستخدم، وإلا التلقائي حين لم يختر طريقة حساب. */
    fun effectiveAuthority(s: AppSettings, city: SavedCity): String? =
        s.authority ?: if (s.method == null) defaultAuthority(city.countryCode) else null

    /**
     * هوامش الأوقاف المغربية بالدقائق، مقيسة على الجدول المطبوع للدار البيضاء
     * في 16 تاريخاً بين 27 أغسطس و31 ديسمبر 2026: الشروق قبل الأفق، الظهر بعد
     * الزوال، والعصر بمعامل ظل 1. الفجر والعشاء على 19° و17° بلا هامش.
     * الهوامش هنا للمرجع وحده، وإزاحة المستخدم تُضاف فوقها.
     */
    val MA_HABOUS_MARGINS: Map<Prayer, Int> = mapOf(
        Prayer.FAJR to 0, Prayer.SUNRISE to -3, Prayer.DHUHR to 5,
        Prayer.ASR to 1, Prayer.MAGHRIB to 5, Prayer.ISHA to 0
    )

    fun effectiveMethod(s: AppSettings, city: SavedCity) = s.method ?: defaultMethod(city.countryCode)

    /** المنطقتان الزمنيتان المغربيتان وحدهما: قاعدة المغرب المؤرخة لا تُطبَّق على غيرهما. */
    private val MA_ZONES = setOf("Africa/Casablanca", "Africa/El_Aaiun")

    /**
     * المغرب المدني: من 20 سبتمبر 2026 الساعة 02:00 بتوقيت +01 (أي 01:00Z) صار على UTC+0 بلا توقيت صيفي.
     * المصدر: قاعدة IANA (ملف africa) ومرسوم 2.26.530. قبل هذا التاريخ يبقى الحكم لقاعدة توقيت الجهاز،
     * وإن كانت قاعدة الجهاز تعطي UTC+0 أصلاً فلا تغيير. لا يمس هذا أي مدينة خارج المنطقتين المغربيتين.
     */
    private val MA_UTC0_FROM: java.time.Instant = java.time.Instant.parse("2026-09-20T01:00:00Z")

    /** منطقة العرض الفعلية للحظة معينة: قاعدة الجهاز، إلا إن كانت متأخرة عن قاعدة المغرب المؤرخة. */
    fun displayZoneAt(base: ZoneId, at: java.time.Instant): ZoneId =
        if (base.id in MA_ZONES && !at.isBefore(MA_UTC0_FROM) && base.rules.getOffset(at).totalSeconds != 0) {
            java.time.ZoneOffset.UTC
        } else base

    private fun baseZone(s: AppSettings, city: SavedCity): ZoneId =
        runCatching { ZoneId.of(s.timezone ?: city.timezone) }.getOrDefault(ZoneId.systemDefault())

    fun zone(s: AppSettings, city: SavedCity): ZoneId =
        displayZoneAt(baseZone(s, city), java.time.Instant.now())

    /** معاملات الحساب: مرجع الأوقاف إن كان متبعاً، وإلا طريقة الحساب، ثم الزوايا المخصصة. */
    fun parameters(s: AppSettings, city: SavedCity): CalculationParameters {
        val auth = effectiveAuthority(s, city)
        val params = if (auth == Authorities.MA_HABOUS) {
            CalculationMethod.OTHER.parameters.also {
                it.fajrAngle = 19.0
                it.ishaAngle = 17.0
                it.ishaInterval = 0
                it.madhab = Madhab.SHAFI
            }
        } else effectiveMethod(s, city).parameters
        s.fajrAngle?.let { params.fajrAngle = it }
        s.ishaAngle?.let {
            params.ishaAngle = it
            params.ishaInterval = 0 // الزاوية المخصصة تلغي مدة العشاء الثابتة
        }
        params.highLatitudeRule = s.highLatitudeRule
        return params
    }

    fun compute(city: SavedCity, s: AppSettings, date: LocalDate): DayTimes {
        val params = parameters(s, city)
        val auth = effectiveAuthority(s, city)
        val dc = DateComponents(date.year, date.monthValue, date.dayOfMonth)
        val pt = PrayerTimes(Coordinates(city.latitude, city.longitude), dc, params)
        val base = baseZone(s, city)
        // هامش المرجع + إزاحة اختيارية للمستخدم، لكل صلاة
        fun t(d: java.util.Date, prayer: Prayer? = null) = ZonedDateTime.ofInstant(d.toInstant(), displayZoneAt(base, d.toInstant())).let {
            if (prayer == null) it else it.plusMinutes(
                ((if (auth == Authorities.MA_HABOUS) MA_HABOUS_MARGINS[prayer] ?: 0 else 0) +
                    com.zapks.saltuk.ui.PrayerAdjustState.of(prayer.name)).toLong()
            )
        }
        return DayTimes(
            date,
            mapOf(
                Prayer.FAJR to t(pt.fajr, Prayer.FAJR), Prayer.SUNRISE to t(pt.sunrise, Prayer.SUNRISE), Prayer.DHUHR to t(pt.dhuhr, Prayer.DHUHR),
                Prayer.ASR to t(pt.asr, Prayer.ASR), Prayer.MAGHRIB to t(pt.maghrib, Prayer.MAGHRIB), Prayer.ISHA to t(pt.isha, Prayer.ISHA)
            )
        )
    }

    /** الصلاة القادمة بعد لحظة معينة (قد تكون فجر الغد). */
    fun next(city: SavedCity, s: AppSettings, now: ZonedDateTime): Pair<Prayer, ZonedDateTime> {
        val z = zone(s, city)
        val today = now.withZoneSameInstant(z).toLocalDate()
        for (offset in 0..1) {
            val day = compute(city, s, today.plusDays(offset.toLong()))
            val order = listOf(Prayer.FAJR, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA)
            order.firstOrNull { day.times.getValue(it).isAfter(now) }?.let { return it to day.times.getValue(it) }
        }
        val d = compute(city, s, today.plusDays(2))
        return Prayer.FAJR to d.times.getValue(Prayer.FAJR)
    }
}
