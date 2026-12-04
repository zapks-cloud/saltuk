package com.zapks.saltuk.feature.silent

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioManager

/** يطبّق آلة الحالات على النظام: يخزّن النمط السابق ويجدول الاستعادة. */
class SilentModeController(private val ctx: Context) {
    private val prefs = ctx.getSharedPreferences("silent_state", Context.MODE_PRIVATE)
    private val audio get() = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val am get() = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun hasPolicyAccess(): Boolean = ctx.getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted

    private fun load() = SilentState(prefs.getBoolean("active", false), prefs.getInt("prev", SilentState.NORMAL),
        prefs.getInt("applied", SilentState.NORMAL), prefs.getLong("at", 0L))

    private fun save(s: SilentState) {
        prefs.edit().putBoolean("active", s.active).putInt("prev", s.previousMode).putInt("applied", s.appliedMode).putLong("at", s.restoreAtMs).apply()
    }

    private fun pending() = PendingIntent.getBroadcast(ctx, 9, Intent(ctx, SilentRestoreReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    private fun schedule(at: Long) {
        val pi = pending()
        if (android.os.Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
    }

    /** عند بدء الصلاة. بدون صلاحية سياسة الإشعارات لا نفعل شيئاً. */
    fun onPrayerStart(type: String, windowMin: Int, now: Long = System.currentTimeMillis()) {
        if (!hasPolicyAccess()) return
        val target = if (type == "silent") SilentState.SILENT else SilentState.VIBRATE
        when (val d = SilentModeMachine.start(load(), audio.ringerMode, target, now, windowMin)) {
            is StartDecision.Apply -> { save(d.state); runCatching { audio.ringerMode = d.setMode }; schedule(d.state.restoreAtMs) }
            is StartDecision.Extend -> { save(d.state); schedule(d.state.restoreAtMs) }
            StartDecision.Skip -> Unit
        }
    }

    fun onRestoreAlarm(now: Long = System.currentTimeMillis()) {
        val (next, decision) = SilentModeMachine.onRestoreDue(load(), audio.ringerMode, now)
        apply(next, decision)
        if (decision == RestoreDecision.Nothing && next.active) schedule(next.restoreAtMs)
    }

    /** عند تعطيل الميزة: نلغي الاستعادة المعلّقة ونعيد النمط إن لزم. */
    fun disable() {
        am.cancel(pending())
        val (next, decision) = SilentModeMachine.onDisable(load(), audio.ringerMode)
        apply(next, decision)
    }

    private fun apply(next: SilentState, d: RestoreDecision) {
        save(next)
        if (d is RestoreDecision.Restore) runCatching { audio.ringerMode = d.mode }
    }
}

class SilentRestoreReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) { SilentModeController(context).onRestoreAlarm() }
}
