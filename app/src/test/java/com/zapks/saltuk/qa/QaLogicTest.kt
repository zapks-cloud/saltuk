package com.zapks.saltuk.qa

import org.junit.Assert.*
import org.junit.Test

class ReviewBadgeTest {
    @Test fun unreviewedWhenNoReviewer() { assertEquals(ReviewBadge.Unreviewed, reviewBadge("", "2026-01-01", false)) }
    @Test fun unreviewedWhenNoDate() { assertEquals(ReviewBadge.Unreviewed, reviewBadge("الشيخ", "", false)) }
    @Test fun reviewedWhenBoth() { assertEquals(ReviewBadge.Reviewed("الشيخ", "2026-01-01"), reviewBadge("الشيخ", "2026-01-01", false)) }
    @Test fun placeholderWins() { assertEquals(ReviewBadge.Placeholder, reviewBadge("الشيخ", "2026-01-01", true)) }
}

class SampleBannerLogicTest {
    @Test fun onlyDebugWithPlaceholders() {
        assertTrue(shouldShowSampleBanner(true, true))
        assertFalse(shouldShowSampleBanner(false, true))
        assertFalse(shouldShowSampleBanner(true, false))
    }
}

class SourceParseTest {
    @Test fun httpsUrlBecomesButton() {
        val p = parseSource("فتوى بتاريخ 24 مايو 2016 م، الرابط: https://www.dar-alifta.org/ar/Fatwa/Details/13273")
        assertEquals("https://www.dar-alifta.org/ar/Fatwa/Details/13273", p.httpsUrl)
        assertFalse(p.text.contains("http"))
        assertFalse(p.text.contains("الرابط"))
    }
    @Test fun httpIsNeverOpened() {
        val p = parseSource("مرجع http://example.com/x")
        assertNull(p.httpsUrl); assertFalse(p.text.contains("http"))
    }
    @Test fun noUrlKeepsText() { assertEquals(SourceParts("صحيح البخاري 1", null), parseSource("صحيح البخاري 1")) }
    @Test fun blank() { assertEquals(SourceParts("", null), parseSource("")) }
}
