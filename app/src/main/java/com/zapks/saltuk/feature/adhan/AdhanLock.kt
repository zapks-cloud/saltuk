package com.zapks.saltuk.feature.adhan

import android.content.Context

/**
 * إعداد «قفل شاشة الأذان»: يمنع إغلاق شاشة الأذان حتى ينتهي الأذان.
 * كل القيم القابلة للتغيير في مكان واحد.
 */
object AdhanLock {
    const val PREF_KEY = "adhan_lock_screen"

    /** أقصى مدة يبقى فيها القفل نشطاً، ثم تُغلق الشاشة حتى لو كان الصوت يعمل. */
    const val MAX_DURATION_MS: Long = 5 * 60 * 1000L

    /** مفتاح النسخة السريعة التي يقرأها الأذان والنشاط بلا قاعدة بيانات ولا شبكة. */
    private const val BOOT_PREFS = "boot"
    private const val BOOT_KEY = "adhan_lock"

    /** نص زر الإيقاف الموحّد في كل الثيمات: «إيقاف الأذان» مع أيقونة جرس مشطوب. */
    const val BUTTON_LABEL = "stop_adhan"

    /** هل يحتفظ الإشعار بزر الإيقاف أثناء القفل. */
    const val NOTIFICATION_KEEPS_STOP = false

    private const val BOOT_STARTED = "adhan_lock_started_at"

    /** يعلن بدء القفل ويحفظ لحظته، فتبقى الحالة حتى لو أُعيد إنشاء الشاشة أو العملية. */
    fun markStarted(ctx: Context, nowMs: Long = System.currentTimeMillis()) {
        ctx.getSharedPreferences(BOOT_PREFS, Context.MODE_PRIVATE).edit().putLong(BOOT_STARTED, nowMs).apply()
    }

    /** ينهي القفل نهائياً. */
    fun clearStarted(ctx: Context) {
        ctx.getSharedPreferences(BOOT_PREFS, Context.MODE_PRIVATE).edit().remove(BOOT_STARTED).apply()
    }

    /** هل القفل نشط الآن؟ يُحسب من الإعداد ولحظة البدء المحفوظة، لا من حالة في الذاكرة. */
    fun isLockedNow(ctx: Context, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (!isEnabled(ctx)) return false
        val started = ctx.getSharedPreferences(BOOT_PREFS, Context.MODE_PRIVATE).getLong(BOOT_STARTED, 0L)
        return started > 0L && nowMs - started < MAX_DURATION_MS
    }

    /** يقرأ الإعداد فوراً من النسخة السريعة (بدون شبكة ولا قاعدة بيانات). */
    fun isEnabled(ctx: Context): Boolean =
        ctx.getSharedPreferences(BOOT_PREFS, Context.MODE_PRIVATE).getBoolean(BOOT_KEY, false)

    /** يُحدّث النسخة السريعة عند تغيير الإعداد (تستدعيه طبقة الإعدادات). */
    fun mirror(ctx: Context, enabled: Boolean) {
        ctx.getSharedPreferences(BOOT_PREFS, Context.MODE_PRIVATE).edit().putBoolean(BOOT_KEY, enabled).apply()
    }
}

/**
 * آلة حالة القفل، خالصة بلا Android لتُختبر بجافا عادية:
 * تبدأ عند تشغيل الأذان، وتنتهي بانتهاء الصوت، أو بلوغ المدة القصوى،
 * أو بمقاطعة (مكالمة أو منبه)، أو بإغلاق الشاشة من النظام.
 */
class AdhanLockState(
    val enabled: Boolean,
    private val maxDurationMs: Long = AdhanLock.MAX_DURATION_MS
) {
    var startedAtMs: Long = 0L
        private set
    var active: Boolean = false
        private set

    /** يبدأ القفل إن كان الإعداد مفعّلاً. */
    fun start(nowMs: Long) {
        if (!enabled) { active = false; return }
        startedAtMs = nowMs
        active = true
    }

    /** انتهى صوت الأذان: ينتهي القفل. */
    fun onAudioEnded() { active = false }

    /** نبضة زمنية: تُنهي القفل عند بلوغ المدة القصوى. */
    fun onTick(nowMs: Long) {
        if (active && nowMs - startedAtMs >= maxDurationMs) active = false
    }

    /** مكالمة أو منبه أخذ الصوت: ينتهي القفل ولا يعود. */
    fun onInterrupted() { active = false }

    /** هل يُستهلك زر الرجوع الآن؟ */
    fun consumesBackPress(): Boolean = active
}

/** هل يظهر زر الإيقاف؟ يختفي فقط عندما يكون الإعداد مفعّلاً. */
fun dismissVisible(lockEnabled: Boolean): Boolean = !lockEnabled

/** نتيجة نافذة التأكيد: لا يُفعّل الإعداد إلا بضغط «تفعيل». */
fun lockAfterConfirmation(confirmed: Boolean, previous: Boolean): Boolean = if (confirmed) true else previous
