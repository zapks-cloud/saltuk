package com.zapks.saltuk.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.zapks.saltuk.data.SavedCity
import com.zapks.saltuk.domain.AppSettings
import com.zapks.saltuk.domain.Prayer
import com.zapks.saltuk.domain.PrayerCalculator
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.ZonedDateTime
import javax.inject.Inject
import javax.inject.Singleton

/** يجدول تنبيهاً واحداً للصلاة القادمة، وبعد إطلاقه يُجدول الذي يليه. */
@Singleton
class AlarmScheduler @Inject constructor(@ApplicationContext private val ctx: Context) {
    private val am get() = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExact(): Boolean = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()

    private data class Cand(val prayer: Prayer, val at: ZonedDateTime, val advance: Int, val reminder: Boolean)

    fun schedule(city: SavedCity, s: AppSettings, from: ZonedDateTime = ZonedDateTime.now()) {
        val z = PrayerCalculator.zone(s, city)
        val today = from.withZoneSameInstant(z).toLocalDate()
        var best: Cand? = null
        for (offset in 0..2) {
            val day = PrayerCalculator.compute(city, s, today.plusDays(offset.toLong()))
            for (p in Prayer.values()) {
                val t = day.times.getValue(p)
                val a = s.alerts.getValue(p)
                if (a.enabled) {
                    val fire = t.minusMinutes(a.advanceMinutes.toLong())
                    if (fire.isAfter(from) && (best == null || fire.isBefore(best.at))) best = Cand(p, fire, a.advanceMinutes, false)
                }
                // تنبيه «بقرب الأذان»: يُجدول بجانب تنبيه وقت الصلاة
                val r = s.reminders[p]
                if (r != null && r.on && p != Prayer.SUNRISE) {
                    val fire = t.minusMinutes(r.minutes.toLong())
                    if (fire.isAfter(from) && (best == null || fire.isBefore(best.at))) best = Cand(p, fire, r.minutes, true)
                }
            }
            if (best != null) break
        }
        val pi = pending(best?.prayer, best?.advance ?: 0, best?.reminder ?: false)
        am.cancel(pi)
        val b = best ?: return
        val at = b.at.toInstant().toEpochMilli()
        if (canScheduleExact()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
    }

    private fun pending(p: Prayer?, advance: Int, reminder: Boolean = false): PendingIntent {
        val i = Intent(ctx, PrayerAlarmReceiver::class.java).putExtra("advance", advance).putExtra("reminder", reminder)
        p?.let { i.putExtra("prayer", it.name) }
        // طلب واحد ثابت حتى يحل الجديد محل القديم
        return PendingIntent.getBroadcast(ctx, 7, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }
}
