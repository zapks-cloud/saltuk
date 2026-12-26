package com.zapks.saltuk.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** نظام الأرقام: لاتيني (0-9) أو عربي شرقي (٠-٩). الافتراضي لاتيني. */
enum class DigitSystem(val key: String) {
    WESTERN("western"), EASTERN("eastern");

    companion object {
        const val PREF_KEY = "digit_system"
        fun parse(v: String?): DigitSystem = values().firstOrNull { it.key == v } ?: WESTERN
    }
}

/** المنسّق الوحيد للأرقام في التطبيق: لا تُنسَّق الأرقام داخل الواجهات مباشرة. */
object DigitFormatter {
    private const val EASTERN_ZERO = '\u0660'

    /** يحوّل كل الأرقام في النص إلى النظام المطلوب (يقبل أرقاماً لاتينية أو شرقية في المدخل). */
    fun convert(text: String, system: DigitSystem): String {
        val sb = StringBuilder(text.length)
        for (ch in text) {
            val d = when (ch) {
                in '0'..'9' -> ch - '0'
                in '\u0660'..'\u0669' -> ch - EASTERN_ZERO
                else -> -1
            }
            if (d < 0) sb.append(ch)
            else sb.append(if (system == DigitSystem.EASTERN) EASTERN_ZERO + d else '0' + d)
        }
        return sb.toString()
    }

    fun number(n: Long, system: DigitSystem): String = convert(n.toString(), system)
    fun number(n: Int, system: DigitSystem): String = number(n.toLong(), system)
}

/** الحالة الحالية، تُحدَّث من الإعدادات وتُعيد تركيب الواجهات عند تغيّرها. */
object DigitState {
    var system by mutableStateOf(DigitSystem.WESTERN)
}

/** هل نعرض الساعة بنظام 24 ساعة الآن (محسوب من الإعداد أو من النظام). */
object TimeFormatState {
    var use24 by mutableStateOf(false)
}

/** إزاحة التاريخ الهجري بالأيام (-2 إلى +2) كما يختارها المستخدم. */
object HijriOffsetState {
    var days by mutableStateOf(0)
}

/** إزاحة دقائق كل صلاة (-30 إلى +30) لمطابقة مسجد الحي. */
object PrayerAdjustState {
    var minutes by mutableStateOf<Map<String, Int>>(emptyMap())
    fun of(name: String): Int = minutes[name] ?: 0
}

/** أرقام الإعداد الحالي، للنصوص الجاهزة. */
fun digits(text: String): String = DigitFormatter.convert(text, DigitState.system)
fun digits(n: Int): String = DigitFormatter.number(n, DigitState.system)
