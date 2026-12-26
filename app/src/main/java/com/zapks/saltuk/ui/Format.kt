package com.zapks.saltuk.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import com.zapks.saltuk.R
import com.zapks.saltuk.data.SavedCity
import com.zapks.saltuk.domain.Prayer
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoField
import java.util.Locale

@Composable
fun isArabic(): Boolean = LocalConfiguration.current.locales[0].language == "ar"

/** يطبّق نظام الأرقام المختار (لاتيني افتراضياً) عبر المنسّق الموحد DigitFormatter. */
fun String.localDigits(@Suppress("UNUSED_PARAMETER") ar: Boolean): String = digits(this)

fun formatTime(t: ZonedDateTime, ar: Boolean): String {
    // صيغة واحدة لكل الشاشات والإشعارات والودجات، تُقرأ من الإعداد الموحد
    if (TimeFormatState.use24) return "%02d:%02d".format(Locale.ENGLISH, t.hour, t.minute).localDigits(ar)
    val h = (t.hour % 12).let { if (it == 0) 12 else it }
    val period = if (ar) (if (t.hour < 12) "ص" else "م") else (if (t.hour < 12) "AM" else "PM")
    return "%02d:%02d %s".format(Locale.ENGLISH, h, t.minute, period).localDigits(ar)
}

fun formatCountdown(totalSeconds: Long, ar: Boolean): String {
    val s = totalSeconds.coerceAtLeast(0)
    return "%02d:%02d:%02d".format(Locale.ENGLISH, s / 3600, (s % 3600) / 60, s % 60).localDigits(ar)
}

private val hijriAr = listOf("محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة")
private val hijriEn = listOf("Muharram", "Safar", "Rabi' al-awwal", "Rabi' al-thani", "Jumada al-awwal", "Jumada al-thani", "Rajab", "Sha'ban", "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah")

/** التاريخ الهجري (أم القرى) كنص مثل: ١٥ رمضان ١٤٤٦ هـ */
fun hijriString(date: LocalDate, ar: Boolean): String {
    val h = HijrahDate.from(date.plusDays(HijriOffsetState.days.toLong()))
    val m = (if (ar) hijriAr else hijriEn)[h.get(ChronoField.MONTH_OF_YEAR) - 1]
    val suffix = if (ar) "هـ" else "AH"
    return "${h.get(ChronoField.DAY_OF_MONTH)} $m ${h.get(ChronoField.YEAR)} $suffix".localDigits(ar)
}


/** اليوم والشهر الهجريان فقط، بأسماء الأشهر الصحيحة: 13 جمادى الآخرة */
fun hijriDayMonth(date: LocalDate, ar: Boolean): String {
    val h = HijrahDate.from(date.plusDays(HijriOffsetState.days.toLong()))
    val m = (if (ar) hijriAr else hijriEn)[h.get(ChronoField.MONTH_OF_YEAR) - 1]
    return "${h.get(ChronoField.DAY_OF_MONTH)} $m".localDigits(ar)
}

/** السنة الهجرية وحدها: 1447 */
fun hijriYear(date: LocalDate, ar: Boolean): String =
    HijrahDate.from(date.plusDays(HijriOffsetState.days.toLong())).get(ChronoField.YEAR).toString().localDigits(ar)

/** اسم اليوم: الأحد / Sunday */
fun weekdayName(date: LocalDate, ar: Boolean): String =
    DateTimeFormatter.ofPattern("EEEE", if (ar) Locale("ar") else Locale.ENGLISH).format(date).localDigits(ar)

fun gregorianString(date: LocalDate, ar: Boolean, pattern: String = "EEEE d MMMM yyyy"): String {
    val loc = if (ar) Locale("ar") else Locale.ENGLISH
    return DateTimeFormatter.ofPattern(pattern, loc).format(date).localDigits(ar)
}

fun prayerNameRes(p: Prayer): Int = when (p) {
    Prayer.FAJR -> R.string.prayer_fajr
    Prayer.SUNRISE -> R.string.prayer_sunrise
    Prayer.DHUHR -> R.string.prayer_dhuhr
    Prayer.ASR -> R.string.prayer_asr
    Prayer.MAGHRIB -> R.string.prayer_maghrib
    Prayer.ISHA -> R.string.prayer_isha
}

fun cityName(c: SavedCity, ar: Boolean) = cityDisplayName(c.nameAr, c.name, ar, c.countryCode)

fun countryName(cc: String, ar: Boolean): String =
    Locale("", cc).getDisplayCountry(if (ar) Locale("ar") else Locale.ENGLISH)
