package com.zapks.saltuk.feature.fajr

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.zapks.saltuk.R
import com.zapks.saltuk.data.SavedCity
import com.zapks.saltuk.data.SettingsRepository
import com.zapks.saltuk.domain.AppSettings
import com.zapks.saltuk.domain.Prayer
import com.zapks.saltuk.domain.PrayerCalculator
import com.zapks.saltuk.feature.Phase2Settings
import com.zapks.saltuk.feature.adhan.AdhanManifest
import kotlinx.coroutines.flow.first
import com.zapks.saltuk.localized
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.time.ZonedDateTime
import javax.inject.Inject
import javax.inject.Singleton

/** يجدول منبه الفجر التالي. يستخدم نفس حساب المواقيت في المرحلة الأولى. */
@Singleton
class FajrAlarmScheduler @Inject constructor(@ApplicationContext private val ctx: Context) {
    private val am get() = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    private fun pi(code: Int, snooze: Boolean) = PendingIntent.getBroadcast(ctx, code,
        Intent(ctx, FajrAlarmReceiver::class.java).putExtra("snooze", snooze),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    private fun set(at: Long, p: PendingIntent) {
        if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p)
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p)
    }

    /** يُستدعى بعد تغيير الإعدادات أو المدينة أو الإقلاع أو تغيّر المنطقة الزمنية. */
    fun scheduleNext(city: SavedCity, s: AppSettings, p2: Phase2Settings, from: ZonedDateTime = ZonedDateTime.now()) {
        am.cancel(pi(CODE_MAIN, false))
        if (!p2.fajrEnabled) return
        val z = PrayerCalculator.zone(s, city)
        val today = from.withZoneSameInstant(z).toLocalDate()
        for (offset in 0..2) {
            val fajr = PrayerCalculator.compute(city, s, today.plusDays(offset.toLong())).times.getValue(Prayer.FAJR)
            val ring = FajrLogic.ringTime(fajr.toInstant().toEpochMilli(), p2.fajrOffsetMin)
            if (ring > from.toInstant().toEpochMilli()) { set(ring, pi(CODE_MAIN, false)); return }
        }
    }

    fun scheduleSnooze(minutes: Int) = set(FajrLogic.snoozeAt(System.currentTimeMillis(), minutes), pi(CODE_SNOOZE, true))
    fun cancelSnooze() = am.cancel(pi(CODE_SNOOZE, true))

    companion object { const val CODE_MAIN = 8; const val CODE_SNOOZE = 10 }
}

/** يستقبل وقت المنبه، يشغّل الخدمة، ويجدول فجر اليوم التالي (إن لم يكن رنين غفوة). */
@AndroidEntryPoint
class FajrAlarmReceiver : BroadcastReceiver() {
    @Inject lateinit var repo: SettingsRepository
    @Inject lateinit var scheduler: FajrAlarmScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val snooze = intent.getBooleanExtra("snooze", false)
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val p2 = Phase2Settings.parse(repo.rawPrefsNow())
                if (!p2.fajrEnabled) return@launch
                FajrAlarmService.start(context, p2.fajrSound)
                if (!snooze) {
                    val city = repo.currentCity() ?: return@launch
                    val s = repo.settings.first()
                    scheduler.scheduleNext(city, s, p2, ZonedDateTime.now().plusMinutes(1))
                }
            } finally { pending.finish() }
        }
    }
}

/** خدمة صوت المنبه: نغمة المنبه الافتراضية للنظام أو أذان اخترته. لا ملفات صوتية من التطبيق. */
class FajrAlarmService : Service() {
    private var player: MediaPlayer? = null
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) { stopAll(); return START_NOT_STICKY }
        val ctx = localized(this)
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(
            NotificationChannel(CHANNEL, ctx.getString(R.string.channel_fajr), NotificationManager.IMPORTANCE_HIGH).apply { setSound(null, null) })
        val open = PendingIntent.getActivity(this, 3, Intent(this, FajrAlarmActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n: Notification = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_prayer).setContentTitle(ctx.getString(R.string.fajr_alarm_title))
            .setContentText(ctx.getString(R.string.fajr_alarm_text)).setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_ALARM).setPriority(NotificationCompat.PRIORITY_MAX)
            .setFullScreenIntent(open, true).setContentIntent(open).build()
        ServiceCompat.startForeground(this, NOTIF_ID, n, if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0)
        _ringing.value = true
        startSound(intent?.getStringExtra(EXTRA_SOUND).orEmpty())
        return START_NOT_STICKY
    }

    private fun startSound(adhanId: String) {
        runCatching { player?.release() }
        val p = MediaPlayer().also { player = it }
        try {
            p.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            val item = if (adhanId.isNotEmpty()) AdhanManifest.find(this, adhanId) else null
            if (item != null) {
                resources.openRawResourceFd(AdhanManifest.resId(this, item)).use { p.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
            } else {
                p.setDataSource(this, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM))
                p.isLooping = true
            }
            p.setOnPreparedListener { it.start() }
            p.setOnCompletionListener { if (!it.isLooping) stopAll() }
            p.prepareAsync()
        } catch (_: Exception) { /* بلا صوت: يبقى الإشعار والشاشة */ }
    }

    private fun stopAll() {
        runCatching { player?.stop() }; runCatching { player?.release() }; player = null
        _ringing.value = false
        stopForeground(STOP_FOREGROUND_REMOVE); stopSelf()
    }

    override fun onDestroy() { runCatching { player?.release() }; _ringing.value = false; super.onDestroy() }

    companion object {
        const val ACTION_STOP = "com.zapks.saltuk.FAJR_STOP"
        const val EXTRA_SOUND = "sound"
        private const val CHANNEL = "fajr_alarm"
        private const val NOTIF_ID = 4202
        private val _ringing = MutableStateFlow(false)
        val ringing: StateFlow<Boolean> = _ringing
        fun start(ctx: Context, sound: String) =
            androidx.core.content.ContextCompat.startForegroundService(ctx, Intent(ctx, FajrAlarmService::class.java).putExtra(EXTRA_SOUND, sound))
        fun stop(ctx: Context) { ctx.startService(Intent(ctx, FajrAlarmService::class.java).setAction(ACTION_STOP)) }
    }
}
