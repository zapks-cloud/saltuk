package com.zapks.saltuk.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.zapks.saltuk.data.SavedCity
import com.zapks.saltuk.data.SettingsRepository
import com.zapks.saltuk.domain.AppSettings
import com.zapks.saltuk.domain.Prayer
import com.zapks.saltuk.feature.Phase2Hooks
import com.zapks.saltuk.feature.Phase2Settings
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * يستقبل وقت التنبيه فيعرض الإشعار أو يشغّل الأذان، ثم يعيد بناء الجدول.
 * الجدولة تأتي أولاً حتى لو تعثّر عرض الإشعار لا تتوقف سلسلة التنبيهات.
 * ويستقبل أيضاً منبّه الصيانة اليومي الذي لا يفعل شيئاً غير إعادة الجدولة.
 */
@AndroidEntryPoint
class PrayerAlarmReceiver : BroadcastReceiver() {
    @Inject lateinit var repo: SettingsRepository
    @Inject lateinit var scheduler: AlarmScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val city = repo.currentCity() ?: return@launch
                val s = repo.settings.first()
                runCatching { scheduler.schedule(city, s) }
                // دخول وقت الصلاة يحرّك تظليل الودجة إلى الصلاة القادمة فوراً، بلا فتح التطبيق
                if (com.zapks.saltuk.feature.FeatureFlags.WIDGETS) {
                    runCatching { com.zapks.saltuk.feature.widgets.WidgetUpdater.refreshNow(context) }
                }
                // منبّه الودجة لا يُشعر ولا يشغّل أذاناً، وظيفته فقط تحريك التظليل
                val widgetOnly = intent.getBooleanExtra("widget_only", false)
                if (intent.action != AlarmScheduler.ACTION_REFRESH && !widgetOnly) {
                    runCatching { deliver(context, intent, city, s) }
                }
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun deliver(context: Context, intent: Intent, city: SavedCity, s: AppSettings) {
        val prayer = intent.getStringExtra("prayer")?.let { runCatching { Prayer.valueOf(it) }.getOrNull() }
            ?: return
        val advance = intent.getIntExtra("advance", 0)
        val name = city.nameAr.takeIf { s.language == "ar" } ?: city.name
        if (intent.getBooleanExtra("reminder", false)) {
            // تنبيه «بقرب الأذان»: إشعار فقط بلا أذان
            NotificationHelper.show(context, prayer, s.reminderType, advance, name)
            return
        }
        val a = s.alerts.getValue(prayer)
        val p2 = Phase2Settings.parse(repo.rawPrefsNow())
        // المرحلة الثانية: أذان وصامت. إن شُغّل الأذان فإشعار الخدمة يغني عن إشعار المرحلة الأولى
        val adhanPlays = Phase2Hooks.adhanFor(context, p2, prayer, advance) != null
        if (a.enabled) Phase2Hooks.onPrayerTime(context, p2, prayer, advance)
        if (a.enabled && !adhanPlays) NotificationHelper.show(context, prayer, a.type, advance, name)
    }
}
