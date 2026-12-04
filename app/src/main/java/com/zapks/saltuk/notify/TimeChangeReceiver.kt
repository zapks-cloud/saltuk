package com.zapks.saltuk.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** تغيّر المنطقة الزمنية أو الوقت: مجرد استقباله يشغّل التطبيق فتُعاد جدولة كل التنبيهات من SaltukApp. */
class TimeChangeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = Unit
}
