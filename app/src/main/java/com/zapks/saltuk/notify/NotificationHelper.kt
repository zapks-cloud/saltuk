package com.zapks.saltuk.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.zapks.saltuk.MainActivity
import com.zapks.saltuk.R
import com.zapks.saltuk.domain.AlertType
import com.zapks.saltuk.domain.Prayer

object NotificationHelper {
    private fun channelId(t: AlertType) = "prayer_${t.name.lowercase()}"

    fun createChannels(base: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val ctx = com.zapks.saltuk.localized(base)
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(channelId(AlertType.NOTIFICATION),
            ctx.getString(R.string.channel_notification), NotificationManager.IMPORTANCE_DEFAULT).apply { setSound(null, null) })
        nm.createNotificationChannel(NotificationChannel(channelId(AlertType.SOUND),
            ctx.getString(R.string.channel_sound), NotificationManager.IMPORTANCE_HIGH))
        nm.createNotificationChannel(NotificationChannel(channelId(AlertType.SILENT),
            ctx.getString(R.string.channel_silent), NotificationManager.IMPORTANCE_LOW).apply { setSound(null, null) })
    }

    fun prayerName(ctx: Context, p: Prayer): String = ctx.getString(
        when (p) {
            Prayer.FAJR -> R.string.prayer_fajr
            Prayer.SUNRISE -> R.string.prayer_sunrise
            Prayer.DHUHR -> R.string.prayer_dhuhr
            Prayer.ASR -> R.string.prayer_asr
            Prayer.MAGHRIB -> R.string.prayer_maghrib
            Prayer.ISHA -> R.string.prayer_isha
        }
    )

    fun show(base: Context, prayer: Prayer, type: AlertType, advance: Int, city: String) {
        val ctx = com.zapks.saltuk.localized(base)
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val name = prayerName(ctx, prayer)
        // الشروق ليس صلاة: نص الإشعار لا يقول «صلاة الشروق»
        val text = when {
            prayer == Prayer.SUNRISE -> ctx.getString(R.string.notif_text_sunrise)
            advance > 0 -> ctx.getString(R.string.notif_text_before, advance, name)
            else -> ctx.getString(R.string.notif_text_now, name)
        }
        val open = android.app.PendingIntent.getActivity(
            ctx, 0, android.content.Intent(ctx, MainActivity::class.java),
            android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT
        )
        val b = NotificationCompat.Builder(ctx, channelId(type))
            .setSmallIcon(R.drawable.ic_stat_prayer)
            .setContentTitle(name)
            .setContentText("$text - $city")
            .setContentIntent(open)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
        when (type) {
            AlertType.SOUND -> b.setPriority(NotificationCompat.PRIORITY_HIGH).setDefaults(NotificationCompat.DEFAULT_SOUND)
            AlertType.NOTIFICATION -> b.setPriority(NotificationCompat.PRIORITY_DEFAULT)
            AlertType.SILENT -> b.setPriority(NotificationCompat.PRIORITY_LOW).setSilent(true)
        }
        NotificationManagerCompat.from(ctx).notify(prayer.ordinal + 100, b.build())
    }
}
