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
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @OptIn(FlowPreview::class)
    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
        // أي تغيير في المدينة أو الإعدادات يعيد جدولة التنبيه القادم
        scope.launch {
            combine(repo.savedCity, repo.settings) { c, s -> c to s }
                .debounce(500)
                .collect { (c, s) -> if (c != null) scheduler.schedule(c, s) }
        }
    }
}
