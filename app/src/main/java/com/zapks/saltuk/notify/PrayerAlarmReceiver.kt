package com.zapks.saltuk.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.zapks.saltuk.data.SettingsRepository
import com.zapks.saltuk.domain.Prayer
import com.zapks.saltuk.feature.Phase2Hooks
import com.zapks.saltuk.feature.Phase2Settings
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/** يستقبل وقت التنبيه، يعرض الإشعار، ثم يجدول التنبيه التالي. */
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
                val prayer = intent.getStringExtra("prayer")?.let { runCatching { Prayer.valueOf(it) }.getOrNull() }
                if (prayer != null && intent.getBooleanExtra("reminder", false)) {
                    // تنبيه «بقرب الأذان»: إشعار فقط بلا أذان
                    NotificationHelper.show(context, prayer, s.reminderType, intent.getIntExtra("advance", 0),
                        city.nameAr.takeIf { s.language == "ar" } ?: city.name)
                } else if (prayer != null) {
                    val a = s.alerts.getValue(prayer)
                    val advance = intent.getIntExtra("advance", 0)
                    val p2 = Phase2Settings.parse(repo.rawPrefsNow())
                    // المرحلة الثانية: أذان وصامت. إن شُغّل الأذان فإشعار الخدمة يغني عن إشعار المرحلة الأولى
                    val adhanPlays = Phase2Hooks.adhanFor(context, p2, prayer, advance) != null
                    if (a.enabled) Phase2Hooks.onPrayerTime(context, p2, prayer, advance)
                    if (a.enabled && !adhanPlays) {
                        NotificationHelper.show(
                            context, prayer, a.type, intent.getIntExtra("advance", 0), city.nameAr.takeIf { s.language == "ar" } ?: city.name
                        )
                    }
                }
                scheduler.schedule(city, s)
            } finally {
                pending.finish()
            }
        }
    }
}
