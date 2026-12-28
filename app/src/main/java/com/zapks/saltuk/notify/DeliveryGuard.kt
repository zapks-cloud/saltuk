package com.zapks.saltuk.notify

import android.content.Context
import com.zapks.saltuk.domain.Prayer
import java.time.LocalDate

/**
 * حارس تسليم واحد لكل (يوم + صلاة + نوع).
 *
 * أندرويد يبثّ منبّهين لنفس اللحظة إذا بقي منبّه قديم حياً (نسخة سابقة، أو قاعدة توقيت
 * سابقة، أو جدول كُتب لليوم نفسه مرتين حول منتصف الليل)، فيصل التسليم مرتين: أذانان
 * وإشعاران. المفتاح يُحفظ في الإعدادات فيبقى بعد إعادة تشغيل الجهاز، ويُصفَّر مع تغيّر اليوم.
 */
object DeliveryGuard {
    private const val PREFS = "delivery_guard"
    private const val KEY_DAY = "day"
    private const val KEY_KEYS = "keys"

    /** مفتاح التسليم: اليوم المحلي + الصلاة + التقديم بالدقائق (0 = وقت الأذان). */
    fun key(date: LocalDate, prayer: Prayer, advance: Int): String = "$date|${prayer.name}|$advance"

    /** الحالة بعد تسليم: تُصفَّر القائمة إذا تغيّر اليوم. */
    fun nextKeys(storedDay: String, stored: Set<String>, day: String, key: String): Set<String> {
        val base = if (storedDay == day) stored else emptySet()
        return base + key
    }

    fun isDuplicate(storedDay: String, stored: Set<String>, day: String, key: String): Boolean =
        storedDay == day && key in stored

    fun isDelivered(ctx: Context, day: String, key: String): Boolean {
        val sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val stored = sp.getStringSet(KEY_KEYS, emptySet()).orEmpty().toSet()
        return isDuplicate(sp.getString(KEY_DAY, "").orEmpty(), stored, day, key)
    }

    fun markDelivered(ctx: Context, day: String, key: String) {
        val sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val stored = sp.getStringSet(KEY_KEYS, emptySet()).orEmpty().toSet()
        val next = nextKeys(sp.getString(KEY_DAY, "").orEmpty(), stored, day, key)
        sp.edit().putString(KEY_DAY, day).putStringSet(KEY_KEYS, next).apply()
    }
}
