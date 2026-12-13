package com.zapks.saltuk.feature.adhan

import android.content.Context
import com.zapks.saltuk.domain.Prayer

/**
 * الصلاة التي يُرفع أذانها الآن. تكتبها خدمة الأذان عند بدء الصوت وتمسحها عند انتهائه
 * أو إيقافه، فتظلّل الودجة الصلاة التي تُؤذَّن حتى ينتهي الأذان ثم تنتقل للتالية.
 * التجربة والاستماع لا يكتبان هنا، فلا يتحرك جدول المستخدم الحقيقي.
 */
object AdhanNow {
    private const val PREFS = "boot"
    private const val KEY_PRAYER = "adhan_now_prayer"
    private const val KEY_AT = "adhan_now_at"

    /** أقصى عمر للعلامة: لو تعطّلت الخدمة لا تبقى الودجة معلّقة على صلاة قديمة. */
    const val MAX_AGE_MS: Long = 5 * 60 * 1000L

    /** هل العلامة ما زالت صالحة؟ منطق خالص قابل للاختبار. */
    fun isFresh(markedAtMs: Long, nowMs: Long, maxAgeMs: Long = MAX_AGE_MS): Boolean =
        markedAtMs > 0L && (nowMs - markedAtMs) in 0..maxAgeMs

    fun mark(ctx: Context, prayer: Prayer, nowMs: Long = System.currentTimeMillis()) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_PRAYER, prayer.name).putLong(KEY_AT, nowMs).apply()
    }

    fun clear(ctx: Context) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .remove(KEY_PRAYER).remove(KEY_AT).apply()
    }

    /** اسم الصلاة التي يُؤذَّن لها الآن، أو null. */
    fun active(ctx: Context, nowMs: Long = System.currentTimeMillis()): String? {
        val p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val name = p.getString(KEY_PRAYER, null) ?: return null
        val at = p.getLong(KEY_AT, 0L)
        if (!isFresh(at, nowMs)) { clear(ctx); return null }
        return name
    }
}
