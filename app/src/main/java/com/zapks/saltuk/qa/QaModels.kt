package com.zapks.saltuk.qa

import org.json.JSONArray
import org.json.JSONObject

/** جواب مذهب واحد ضمن مقارنة المذاهب (حقل اختياري، انظر README). */
data class MadhabAnswer(
    val madhab: String,
    val answerShortAr: String, val answerShortEn: String,
    val answerDetailAr: String, val answerDetailEn: String,
    val sourceTitle: String, val sourceReference: String
)

/** سؤال كما يُقرأ من ملف JSON قبل تحويله إلى كيان Room. */
data class ParsedQuestion(
    val id: String, val categoryPath: List<String>,
    val questionAr: String, val questionEn: String,
    val answerShortAr: String, val answerShortEn: String,
    val answerDetailAr: String, val answerDetailEn: String,
    val madhab: List<String>, val madhabAnswers: List<MadhabAnswer>,
    val sourceTitle: String, val sourceReference: String,
    val reviewer: String, val reviewedDate: String,
    val keywordsAr: List<String>, val relatedIds: List<String>,
    val version: Int, val placeholder: Boolean, val reviewStatus: String
)

data class ParsedCategory(val id: String, val titleAr: String, val titleEn: String, val parentId: String?, val sortOrder: Int)

/** قراءة ملفات البيانات. الحقول الفارغة أو الغائبة تبقى نصاً فارغاً ولا يُختلق لها شيء. */
object QaJson {
    private fun JSONObject.str(k: String): String = if (isNull(k)) "" else optString(k, "")
    private fun JSONArray?.strings(): List<String> =
        if (this == null) emptyList() else (0 until length()).map { optString(it, "") }.filter { it.isNotBlank() }

    fun parseCategories(text: String): List<ParsedCategory> {
        val a = JSONArray(text.ifBlank { "[]" })
        return (0 until a.length()).map { i ->
            val o = a.getJSONObject(i)
            ParsedCategory(o.str("id"), o.str("title_ar"), o.str("title_en"),
                o.str("parent_id").ifBlank { null }, o.optInt("sort_order", 0))
        }
    }

    fun parseQuestions(text: String): List<ParsedQuestion> {
        val a = JSONArray(text.ifBlank { "[]" })
        return (0 until a.length()).map { i -> parseQuestion(a.getJSONObject(i)) }
    }

    private fun madhabList(o: JSONObject): List<String> {
        val m = o.opt("madhab")
        return when (m) {
            is JSONArray -> m.strings()
            is String -> if (m.isBlank()) emptyList() else listOf(m)
            else -> emptyList()
        }
    }

    private fun parseAnswer(x: JSONObject) = MadhabAnswer(x.str("madhab"), x.str("answer_short_ar"), x.str("answer_short_en"),
        x.str("answer_detail_ar"), x.str("answer_detail_en"), x.str("source_title"), x.str("source_reference"))

    fun parseQuestion(o: JSONObject): ParsedQuestion {
        val ma = o.optJSONArray("madhab_answers")
        val answers = if (ma == null) emptyList() else (0 until ma.length()).map { parseAnswer(ma.getJSONObject(it)) }
        return ParsedQuestion(
            o.str("id"), o.optJSONArray("category_path").strings(),
            o.str("question_ar"), o.str("question_en"),
            o.str("answer_short_ar"), o.str("answer_short_en"),
            o.str("answer_detail_ar"), o.str("answer_detail_en"),
            madhabList(o), answers,
            o.str("source_title"), o.str("source_reference"),
            o.str("reviewer"), o.str("reviewed_date"),
            o.optJSONArray("keywords_ar").strings(), o.optJSONArray("related_ids").strings(),
            o.optInt("version", 1), o.optBoolean("placeholder", false),
            o.str("review_status").ifBlank { "unreviewed" }
        )
    }

    fun answersToJson(list: List<MadhabAnswer>): String = JSONArray().also { arr ->
        list.forEach {
            arr.put(JSONObject().put("madhab", it.madhab).put("answer_short_ar", it.answerShortAr).put("answer_short_en", it.answerShortEn)
                .put("answer_detail_ar", it.answerDetailAr).put("answer_detail_en", it.answerDetailEn)
                .put("source_title", it.sourceTitle).put("source_reference", it.sourceReference))
        }
    }.toString()

    fun answersFromJson(text: String): List<MadhabAnswer> {
        if (text.isBlank()) return emptyList()
        val a = JSONArray(text)
        return (0 until a.length()).map { parseAnswer(a.getJSONObject(it)) }
    }
}

/** اختيار النص حسب لغة الواجهة: إن كان الحقل الإنجليزي فارغاً يُعرض العربي مع وسم. */
data class PickedText(val text: String, val isArabicFallback: Boolean)

fun pickText(ar: String, en: String, uiArabic: Boolean): PickedText? = when {
    uiArabic -> if (ar.isBlank()) null else PickedText(ar, false)
    en.isNotBlank() -> PickedText(en, false)
    ar.isNotBlank() -> PickedText(ar, true)
    else -> null
}
