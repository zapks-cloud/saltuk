package com.zapks.saltuk.feature.dhikr

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.zapks.saltuk.MainActivity
import com.zapks.saltuk.R
import com.zapks.saltuk.feature.Phase2Settings
import com.zapks.saltuk.localized
import java.time.LocalDateTime
import java.time.ZoneId

/** تذكير يومي للأذكار صباحاً ومساءً بالوقت الذي يحدده المستخدم. */
object DhikrReminders {
    private const val CH = "dhikr_reminder"

    fun nextFire(now: LocalDateTime, hm: Pair<Int, Int>): LocalDateTime {
        var t = now.withHour(hm.first).withMinute(hm.second).withSecond(0).withNano(0)
        if (!t.isAfter(now)) t = t.plusDays(1)
        return t
    }

    private fun pi(ctx: Context, evening: Boolean) = PendingIntent.getBroadcast(ctx, if (evening) 21 else 20,
        Intent(ctx, DhikrReminderReceiver::class.java).putExtra("evening", evening), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    fun schedule(ctx: Context, p2: Phase2Settings) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        ctx.getSharedPreferences("dhikr_rem", Context.MODE_PRIVATE).edit()
            .putBoolean("m_on", p2.dhikrMorningOn).putString("m_t", p2.dhikrMorningTime)
            .putBoolean("e_on", p2.dhikrEveningOn).putString("e_t", p2.dhikrEveningTime).apply()
        for (evening in listOf(false, true)) {
            val on = if (evening) p2.dhikrEveningOn else p2.dhikrMorningOn
            val time = if (evening) p2.dhikrEveningTime else p2.dhikrMorningTime
            val p = pi(ctx, evening)
            am.cancel(p)
            if (!on) continue
            val hm = Phase2Settings.parseHm(time) ?: continue
            val at = nextFire(LocalDateTime.now(), hm).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p)
        }
    }

    fun notify(base: Context, evening: Boolean) {
        val ctx = localized(base)
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        if (Build.VERSION.SDK_INT >= 26) ctx.getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel(CH, ctx.getString(R.string.channel_dhikr), NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(ctx, 4, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = NotificationCompat.Builder(ctx, CH).setSmallIcon(R.drawable.ic_stat_prayer)
            .setContentTitle(ctx.getString(if (evening) R.string.dhikr_reminder_evening else R.string.dhikr_reminder_morning))
            .setContentIntent(open).setAutoCancel(true).build()
        NotificationManagerCompat.from(ctx).notify(if (evening) 4212 else 4211, n)
    }
}

class DhikrReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val evening = intent.getBooleanExtra("evening", false)
        DhikrReminders.notify(context, evening)
        // جدولة اليوم التالي بالأوقات المخزّنة
        val sp = context.getSharedPreferences("dhikr_rem", Context.MODE_PRIVATE)
        DhikrReminders.schedule(context, Phase2Settings(
            dhikrMorningOn = sp.getBoolean("m_on", false), dhikrMorningTime = sp.getString("m_t", "06:00") ?: "06:00",
            dhikrEveningOn = sp.getBoolean("e_on", false), dhikrEveningTime = sp.getString("e_t", "18:00") ?: "18:00"))
    }
}
