package com.zapks.saltuk.qa

/** مدخل الترتيب: نصوص مُطبَّعة فقط. */
data class RankInput(val id: String, val qNorm: String, val kwNorm: String, val shortNorm: String, val detailNorm: String)

/**
 * ترتيب النتائج: تطابق عنوان السؤال أولاً، ثم الكلمات المفتاحية، ثم نص الجواب.
 * داخل العنوان: مطابقة تامة، ثم بداية العنوان، ثم احتواء العبارة، ثم وجود كل الكلمات.
 */
object SearchRanker {
    fun score(q: String, r: RankInput): Int {
        val query = ArabicNormalizer.normalize(q)
        if (query.isEmpty()) return 0
        val terms = ArabicNormalizer.tokens(query)
        val title = r.qNorm
        val kws = r.kwNorm.split('\n').filter { it.isNotEmpty() }
        val tie = (99 - minOf(title.length, 99)) // الأقصر أولاً عند التساوي
        return when {
            title == query -> 600 + tie
            title.startsWith(query) -> 500 + tie
            title.contains(query) -> 400 + tie
            terms.isNotEmpty() && terms.all { title.contains(it) } -> 350 + tie
            kws.any { it == query } -> 300 + tie
            kws.any { it.contains(query) } || (terms.isNotEmpty() && terms.all { t -> kws.any { it.contains(t) } }) -> 250 + tie
            r.shortNorm.contains(query) || r.detailNorm.contains(query) -> 150 + tie
            terms.isNotEmpty() && terms.all { t -> r.shortNorm.contains(t) || r.detailNorm.contains(t) || r.kwNorm.contains(t) } -> 100 + tie
            else -> 0
        }
    }

    fun <T> rank(query: String, rows: List<T>, input: (T) -> RankInput): List<T> =
        rows.map { it to score(query, input(it)) }.filter { it.second > 0 }
            .sortedWith(compareByDescending<Pair<T, Int>> { it.second }.thenBy { input(it.first).id })
            .map { it.first }
}

fun QuestionEntity.toRankInput() = RankInput(id, qNorm, kwNorm, shortNorm, detailNorm)
