package com.zapks.saltuk.feature.widgets

import android.content.Context
import com.zapks.saltuk.data.SettingsRepository
import com.zapks.saltuk.domain.Prayer
import com.zapks.saltuk.feature.adhan.AdhanNow
import com.zapks.saltuk.domain.PrayerCalculator
import com.zapks.saltuk.localized
import com.zapks.saltuk.notify.NotificationHelper
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntry { fun repo(): SettingsRepository }

data class PrayerLine(val name: String, val time: String)

data class WidgetSnapshot(
    val city: String,
    val nextName: String, val nextTime: String, val nextAtMs: Long,
    val today: List<PrayerLine>, val allTimes: List<ZonedDateTime>,
    /** التاريخ الهجري المختصر: «الأحد، 13 جمادى الآخرة» */
    val dateText: String,
    /** نفسه مع السنة، يُستخدم إن اتسع السطر */
    val dateTextFull: String,
    /** فهرس الصلاة المظللة: المؤذَّن لها الآن، وإلا القادمة. */
    val highlightIndex: Int,
    /** هل يُرفع أذان الآن؟ عندها يُعرض «الآن» بدل عدّاد الصفر. */
    val adhanNow: Boolean,
    /** لحظة بدء الصلاة المظللة، لحساب العدّاد التنازلي. */
    val highlightAtMs: Long
)

/** تاريخ الودجت بالهجري بأسماء الأشهر الصحيحة (جمادى الأولى / جمادى الآخرة)، ومع السنة عند الطلب. */
internal fun widgetDate(date: java.time.LocalDate, ar: Boolean, withYear: Boolean): String {
    val day = com.zapks.saltuk.ui.hijriDayMonth(date, ar)
    val wd = com.zapks.saltuk.ui.weekdayName(date, ar)
    if (!withYear) return if (ar) "$wd، $day" else "$wd, $day"
    val year = com.zapks.saltuk.ui.hijriYear(date, ar)
    return if (ar) "$wd، $day $year هـ" else "$wd, $day $year AH"
}

object WidgetData {
    private val fmt = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)

    suspend fun load(base: Context): WidgetSnapshot? {
        val ctx = localized(base)
        val repo = EntryPointAccessors.fromApplication(base.applicationContext, WidgetEntry::class.java).repo()
        val city = repo.currentCity() ?: return null
        val s = repo.settings.first()
        // الودجت قد يُحدَّث بلا تشغيل الشاشة: نضبط نظام الساعة من الإعداد نفسه
        val ar = s.language == "ar"
        com.zapks.saltuk.ui.TimeFormatState.use24 = s.timeFormat == com.zapks.saltuk.domain.TimeFormat.TWENTY_FOUR ||
            (s.timeFormat == com.zapks.saltuk.domain.TimeFormat.SYSTEM && android.text.format.DateFormat.is24HourFormat(base))
        val now = ZonedDateTime.now()
        val z = PrayerCalculator.zone(s, city)
        val today = PrayerCalculator.compute(city, s, now.withZoneSameInstant(z).toLocalDate())
        val tomorrow = PrayerCalculator.compute(city, s, now.withZoneSameInstant(z).toLocalDate().plusDays(1))
        val (np, nt) = PrayerCalculator.next(city, s, now)
        val order = listOf(Prayer.FAJR, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA)
        val nowZ = now.withZoneSameInstant(z)
        val todayTimes = order.map { today.times.getValue(it) }
        // الصلاة التي يُؤذَّن لها الآن (تكتبها خدمة الأذان) تُظلَّل حتى ينتهي صوتها
        val activeOrdinal = AdhanNow.active(base)?.let { name -> order.indexOfFirst { it.name == name } }?.takeIf { it >= 0 }
        val hl = WidgetLogic.highlightIndex(todayTimes, nowZ, activeOrdinal)
        return WidgetSnapshot(
            city = city.nameAr.takeIf { ar } ?: city.name,
            nextName = NotificationHelper.prayerName(ctx, np), nextTime = com.zapks.saltuk.ui.formatTime(nt, ar), nextAtMs = nt.toInstant().toEpochMilli(),
            today = order.map { PrayerLine(NotificationHelper.prayerName(ctx, it), com.zapks.saltuk.ui.formatTime(today.times.getValue(it), ar)) },
            allTimes = (today.times.values + tomorrow.times.values).toList(),
            highlightIndex = hl,
            adhanNow = activeOrdinal != null,
            highlightAtMs = todayTimes[hl].toInstant().toEpochMilli(),
            dateText = widgetDate(now.withZoneSameInstant(z).toLocalDate(), ar, false),
            dateTextFull = widgetDate(now.withZoneSameInstant(z).toLocalDate(), ar, true)
        )
    }
}
