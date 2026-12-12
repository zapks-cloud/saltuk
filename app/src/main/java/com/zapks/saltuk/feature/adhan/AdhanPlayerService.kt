package com.zapks.saltuk.feature.adhan

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.zapks.saltuk.R
import com.zapks.saltuk.localized
import com.zapks.saltuk.notify.NotificationHelper
import com.zapks.saltuk.domain.Prayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * خدمة تشغيل الأذان في المقدمة. تحترم مستوى صوت الجهاز وحالة عدم الإزعاج،
 * وتتعامل مع تركيز الصوت (خفض الصوت أو إيقاف مؤقت عند تشغيل تطبيق آخر).
 */
class AdhanPlayerService : Service() {
    private var player: MediaPlayer? = null
    private var focusRequest: AudioFocusRequest? = null
    private var wasPausedByFocus = false
    private var volume = 1f
    private var inSilent = false
    /** قفل شاشة الأذان: يُقرأ مرة واحدة عند بدء التشغيل */
    private var locked = false
    private val handler = Handler(Looper.getMainLooper())
    private var screenOn: android.content.BroadcastReceiver? = null
    private var lastPrayer: String? = null
    private var lastReturnMs = 0L
    private var isTest = false
    private val audio get() = getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        val p = player ?: return@OnAudioFocusChangeListener
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> p.setVolume(0.3f, 0.3f)
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> if (p.isPlaying) { p.pause(); wasPausedByFocus = true }
            AudioManager.AUDIOFOCUS_LOSS -> stopAll()
            AudioManager.AUDIOFOCUS_GAIN -> {
                p.setVolume(volume, volume)
                if (wasPausedByFocus) { p.start(); wasPausedByFocus = false }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) { stopAll(); return START_NOT_STICKY }
        if (intent?.action == ACTION_RELAUNCH) { returnBack(); return START_NOT_STICKY }
        val adhanId = intent?.getStringExtra(EXTRA_ADHAN).orEmpty()
        val prayer = intent?.getStringExtra(EXTRA_PRAYER)?.let { runCatching { Prayer.valueOf(it) }.getOrNull() }
        val preview = intent?.getBooleanExtra(EXTRA_PREVIEW, false) ?: false
        isTest = intent?.getBooleanExtra(EXTRA_TEST, false) ?: false
        volume = (intent?.getFloatExtra(EXTRA_VOLUME, 1f) ?: 1f).coerceIn(0.1f, 1f)
        inSilent = intent?.getBooleanExtra(EXTRA_IN_SILENT, false) ?: false
        val ctx = localized(this)
        // يُقرأ الإعداد الآن فقط، فلا يتغيّر السلوك في منتصف الأذان
        lastPrayer = prayer?.name
        locked = !preview && prayer != null && AdhanLock.isEnabled(this)
        _locked.value = locked
        handler.postDelayed(notifWatchdog, NOTIF_CHECK_MS)
        if (locked) {
            AdhanLock.markStarted(this)
            registerScreenOn()
        } else AdhanLock.clearStarted(this)
        val item = AdhanManifest.find(this, adhanId)
        // لا بد من إظهار إشعار الخدمة أولاً حتى لو لم نشغّل شيئاً
        startInForeground(ctx, prayer, preview)
        val nm = getSystemService(NotificationManager::class.java)
        val dnd = !preview && !inSilent && nm.currentInterruptionFilter.let {
            it != NotificationManager.INTERRUPTION_FILTER_ALL && it != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
        }
        if (item == null || dnd) {
            // لا صوت (عدم إزعاج أو ملف أذان مفقود): يبقى الإشعار وشاشة التنبيه ظاهرين
            // بدل أن يختفيا تماماً، وتُغلق الخدمة بعد المدة القصوى
            handler.postDelayed({ stopAll() }, AdhanLock.MAX_DURATION_MS)
            return START_NOT_STICKY
        }
        play(AdhanManifest.resId(this, item))
        if (locked) {
            // سقف زمني صارم داخل الخدمة نفسها، لا يعتمد على الشاشة
            handler.postDelayed({ if (_locked.value) { _locked.value = false; stopAll() } }, AdhanLock.MAX_DURATION_MS)
        }
        return START_NOT_STICKY
    }

    private fun startInForeground(ctx: Context, prayer: Prayer?, preview: Boolean) {
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(NotificationChannel(CHANNEL, ctx.getString(R.string.channel_adhan), NotificationManager.IMPORTANCE_HIGH).apply { setSound(null, null) })
        }
        val name = prayer?.let { NotificationHelper.prayerName(ctx, it) } ?: ctx.getString(R.string.adhan_preview_title)
        val stop = PendingIntent.getService(this, 1, Intent(this, AdhanPlayerService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE)
        val b = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_prayer)
            .setContentTitle(name)
            .setContentText(ctx.getString(R.string.adhan_playing))
            .setOngoing(true).setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
        // أثناء القفل يبقى الإشعار بلا زر إيقاف، ويظل يبيّن أن الأذان جارٍ
        // في التجربة يبقى زر الإيقاف دائماً، وفي الصلاة الحقيقية يختفي أثناء القفل
        if (isTest || !(locked && !AdhanLock.NOTIFICATION_KEEPS_STOP)) b.addAction(0, ctx.getString(R.string.adhan_stop), stop)
        if (!preview && prayer != null) {
            // شاشة كاملة فوق القفل. عند رفض الإذن يبقى إشعاراً عالي الأولوية
            val open = PendingIntent.getActivity(this, 2,
                Intent(this, AdhanActivity::class.java).putExtra(EXTRA_PRAYER, prayer.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            b.setFullScreenIntent(open, true).setContentIntent(open)
        }
        val n: Notification = b.build()
        ServiceCompat.startForeground(this, NOTIF_ID, n,
            if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0)
        _running.value = true
    }

    private fun play(resId: Int) {
        if (!requestFocus()) { stopAll(); return }
        val p = MediaPlayer()
        player = p
        try {
            // عند تفعيل «الوضع الصامت» نستخدم قناة المنبّه ليُسمع الأذان حتى والجهاز صامت
            p.setAudioAttributes(AudioAttributes.Builder().setUsage(if (inSilent) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            p.setVolume(volume, volume)
            resources.openRawResourceFd(resId).use { p.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
            p.setOnCompletionListener { _locked.value = false; stopAll() }
            p.setOnErrorListener { _, _, _ -> stopAll(); true }
            p.setOnPreparedListener { it.start() }
            p.prepareAsync()
        } catch (_: Exception) { stopAll() }
    }

    private fun requestFocus(): Boolean {
        val r = if (Build.VERSION.SDK_INT >= 26) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                .setOnAudioFocusChangeListener(focusListener).build()
            focusRequest = req
            audio.requestAudioFocus(req)
        } else {
            @Suppress("DEPRECATION")
            audio.requestAudioFocus(focusListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        }
        return r == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    /**
     * إعادة الشاشة إلى المقدمة فوراً بعد زر الرئيسية أو سحب التطبيق من التطبيقات الأخيرة،
     * عبر مسار النية بملء الشاشة، وبمعدل لا يزيد عن محاولة كل ١٫٥ ثانية.
     */
    private fun returnBack() {
        if (!AdhanLock.isLockedNow(this)) return
        val now = System.currentTimeMillis()
        if (now - lastReturnMs < RETURN_INTERVAL_MS) return
        lastReturnMs = now
        runCatching {
            val i = Intent(this, AdhanActivity::class.java)
                .putExtra(EXTRA_PRAYER, lastPrayer)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            PendingIntent.getActivity(this, 3, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
                .send(this, 0, null)
        }
    }

    /** يعيد نشر إشعار الأذان إن اختفى أثناء التشغيل، في صلاة حقيقية أو تجربة. */
    private val notifWatchdog = object : Runnable {
        override fun run() {
            if (!_running.value) return
            val nm = getSystemService(NotificationManager::class.java)
            val alive = nm.activeNotifications.any { it.id == NOTIF_ID }
            if (!alive) {
                runCatching {
                    startInForeground(localized(this@AdhanPlayerService), lastPrayer?.let { runCatching { Prayer.valueOf(it) }.getOrNull() }, preview = false)
                }
            }
            handler.postDelayed(this, NOTIF_CHECK_MS)
        }
    }

    /** أثناء القفل: إذا أُضيئت الشاشة بعد زر الرئيسية، تعود شاشة التنبيه إلى المقدمة. */
    private fun registerScreenOn() {
        if (screenOn != null) return
        val r = object : android.content.BroadcastReceiver() {
            override fun onReceive(c: Context?, i: Intent?) {
                if (i?.action != Intent.ACTION_SCREEN_ON) return
                if (!AdhanLock.isLockedNow(this@AdhanPlayerService)) return
                runCatching {
                    startActivity(
                        Intent(this@AdhanPlayerService, AdhanActivity::class.java)
                            .putExtra(EXTRA_PRAYER, lastPrayer)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    )
                }
            }
        }
        screenOn = r
        registerReceiver(r, android.content.IntentFilter(Intent.ACTION_SCREEN_ON))
    }

    private fun unregisterScreenOn() {
        screenOn?.let { runCatching { unregisterReceiver(it) } }
        screenOn = null
    }

    private fun stopAll() {
        handler.removeCallbacksAndMessages(null)
        _locked.value = false
        AdhanLock.clearStarted(this)
        unregisterScreenOn()
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        if (Build.VERSION.SDK_INT >= 26) focusRequest?.let { audio.abandonAudioFocusRequest(it) }
        else @Suppress("DEPRECATION") audio.abandonAudioFocus(focusListener)
        _running.value = false
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        runCatching { player?.release() }
        player = null
        _running.value = false
        unregisterScreenOn()
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP = "com.zapks.saltuk.ADHAN_STOP"
        const val ACTION_RELAUNCH = "com.zapks.saltuk.ADHAN_RELAUNCH"
        private const val RETURN_INTERVAL_MS = 1500L
        private const val NOTIF_CHECK_MS = 15000L
        const val EXTRA_ADHAN = "adhan"
        const val EXTRA_PRAYER = "prayer"
        const val EXTRA_PREVIEW = "preview"
        const val EXTRA_VOLUME = "volume"
        const val EXTRA_IN_SILENT = "in_silent"
        const val EXTRA_TEST = "test"
        private const val CHANNEL = "adhan_playback"
        private const val NOTIF_ID = 4201
        private val _running = MutableStateFlow(false)
        val running: StateFlow<Boolean> = _running
        private val _locked = MutableStateFlow(false)
        /** هل القفل نشط الآن؟ تقرأه شاشة الأذان لإخفاء زر الإيقاف */
        val lockedState: StateFlow<Boolean> = _locked

        fun play(ctx: Context, adhanId: String, prayer: Prayer?, preview: Boolean = false, volume: Float = 1f, inSilent: Boolean = false, test: Boolean = false) {
            val i = Intent(ctx, AdhanPlayerService::class.java).putExtra(EXTRA_ADHAN, adhanId).putExtra(EXTRA_PREVIEW, preview)
                .putExtra(EXTRA_VOLUME, volume).putExtra(EXTRA_IN_SILENT, inSilent).putExtra(EXTRA_TEST, test)
            prayer?.let { i.putExtra(EXTRA_PRAYER, it.name) }
            androidx.core.content.ContextCompat.startForegroundService(ctx, i)
        }

        fun stop(ctx: Context) { ctx.startService(Intent(ctx, AdhanPlayerService::class.java).setAction(ACTION_STOP)) }

        /** تطلب الشاشة العودة إلى المقدمة بعد أن غادرها المستخدم بالرئيسية. */
        fun requestReturn(ctx: Context) {
            runCatching { ctx.startService(Intent(ctx, AdhanPlayerService::class.java).setAction(ACTION_RELAUNCH)) }
        }
    }
}
