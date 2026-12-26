package com.zapks.saltuk.domain

import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.Coordinates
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

    fun effectiveMethod(s: AppSettings, city: SavedCity) = s.method ?: defaultMethod(city.countryCode)

    fun zone(s: AppSettings, city: SavedCity): ZoneId =
        runCatching { ZoneId.of(s.timezone ?: city.timezone) }.getOrDefault(ZoneId.systemDefault())

    fun compute(city: SavedCity, s: AppSettings, date: LocalDate): DayTimes {
        val params = effectiveMethod(s, city).parameters
        s.fajrAngle?.let { params.fajrAngle = it }
        s.ishaAngle?.let {
            params.ishaAngle = it
            params.ishaInterval = 0 // الزاوية المخصصة تلغي مدة العشاء الثابتة
        }
        params.highLatitudeRule = s.highLatitudeRule
        val dc = DateComponents(date.year, date.monthValue, date.dayOfMonth)
        val pt = PrayerTimes(Coordinates(city.latitude, city.longitude), dc, params)
        val z = zone(s, city)
        // إزاحة دقائق اختيارية لكل صلاة، لمطابقة مسجد الحي
        fun t(d: java.util.Date, prayer: Prayer? = null) =
            ZonedDateTime.ofInstant(d.toInstant(), z).let { if (prayer == null) it else it.plusMinutes(com.zapks.saltuk.ui.PrayerAdjustState.of(prayer.name).toLong()) }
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
