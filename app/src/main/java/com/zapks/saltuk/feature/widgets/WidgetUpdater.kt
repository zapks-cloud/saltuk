package com.zapks.saltuk.feature.widgets

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.work.*
import com.zapks.saltuk.R
import com.zapks.saltuk.localized
import com.zapks.saltuk.ui.theme.SaltukTheme
import java.time.Duration
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

/** WorkManager: تحديث عند كل وقت صلاة وعند منتصف الليل فقط، وليس كل دقيقة. */
object WidgetUpdater {
    private const val NOW = "widget_update_now"
    private const val NEXT = "widget_update_next"
    private const val HEARTBEAT = "widget_heartbeat"

    /** تُعيد جدولة نبضة ربع الساعة، فلا تموت إن أُعيد تثبيت التطبيق أو انقطعت السلسلة. */
    fun armHeartbeat(ctx: Context) {
        runCatching {
            WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(HEARTBEAT, ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<WidgetUpdateWorker>(15, TimeUnit.MINUTES).build())
        }
    }

    /** تحديث فوري الآن، يُستدعى عند وقت الصلاة نفسه وعند تغيير الإعدادات. */
    fun refreshNow(ctx: Context) {
        WorkManager.getInstance(ctx).enqueueUniqueWork(NOW, ExistingWorkPolicy.REPLACE, OneTimeWorkRequestBuilder<WidgetUpdateWorker>().build())
    }

    /** تحديث فوري (بعد تغيير المدينة أو الإعدادات)، ثم يجدول العامل الموعد التالي بنفسه. */
    fun scheduleNext(ctx: Context) {
        WorkManager.getInstance(ctx).enqueueUniqueWork(NOW, ExistingWorkPolicy.REPLACE, OneTimeWorkRequestBuilder<WidgetUpdateWorker>().build())
        // شبكة أمان: نبضة كل ربع ساعة تُبقي تظليل الصلاة القادمة صحيحاً
        // حتى لو تأخّر العامل المجدول عند وقت الصلاة أو أوقفه النظام
        armHeartbeat(ctx)
    }

    fun enqueueAt(ctx: Context, at: ZonedDateTime) {
        val delay = Duration.between(ZonedDateTime.now(), at).toMillis().coerceAtLeast(1000)
        WorkManager.getInstance(ctx).enqueueUniqueWork(NEXT, ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<WidgetUpdateWorker>().setInitialDelay(delay, TimeUnit.MILLISECONDS).build())
    }
}

class WidgetUpdateWorker(private val ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        // تحديث بمزوّد محدّد: تُقرأ الأرقام من مكوّن المزوّد نفسه، فلا يمكن أن يستلم
        // ودجت تخطيط ودجت آخر عبر وسيط أو ذاكرة مؤقتة.
        val awm = ctx.getSystemService(AppWidgetManager::class.java)
        val glance = GlanceAppWidgetManager(ctx)
        suspend fun refresh(provider: Class<*>, widget: GlanceAppWidget) {
            val ids = runCatching { awm.getAppWidgetIds(ComponentName(ctx, provider)) }.getOrDefault(IntArray(0))
            ids.forEach { id -> runCatching { widget.update(ctx, glance.getGlanceIdBy(id)) } }
        }
        refresh(ClockWidgetReceiver::class.java, ClockWidget())
        refresh(NextPrayerWidgetReceiver::class.java, NextPrayerWidget())
        refresh(AllPrayersWidgetReceiver::class.java, AllPrayersWidget())
        refresh(CompactRowWidgetReceiver::class.java, CompactRowWidget())
        // النبضة تُعاد جدولتها مع كل تحديث، فلا تموت إن أُعيد تثبيت التطبيق أو أُوقفت السلسلة
        WidgetUpdater.armHeartbeat(ctx)
        val snap = WidgetData.load(ctx) ?: return Result.success()
        WidgetUpdater.enqueueAt(ctx, WidgetLogic.nextUpdate(ZonedDateTime.now(), snap.allTimes).plusSeconds(2))
        return Result.success()
    }
}

/** شاشة إعداد الودجت. المرحلة الأولى تحفظ مدينة واحدة، فتعرضها هنا وتؤكد الإضافة. */
class WidgetConfigActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(localized(newBase))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent?.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        setResult(Activity.RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) { finish(); return }
        setContent {
            SaltukTheme {
                var city by remember { mutableStateOf<String?>(null) }
                LaunchedEffect(Unit) { city = WidgetData.load(this@WidgetConfigActivity)?.city ?: "" }
                Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
                    Text(stringResource(R.string.widget_config_title), style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(12.dp))
                    Text(if (city.isNullOrEmpty()) stringResource(R.string.widget_no_city) else stringResource(R.string.widget_config_city, city!!), style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.widget_config_note), style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(24.dp))
                    Button(onClick = {
                        WidgetUpdater.scheduleNext(this@WidgetConfigActivity)
                        setResult(Activity.RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)); finish()
                    }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text(stringResource(R.string.widget_config_add)) }
                }
            }
        }
    }
}
