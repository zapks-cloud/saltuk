package com.zapks.saltuk.notify

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat

/**
 * حالة الجهاز التي يعتمد عليها وصول التنبيه في الوقت: أذونات المنبه الدقيق،
 * استثناء البطارية، وأهلية الإشعارات. كل شرط غير محقق يُصلح من شاشته في النظام.
 */
object SystemReadiness {

    fun exactAlarmsAllowed(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < 31 ||
            (ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager).canScheduleExactAlarms()

    fun batteryUnrestricted(ctx: Context): Boolean {
        val pm = ctx.getSystemService(Context.POWER_SERVICE) as PowerManager
        return pm.isIgnoringBatteryOptimizations(ctx.packageName)
    }

    fun notificationsEnabled(ctx: Context): Boolean =
        NotificationManagerCompat.from(ctx).areNotificationsEnabled()

    /** إذن التنبيه بملء الشاشة (أندرويد 14+). ما دون ذلك يُعدّ متاحاً. */
    fun fullScreenAllowed(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < 34 || ctx.getSystemService(android.app.NotificationManager::class.java).canUseFullScreenIntent()

    fun openFullScreenSettings(ctx: Context): Boolean = openChain(ctx, buildList {
        if (Build.VERSION.SDK_INT >= 34)
            add(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:${ctx.packageName}")))
        add(appDetails(ctx))
    })

    /** هل يمكن أن يصل التنبيه في وقته الآن؟ */
    fun allGood(ctx: Context): Boolean =
        exactAlarmsAllowed(ctx) && batteryUnrestricted(ctx) && notificationsEnabled(ctx)

    /** أول نيّة يمكن فتحها فعلاً، بلا استثناءات صامتة. */
    fun <T> firstResolvable(items: List<T>, canResolve: (T) -> Boolean): T? =
        items.firstOrNull { runCatching { canResolve(it) }.getOrDefault(false) }

    /** يفتح أول شاشة متاحة من السلسلة، ويعيد false إذا لم تُفتح أي منها. */
    private fun openChain(ctx: Context, intents: List<Intent>): Boolean {
        val pm = ctx.packageManager
        val chosen = firstResolvable(intents) { i -> runCatching { pm.resolveActivity(i, 0) != null }.getOrDefault(false) }
            ?: return false
        return runCatching { ctx.startActivity(chosen.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
    }

    fun appDetails(ctx: Context): Intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}"))

    fun openExactAlarmSettings(ctx: Context): Boolean = openChain(ctx, buildList {
        if (Build.VERSION.SDK_INT >= 31)
            add(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}")))
        add(appDetails(ctx))
    })

    /** طلب استثناء البطارية مباشرة، ثم قائمة الاستثناءات، ثم تفاصيل التطبيق. */
    fun openBatterySettings(ctx: Context): Boolean = openChain(ctx, listOf(
        Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${ctx.packageName}")),
        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
        appDetails(ctx)
    ))

    fun openNotificationSettings(ctx: Context): Boolean = openChain(ctx, buildList {
        if (Build.VERSION.SDK_INT >= 26)
            add(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName))
        add(appDetails(ctx))
    })
}
