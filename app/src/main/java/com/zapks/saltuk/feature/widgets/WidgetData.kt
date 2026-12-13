package com.zapks.saltuk.feature.widgets

import android.content.Context
import com.zapks.saltuk.data.SettingsRepository
import com.zapks.saltuk.domain.Prayer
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
    val today: List<PrayerLine>, val allTimes: List<ZonedDateTime>, val dateText: String,
    /** فهرس الصلاة الحالية في [today]: التظليل يتبع الوقت، لا الصلاة القادمة. */
    val currentIndex: Int?
)

object WidgetData {
    private val fmt = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)

    suspend fun load(base: Context): WidgetSnapshot? {
        val ctx = localized(base)
        val repo = EntryPointAccessors.fromApplication(base.applicationContext, WidgetEntry::class.java).repo()
        val city = repo.currentCity() ?: return null
        val s = repo.settings.first()
        val now = ZonedDateTime.now()
        val z = PrayerCalculator.zone(s, city)
        val today = PrayerCalculator.compute(city, s, now.withZoneSameInstant(z).toLocalDate())
        val tomorrow = PrayerCalculator.compute(city, s, now.withZoneSameInstant(z).toLocalDate().plusDays(1))
        val (np, nt) = PrayerCalculator.next(city, s, now)
        val order = listOf(Prayer.FAJR, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA)
        val nowZ = now.withZoneSameInstant(z)
        val todayTimes = order.map { today.times.getValue(it) }
        return WidgetSnapshot(
            city = city.nameAr.takeIf { s.language == "ar" } ?: city.name,
            nextName = NotificationHelper.prayerName(ctx, np), nextTime = nt.format(fmt), nextAtMs = nt.toInstant().toEpochMilli(),
            today = order.map { PrayerLine(NotificationHelper.prayerName(ctx, it), today.times.getValue(it).format(fmt)) },
            allTimes = (today.times.values + tomorrow.times.values).toList(),
            currentIndex = WidgetLogic.currentIndex(todayTimes, nowZ),
            dateText = if (s.language == "ar") DateTimeFormatter.ofPattern("EEEE، d MMMM", Locale.forLanguageTag("ar-u-nu-latn")).format(now.withZoneSameInstant(z))
                       else DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.ENGLISH).format(now.withZoneSameInstant(z))
        )
    }
}
