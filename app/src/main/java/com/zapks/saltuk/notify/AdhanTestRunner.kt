package com.zapks.saltuk.notify

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.zapks.saltuk.R
import com.zapks.saltuk.domain.Prayer
import com.zapks.saltuk.feature.adhan.AdhanManifest
import com.zapks.saltuk.feature.adhan.AdhanPlayerService
import com.zapks.saltuk.localized
import com.zapks.saltuk.ui.theme.Teal

/**
 * تجربة الأذان من الإعدادات: تُظهر الإشعار فوراً، تنتظر عشر ثوانٍ مع عدّاد،
 * ثم تشغّل الأذان وتفتح شاشة التنبيه كما في صلاة حقيقية، ثم تتوقف وحدها.
 * لا تلمس مواعيد الصلاة ولا حالة «آخر تنبيه».
 */
object AdhanTestRunner {
    const val COUNTDOWN_SECONDS = 10
    private const val TEST_CHANNEL = "adhan_test"
    private const val TEST_NOTIF_ID = 4302

    /** إشعار التجربة الفوري. */
    fun notify(ctx0: Context, prayer: Prayer): String {
        val ctx = localized(ctx0)
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(
                NotificationChannel(TEST_CHANNEL, ctx.getString(R.string.adhan_test_title), NotificationManager.IMPORTANCE_HIGH)
                    .apply { setSound(null, null) }
            )
        }
        val name = NotificationHelper.prayerName(ctx, prayer)
        // زر الإيقاف في إشعار التجربة موجود دائماً، حتى لو كان قفل الشاشة مفعّلاً
        val stop = PendingIntent.getService(
            ctx, 22,
            Intent(ctx, AdhanPlayerService::class.java).setAction(AdhanPlayerService.ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(ctx, TEST_CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_prayer)
            .setContentTitle(name)
            .setContentText(ctx.resources.getQuantityString(R.plurals.adhan_test_countdown_pl, COUNTDOWN_SECONDS, COUNTDOWN_SECONDS))
            // الطابع الزمني الذي يرسمه النظام بجانب العنوان يظهر بالإنجليزية («• now»)
            // على نظام لغته غير عربية، والعدّاد نفسه يغني عنه
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setOngoing(true)
            .addAction(0, ctx.getString(R.string.adhan_stop), stop)
            .build()
        nm.notify(TEST_NOTIF_ID, n)
        return name
    }

    /** يبدأ التجربة بعد العدّاد. */
    fun start(ctx: Context, prayer: Prayer) {
        val ctx2 = localized(ctx)
        val item = AdhanManifest.load(ctx2).firstOrNull()
        val nm = ctx2.getSystemService(NotificationManager::class.java)
        nm.cancel(TEST_NOTIF_ID)
        if (item == null) return
        // اختبار: لا يمسّ مواعيد الصلاة ولا حالة آخر تنبيه
        AdhanPlayerService.play(ctx2, item.id, prayer, preview = false, test = true)
    }
}
