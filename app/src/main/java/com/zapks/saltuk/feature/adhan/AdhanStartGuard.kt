package com.zapks.saltuk.feature.adhan

/**
 * يمنع بدء الأذان مرتين لنفس الصلاة ونفس الملف في نافذة قصيرة.
 * وصلتان لنفس الوقت (منبّهان مكرّران، أو منبّه وتجربة) كانتا تشغّلان صوتين معاً.
 */
object AdhanStartGuard {
    /** نافذة الاعتبار: وصلتان لنفس المفتاح خلال هذه المدة تُعدّان تكراراً. */
    const val WINDOW_MS: Long = 15_000L

    fun isDuplicate(
        previousKey: String?,
        previousAtMs: Long,
        key: String,
        nowMs: Long,
        windowMs: Long = WINDOW_MS
    ): Boolean {
        if (previousKey == null) return false
        if (previousKey != key) return false
        return (nowMs - previousAtMs) in 0..windowMs
    }
}
