package com.zapks.saltuk.qa

import org.junit.Assert.*
import org.junit.Test

class ArabicNormalizerTest {
    @Test fun alefAndTaMarbuta() { assertEquals("امامه", ArabicNormalizer.normalize("إمامة")); assertEquals("ا", ArabicNormalizer.normalize("أ")); assertEquals("مدرسه", ArabicNormalizer.normalize("مدرسة")) }
    @Test fun yaa() { assertEquals("علي", ArabicNormalizer.normalize("على")) }
    @Test fun tashkeelTatweel() { assertEquals("محمد", ArabicNormalizer.normalize("مُحَمَّـد")) }
    @Test fun digits() { assertEquals("123 456", ArabicNormalizer.normalize("١٢٣ ۴۵۶")) }
    @Test fun latinAndSpaces() { assertEquals("hello world", ArabicNormalizer.normalize("  Hello   WORLD ")) }
    @Test fun tokens() { assertEquals(listOf("وضوء", "ab"), ArabicNormalizer.tokens("الوضوء".removePrefix("ال") + " \"ab*\"")) }
    @Test fun empty() { assertEquals("", ArabicNormalizer.normalize(null)); assertTrue(ArabicNormalizer.tokens("  ").isEmpty()) }
}

class SearchRankerTest {
    private fun r(id: String, q: String, kw: String = "", s: String = "", d: String = "") =
        RankInput(id, ArabicNormalizer.normalize(q), ArabicNormalizer.normalize(kw), ArabicNormalizer.normalize(s), ArabicNormalizer.normalize(d))
    @Test fun titleBeatsKeywordBeatsBody() {
        val rows = listOf(r("body", "x", s = "الوضوء"), r("kw", "y", kw = "الوضوء"), r("title", "حكم الوضوء"))
        assertEquals(listOf("title", "kw", "body"), SearchRanker.rank("الوضوء", rows) { it }.map { it.id })
    }
    @Test fun exactBeatsStartsWith() {
        val rows = listOf(r("b", "الوضوء والغسل"), r("a", "الوضوء"))
        assertEquals("a", SearchRanker.rank("الوضوء", rows) { it }.first().id)
    }
    @Test fun noMatchDropped() { assertTrue(SearchRanker.rank("zzz", listOf(r("a", "abc")) ) { it }.isEmpty()) }
    @Test fun matchExprPrefix() { assertEquals("\"وضوء*\"", QaSql.matchExpr("وُضوء")) }
}

class QaTextAndJsonTest {
    @Test fun pickArabicUi() { assertEquals(PickedText("ع", false), pickText("ع", "en", true)); assertNull(pickText("", "en", true)) }
    @Test fun pickEnglishFallback() { assertEquals(PickedText("ع", true), pickText("ع", "", false)); assertEquals(PickedText("en", false), pickText("ع", "en", false)) }
    @Test fun parseEmptyLists() { assertTrue(QaJson.parseQuestions("[]").isEmpty()); assertTrue(QaJson.parseCategories("[]").isEmpty()) }
    @Test fun parseQuestionFields() {
        val q = QaJson.parseQuestions("""[{"id":"a","category_path":["x","y"],"question_ar":"س","madhab":["hanafi"],"placeholder":true,"source_reference":null}]""").single()
        assertEquals("a", q.id); assertEquals(listOf("x", "y"), q.categoryPath); assertTrue(q.placeholder); assertEquals("", q.sourceReference)
        assertEquals(">x>y>", q.toEntity().categoryPath)
    }
    @Test fun madhabAnswersRoundTrip() {
        val l = listOf(MadhabAnswer("hanafi", "a", "", "", "", "s", ""))
        assertEquals(l, QaJson.answersFromJson(QaJson.answersToJson(l)))
    }

    @Test fun reviewStatusParsesAndDefaultsToUnreviewed() {
        val withStatus = QaJson.parseQuestions("""[{"id":"a","category_path":["c"],"question_ar":"س","answer_short_ar":"ج","review_status":"reviewed"}]""")
        assertEquals("reviewed", withStatus[0].reviewStatus)
        val without = QaJson.parseQuestions("""[{"id":"a","category_path":["c"],"question_ar":"س","answer_short_ar":"ج"}]""")
        assertEquals("unreviewed", without[0].reviewStatus)
    }
}
