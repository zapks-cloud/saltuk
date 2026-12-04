package com.zapks.saltuk.feature.dhikr

import org.json.JSONObject

data class DhikrCategory(val id: String, val titleAr: String, val titleEn: String)

data class DhikrItem(
    val id: String, val categoryId: String,
    val textAr: String, val transliteration: String,
    val translationAr: String, val translationEn: String,
    val repeat: Int, val source: String
)

data class DhikrData(val categories: List<DhikrCategory>, val items: List<DhikrItem>, val droppedNoSource: Int)

/**
 * قراءة dhikr.json التي يوفرها المالك. التطبيق لا يكتب أي نص ذكر.
 * أي عنصر بلا مصدر يُخفى ويُحصى (ويُسجّل تحذير في نسخة debug فقط).
 */
object DhikrJson {
    fun parse(text: String, onWarn: (String) -> Unit = {}): DhikrData {
        val root = JSONObject(text.ifBlank { "{}" })
        val cats = root.optJSONArray("categories")?.let { a ->
            (0 until a.length()).mapNotNull { i ->
                val o = a.getJSONObject(i); val id = o.optString("id", "").trim()
                if (id.isEmpty()) null else DhikrCategory(id, o.optString("title_ar", ""), o.optString("title_en", ""))
            }
        } ?: emptyList()
        var dropped = 0
        val items = root.optJSONArray("items")?.let { a ->
            (0 until a.length()).mapNotNull { i ->
                val o = a.getJSONObject(i)
                val id = o.optString("id", "").trim()
                val text = o.optString("text_ar", "").trim()
                val source = o.optString("source", "").trim()
                when {
                    id.isEmpty() || text.isEmpty() -> null
                    source.isEmpty() -> { dropped++; onWarn("dhikr $id hidden: missing source"); null }
                    else -> DhikrItem(id, o.optString("category_id", ""), text, o.optString("transliteration", "").trim(),
                        o.optString("translation_ar", "").trim(), o.optString("translation_en", "").trim(),
                        o.optInt("repeat", 1).coerceAtLeast(1), source)
                }
            }
        } ?: emptyList()
        return DhikrData(cats, items, dropped)
    }
}

data class ContentItem(
    val id: String, val categoryId: String,
    val titleAr: String, val titleEn: String, val bodyAr: String, val bodyEn: String,
    val author: String, val source: String
)

data class ContentData(val categories: List<DhikrCategory>, val items: List<ContentItem>, val dropped: Int)

/** قراءة content.json: يظهر المصدر والمؤلف لكل عنصر، والعنصر الناقص أحدهما يُخفى. الحقول الفارغة الأخرى تُخفى. */
object ContentJson {
    fun parse(text: String, onWarn: (String) -> Unit = {}): ContentData {
        val root = JSONObject(text.ifBlank { "{}" })
        val cats = root.optJSONArray("categories")?.let { a ->
            (0 until a.length()).mapNotNull { i ->
                val o = a.getJSONObject(i); val id = o.optString("id", "").trim()
                if (id.isEmpty()) null else DhikrCategory(id, o.optString("title_ar", ""), o.optString("title_en", ""))
            }
        } ?: emptyList()
        var dropped = 0
        val items = root.optJSONArray("items")?.let { a ->
            (0 until a.length()).mapNotNull { i ->
                val o = a.getJSONObject(i)
                val id = o.optString("id", "").trim()
                val source = o.optString("source", "").trim(); val author = o.optString("author", "").trim()
                val body = o.optString("body_ar", "").trim() + o.optString("body_en", "").trim()
                when {
                    id.isEmpty() || body.isEmpty() -> null
                    source.isEmpty() || author.isEmpty() -> { dropped++; onWarn("content $id hidden: missing source or author"); null }
                    else -> ContentItem(id, o.optString("category_id", ""), o.optString("title_ar", "").trim(), o.optString("title_en", "").trim(),
                        o.optString("body_ar", "").trim(), o.optString("body_en", "").trim(), author, source)
                }
            }
        } ?: emptyList()
        return ContentData(cats, items, dropped)
    }
}
