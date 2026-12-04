package com.zapks.saltuk.qa

import android.content.Context
import com.zapks.saltuk.BuildConfig

/**
 * يحمّل بيانات الأسئلة من assets/qa إلى Room عند أول تشغيل أو عند تغيّر الملفات.
 * في نسخة release تُتجاهل أي مدخلات علامتها placeholder، وملفات العينة غير موجودة أصلاً فيها.
 */
class QaDataLoader(private val ctx: Context, private val dao: QaDao) {
    private fun read(name: String): String? =
        try { ctx.assets.open("qa/$name").bufferedReader(Charsets.UTF_8).use { it.readText() } } catch (_: Exception) { null }

    suspend fun ensureLoaded() {
        val files = buildList {
            add("categories.json"); add("questions.json")
            if (BuildConfig.DEBUG) { add("categories_sample.json"); add("questions_sample.json") }
        }
        val texts = files.associateWith { read(it) ?: "[]" }
        val fingerprint = texts.entries.sortedBy { it.key }.joinToString("|") { it.key + ":" + it.value.hashCode() } + "|dbg=" + BuildConfig.DEBUG + "|dbv=2"
        val prefs = ctx.getSharedPreferences("qa_meta", Context.MODE_PRIVATE)
        if (prefs.getString("fingerprint", null) == fingerprint) return

        val cats = LinkedHashMap<String, ParsedCategory>()
        val qs = LinkedHashMap<String, ParsedQuestion>()
        for ((name, text) in texts) {
            if (name.startsWith("categories")) QaJson.parseCategories(text).forEach { cats[it.id] = it }
            else QaJson.parseQuestions(text).forEach { qs[it.id] = it }
        }
        val allowed = qs.values.filter { BuildConfig.DEBUG || !it.placeholder }
        dao.replaceAll(
            cats.values.map { CategoryEntity(it.id, it.titleAr, it.titleEn, it.parentId, it.sortOrder) },
            allowed.map { it.toEntity() }
        )
        prefs.edit().putString("fingerprint", fingerprint).apply()
    }
}
