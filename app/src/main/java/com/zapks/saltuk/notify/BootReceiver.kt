package com.zapks.saltuk.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** مجرد استقبال إقلاع الجهاز يشغّل التطبيق، فتُعاد جدولة التنبيهات من SaltukApp. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = Unit
}
