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

    private companion object { const val REQUEST_BASE = 100 }

    /**
     * يجدول كل صلوات الأيام الثلاثة القادمة، كل واحدة بطلب مستقل.
     * لم تعد السلسلة تعتمد على وصول تنبيه واحد: فقدان رابط لم يُسقط بقية الصلوات.
     */
    fun schedule(city: SavedCity, s: AppSettings, from: ZonedDateTime = ZonedDateTime.now()) {
        val z = PrayerCalculator.zone(s, city)
        val today = from.withZoneSameInstant(z).toLocalDate()
        // إلغاء الطلب القديم المفرد من الإصدارات السابقة
        am.cancel(legacyPending())
        for (offset in 0..2) {
            val day = PrayerCalculator.compute(city, s, today.plusDays(offset.toLong()))
            for (p in Prayer.values()) {
                val t = day.times.getValue(p)
                val a = s.alerts.getValue(p)
                if (a.enabled) {
                    val fire = t.minusMinutes(a.advanceMinutes.toLong())
                    if (fire.isAfter(from)) set(fire, p, a.advanceMinutes, false)
                }
                val r = s.reminders[p]
                if (r != null && r.on && p != Prayer.SUNRISE) {
                    val fire = t.minusMinutes(r.minutes.toLong())
                    if (fire.isAfter(from)) set(fire, p, r.minutes, true)
                }
            }
        }
    }

    private fun set(at: ZonedDateTime, prayer: Prayer, advance: Int, reminder: Boolean) {
        val pi = pending(prayer, advance, reminder)
        val ms = at.toInstant().toEpochMilli()
        if (canScheduleExact()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pi)
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pi)
    }

    private fun pending(p: Prayer, advance: Int, reminder: Boolean = false): PendingIntent {
        val i = Intent(ctx, PrayerAlarmReceiver::class.java).putExtra("advance", advance).putExtra("reminder", reminder)
        i.putExtra("prayer", p.name)
        val code = REQUEST_BASE + p.ordinal * 2 + if (reminder) 1 else 0
        return PendingIntent.getBroadcast(ctx, code, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun legacyPending(): PendingIntent =
        PendingIntent.getBroadcast(
            ctx, 7, Intent(ctx, PrayerAlarmReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
}
