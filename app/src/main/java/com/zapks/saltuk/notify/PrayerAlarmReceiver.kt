package com.zapks.saltuk.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.zapks.saltuk.data.SettingsRepository
import com.zapks.saltuk.domain.Prayer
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
                if (prayer != null) {
                    val a = s.alerts.getValue(prayer)
                    if (a.enabled) {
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
