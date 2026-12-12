package com.zapks.saltuk.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.zapks.saltuk.data.SettingsRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@EntryPoint
@InstallIn(SingletonComponent::class)
interface BootEntryPoint {
    fun repo(): SettingsRepository
    fun scheduler(): AlarmScheduler
}

/** بعد الإقلاع أو تحديث التطبيق تُلغى كل المنبهات، فتُعاد جدولتها هنا فوراً. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED &&
            action != "android.intent.action.QUICKBOOT_POWERON"
        ) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val ep = EntryPointAccessors.fromApplication(context.applicationContext, BootEntryPoint::class.java)
                val city = ep.repo().currentCity() ?: return@launch
                val s = ep.repo().settings.first()
                ep.scheduler().schedule(city, s)
            } finally {
                pending.finish()
            }
        }
    }
}
