package com.zapks.saltuk.qa

/**
 * مُطبِّع النص العربي: يُستخدم عند الفهرسة وعند البحث بنفس القواعد.
 * القواعد: توحيد الألف، ة إلى ه، ى إلى ي، حذف التشكيل والتطويل،
 * الأرقام الهندية إلى غربية، الحروف اللاتينية صغيرة، وتقليص المسافات.
 */
object ArabicNormalizer {
    fun normalize(input: String?): String {
        if (input.isNullOrEmpty()) return ""
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val c = when (ch) {
                'أ', 'إ', 'آ', 'ٱ' -> 'ا'
                'ة' -> 'ه'
                'ى' -> 'ي'
                in '\u064B'..'\u065F', '\u0670', '\u0640' -> continue // تشكيل وتطويل
                in '\u0660'..'\u0669' -> '0' + (ch - '\u0660')
                in '\u06F0'..'\u06F9' -> '0' + (ch - '\u06F0')
                else -> ch.lowercaseChar()
            }
            sb.append(c)
        }
        return sb.toString().trim().replace(Regex("\\s+"), " ")
    }

    /** كلمات البحث بعد التطبيع، بلا رموز خاصة بصيغة FTS. */
    fun tokens(query: String?): List<String> =
        normalize(query).split(' ').map { t -> t.filter { it.isLetterOrDigit() } }.filter { it.isNotEmpty() }
}
