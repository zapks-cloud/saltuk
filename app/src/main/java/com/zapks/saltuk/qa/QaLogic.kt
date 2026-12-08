package com.zapks.saltuk.qa

/** حالة شارة المراجعة لعنصر في البيانات. */
sealed interface ReviewBadge {
    /** بيانات تجريبية: لون تنبيه قوي */
    data object Placeholder : ReviewBadge
    /** لا مراجع أو لا تاريخ مراجعة */
    data object Unreviewed : ReviewBadge
    data class Reviewed(val reviewer: String, val date: String) : ReviewBadge
}

/** تظهر شارة «غير مراجَع» فقط عند غياب المراجع أو تاريخ المراجعة، وتُستبدل باسم المراجع والتاريخ عند وجودهما. */
fun reviewBadge(reviewer: String, reviewedDate: String, placeholder: Boolean): ReviewBadge = when {
    placeholder -> ReviewBadge.Placeholder
    reviewer.isBlank() || reviewedDate.isBlank() -> ReviewBadge.Unreviewed
    else -> ReviewBadge.Reviewed(reviewer.trim(), reviewedDate.trim())
}

/** شريط «بيانات تجريبية»: يظهر عند تحميل بيانات تجريبية في نسخة debug فقط. */
fun shouldShowSampleBanner(hasPlaceholder: Boolean, isDebug: Boolean): Boolean = hasPlaceholder && isDebug

/** المصدر بعد فصل الرابط: نص بلا رابط خام، ورابط HTTPS صالح للفتح إن وُجد. */
data class SourceParts(val text: String, val httpsUrl: String?)

private val URL_REGEX = Regex("""https?://[^\s<>"'\u060C\u061B)]+""", RegexOption.IGNORE_CASE)
private val LABEL_BEFORE_URL = Regex("""[\s،,:\-–]*(الرابط|رابط|المصدر|link|url)?[\s:：]*$""", RegexOption.IGNORE_CASE)

fun parseSource(reference: String): SourceParts {
    if (reference.isBlank()) return SourceParts("", null)
    val urls = URL_REGEX.findAll(reference).map { it.value.trimEnd('.', '،', ',', ';') }.toList()
    val https = urls.firstOrNull { it.startsWith("https://", ignoreCase = true) }
    var text = URL_REGEX.replace(reference, "")
    // نزيل كلمة «الرابط:» المتروكة في آخر النص بعد حذف الرابط
    text = text.replace(LABEL_BEFORE_URL, "").trim().trimEnd('،', ',', ':', '-', '–').trim()
    return SourceParts(text, https)
}
