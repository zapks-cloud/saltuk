package com.zapks.saltuk.feature.adhan

import android.content.Context
import org.json.JSONArray

/** عنصر من ملف adhans.json. type: regular أو takbir. */
data class AdhanItem(val id: String, val titleAr: String, val titleEn: String, val fileName: String, val type: String)

/**
 * قائمة الأذانات من assets/adhans.json. الملفات الصوتية يضيفها المالك في res/raw،
 * وتُعرض في القائمة فقط الأذانات التي وُجد ملفها فعلاً.
 */
object AdhanManifest {
    fun parse(text: String): List<AdhanItem> = try {
        val a = JSONArray(text.ifBlank { "[]" })
        (0 until a.length()).mapNotNull { i ->
            val o = a.getJSONObject(i)
            val id = o.optString("id", "").trim()
            val file = o.optString("file_name", "").trim()
            if (id.isEmpty() || file.isEmpty()) null else
            AdhanItem(id, o.optString("title_ar", ""), o.optString("title_en", ""), file,
                o.optString("type", "regular").let { if (it == "takbir") it else "regular" })
    }.distinctBy { it.id }
    } catch (_: Exception) { emptyList() }

    fun load(ctx: Context): List<AdhanItem> = try {
        parse(ctx.assets.open("adhans.json").bufferedReader(Charsets.UTF_8).use { it.readText() })
    } catch (_: Exception) { emptyList() }

    /** معرّف المورد في res/raw (بدون الامتداد)، أو 0 إن لم يوجد الملف. */
    fun resId(ctx: Context, item: AdhanItem): Int =
        ctx.resources.getIdentifier(item.fileName.substringBeforeLast('.').lowercase(), "raw", ctx.packageName)

    fun available(ctx: Context): List<AdhanItem> = load(ctx).filter { resId(ctx, it) != 0 }

    fun find(ctx: Context, id: String): AdhanItem? = available(ctx).firstOrNull { it.id == id }
}
