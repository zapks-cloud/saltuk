package com.zapks.saltuk.feature

import com.zapks.saltuk.domain.Prayer

/** مفاتيح تفعيل الميزات: كل ميزة في حزمتها ويمكن تعطيلها بتغيير قيمة واحدة. */
object FeatureFlags {
    const val ADHAN = true
    const val SILENT_MODE = true
    const val FAJR_ALARM = true
    const val DHIKR = true
    const val MOSQUES = true
    const val WIDGETS = true
}

/** إعدادات المرحلة الثانية، تُقرأ من جدول الإعدادات الموجود (مفتاح وقيمة) دون تغيير قاعدة البيانات. */
data class Phase2Settings(
    /** معرّف الأذان لكل صلاة، فارغ = لا أذان */
    val adhanIds: Map<Prayer, String> = emptyMap(),
    val silentEnabled: Boolean = false,
    val silentWindowMin: Int = 15,
    /** "silent" أو "vibrate" */
    val silentType: String = "vibrate",
    val fajrEnabled: Boolean = false,
    val fajrOffsetMin: Int = 0,
    val fajrSnoozeMin: Int = 10,
    val fajrMaxSnooze: Int = 3,
    /** فارغ = نغمة المنبه الافتراضية للنظام، أو معرّف أذان من الملف */
    val fajrSound: String = "",
    val dhikrMorningOn: Boolean = false,
    val dhikrMorningTime: String = "06:00",
    val dhikrEveningOn: Boolean = false,
    val dhikrEveningTime: String = "18:00",
    /** مستوى صوت الأذان 10..100 */
    val adhanVolume: Int = 100,
    /** تشغيل الأذان حتى في الوضع الصامت أو عدم الإزعاج */
    val adhanInSilent: Boolean = false,
    /** تشغيل الأذان في صلاة الجمعة (الظهر يوم الجمعة) */
    val adhanFriday: Boolean = true
) {
    companion object {
        const val K_SILENT_ON = "silent_on"
        const val K_SILENT_WINDOW = "silent_window"
        const val K_SILENT_TYPE = "silent_type"
        const val K_FAJR_ON = "fajr_on"
        const val K_FAJR_OFFSET = "fajr_offset"
        const val K_FAJR_SNOOZE = "fajr_snooze"
        const val K_FAJR_MAX = "fajr_max"
        const val K_FAJR_SOUND = "fajr_sound"
        const val K_DK_M_ON = "dk_m_on"
        const val K_DK_M_TIME = "dk_m_time"
        const val K_DK_E_ON = "dk_e_on"
        const val K_DK_E_TIME = "dk_e_time"
        const val K_ADHAN_VOL = "adhan_vol"
        const val K_ADHAN_SILENT = "adhan_in_silent"
        const val K_ADHAN_FRIDAY = "adhan_friday"
        fun adhanKey(p: Prayer) = "adhan_${p.name}"
        /** الأذان الافتراضي المرفق مع التطبيق */
        const val DEFAULT_ADHAN = "beautiful_adhan"

        fun parse(m: Map<String, String>): Phase2Settings {
            fun s(k: String) = m[k]?.takeIf { it.isNotEmpty() }
            return Phase2Settings(
                adhanIds = Prayer.values().mapNotNull { p ->
                    // الافتراضي: الأذان الكامل عند كل صلاة (ما عدا الشروق). القيمة الفارغة المحفوظة تعني إيقافاً صريحاً
                    val v = m[adhanKey(p)]
                    when {
                        v == null -> if (p != Prayer.SUNRISE) p to DEFAULT_ADHAN else null
                        v.isEmpty() -> null
                        else -> p to v
                    }
                }.toMap(),
                silentEnabled = s(K_SILENT_ON) == "1",
                silentWindowMin = s(K_SILENT_WINDOW)?.toIntOrNull()?.coerceIn(1, 120) ?: 15,
                silentType = s(K_SILENT_TYPE)?.takeIf { it == "silent" || it == "vibrate" } ?: "vibrate",
                fajrEnabled = s(K_FAJR_ON) == "1",
                fajrOffsetMin = s(K_FAJR_OFFSET)?.toIntOrNull()?.coerceIn(0, 60) ?: 0,
                fajrSnoozeMin = s(K_FAJR_SNOOZE)?.toIntOrNull()?.takeIf { it in listOf(5, 10, 15) } ?: 10,
                fajrMaxSnooze = s(K_FAJR_MAX)?.toIntOrNull()?.coerceIn(0, 10) ?: 3,
                fajrSound = s(K_FAJR_SOUND) ?: "",
                dhikrMorningOn = s(K_DK_M_ON) == "1",
                dhikrMorningTime = s(K_DK_M_TIME)?.takeIf { parseHm(it) != null } ?: "06:00",
                dhikrEveningOn = s(K_DK_E_ON) == "1",
                dhikrEveningTime = s(K_DK_E_TIME)?.takeIf { parseHm(it) != null } ?: "18:00",
                adhanVolume = s(K_ADHAN_VOL)?.toIntOrNull()?.coerceIn(10, 100) ?: 100,
                adhanInSilent = s(K_ADHAN_SILENT) == "1",
                adhanFriday = s(K_ADHAN_FRIDAY) != "0"
            )
        }

        fun parseHm(t: String): Pair<Int, Int>? {
            val p = t.split(":")
            if (p.size != 2) return null
            val h = p[0].toIntOrNull() ?: return null
            val mi = p[1].toIntOrNull() ?: return null
            return if (h in 0..23 && mi in 0..59) h to mi else null
        }
    }
}
