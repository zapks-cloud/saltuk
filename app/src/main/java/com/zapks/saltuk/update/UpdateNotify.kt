package com.zapks.saltuk.update

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.zapks.saltuk.BuildConfig
import com.zapks.saltuk.MainActivity
import com.zapks.saltuk.R

/**
 * قواعد إشعار التحديث، خالصة بلا Android لتُختبر:
 * إشعار واحد لكل إصدار أحدث، ولا إشعار للإصدار المثبّت ولا لإصدار أقدم.
 */
object UpdateNotifyRules {
    fun shouldNotify(remote: String, local: String = BuildConfig.VERSION_NAME, lastNotified: String?): Boolean {
        if (!Updater.isNewer(remote, local)) return false
        val remoteParts = Updater.parseVersion(remote)
        val notifiedParts = lastNotified?.let { Updater.parseVersion(it) }
        return notifiedParts == null || notifiedParts != remoteParts
    }
}

/**
 * إشعار «يتوفر تحديث»: قناة مستقلة عن قنوات الأذان والصلوات،
 * والضغط عليه يفتح صفحة التحديث داخل التطبيق، ولا يثبّت شيئاً تلقائياً.
 */
object UpdateNotify {
    const val CHANNEL = "app_update"
    const val NOTIF_ID = 4401
    private const val PREFS = "boot"
    private const val KEY_NOTIFIED = "update_notified_version"

    /** يفحص آخر إصدار، ويُشعر مرة واحدة فقط لكل إصدار أحدث. يعيد رقم الإصدار إن أشعر. */
    suspend fun checkAndNotify(ctx: Context): String? {
        val info = runCatching { Updater.fetchLatest() }.getOrNull() ?: return null
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val last = prefs.getString(KEY_NOTIFIED, null)
        if (!UpdateNotifyRules.shouldNotify(info.version, BuildConfig.VERSION_NAME, last)) return null
        runCatching { show(ctx, info.version) }
        prefs.edit().putString(KEY_NOTIFIED, info.version).apply()
        return info.version
    }

    private fun show(ctx: Context, version: String) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, ctx.getString(R.string.update_notif_channel), NotificationManager.IMPORTANCE_DEFAULT)
                    .apply { setShowBadge(true) }
            )
        }
        val open = PendingIntent.getActivity(
            ctx, 4411,
            Intent(ctx, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_OPEN_UPDATE, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_prayer)
            .setContentTitle(ctx.getString(R.string.update_notif_title, version))
            .setContentText(ctx.getString(R.string.update_notif_body))
            .setStyle(NotificationCompat.BigTextStyle().bigText(ctx.getString(R.string.update_notif_body)))
            .setAutoCancel(true)
            .setContentIntent(open)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        nm.notify(NOTIF_ID, n)
    }
}
