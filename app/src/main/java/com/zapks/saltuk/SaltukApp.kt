package com.zapks.saltuk

import android.app.Application
import com.zapks.saltuk.data.SettingsRepository
import com.zapks.saltuk.notify.AlarmScheduler
import com.zapks.saltuk.notify.NotificationHelper
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class SaltukApp : Application() {
    @Inject lateinit var repo: SettingsRepository
    @Inject lateinit var scheduler: AlarmScheduler
    @Inject lateinit var phase2: com.zapks.saltuk.feature.Phase2Scheduler
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @OptIn(FlowPreview::class)
    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
        // أسماء المدن العربية المُراجَعة (assets/city_names_ar.csv) قبل أي عرض للقوائم
        com.zapks.saltuk.ui.CityNameOverrides.load { assets.open("city_names_ar.csv") }
        // فحص التحديث: فوري عند الفتح ثم يومي، ويُشعر مرة واحدة لكل إصدار أحدث
        com.zapks.saltuk.update.UpdateCheckScheduler.start(this)
        // أي تغيير في المدينة أو الإعدادات يعيد جدولة التنبيه القادم
        scope.launch {
            combine(repo.savedCity, repo.settings, repo.rawPrefs) { c, s, raw -> Triple(c, s, raw) }
                .debounce(500)
                .collect { (c, s, raw) ->
                    if (c != null) {
                        scheduler.schedule(c, s)
                        phase2.rescheduleAll(c, s, com.zapks.saltuk.feature.Phase2Settings.parse(raw))
                    }
                }
        }
    }
}
