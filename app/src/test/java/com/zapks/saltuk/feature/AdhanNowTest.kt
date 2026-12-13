package com.zapks.saltuk.feature

import com.zapks.saltuk.feature.adhan.AdhanNow
import com.zapks.saltuk.feature.widgets.WidgetLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

/** بقاء التظليل على الصلاة المؤذَّن لها حتى ينتهي الأذان، ثم انتقاله مع العدّاد. */
class AdhanNowTest {
    private val zone: ZoneId = ZoneId.of("Africa/Casablanca")
    private fun at(h: Int, m: Int) = ZonedDateTime.of(2026, 12, 4, h, m, 0, 0, zone)
    private val times = listOf(at(5, 50), at(12, 20), at(15, 3), at(17, 21), at(18, 44))

    @Test fun `marker is fresh only inside the adhan window`() {
        assertTrue(AdhanNow.isFresh(1_000L, 1_000L))
        assertTrue(AdhanNow.isFresh(1_000L, 1_000L + AdhanNow.MAX_AGE_MS))
        assertFalse(AdhanNow.isFresh(1_000L, 1_000L + AdhanNow.MAX_AGE_MS + 1))
        assertFalse(AdhanNow.isFresh(0L, 5_000L))
    }

    @Test fun `during the adhan the praying prayer stays highlighted`() {
        // 17:25: المغرب دخل قبل أربع دقائق وأذانه جارٍ
        assertEquals(3, WidgetLogic.highlightIndex(times, at(17, 25), activeOrdinal = 3))
        // بعد انتهاء الأذان تُمسح العلامة فتنتقل التظليلة إلى العشاء
        assertEquals(4, WidgetLogic.highlightIndex(times, at(17, 25), activeOrdinal = null))
    }

    @Test fun `no adhan means the next prayer is highlighted at its entry`() {
        assertEquals(3, WidgetLogic.highlightIndex(times, at(17, 14), null))
        assertEquals(4, WidgetLogic.highlightIndex(times, at(17, 21), null))
        assertEquals(0, WidgetLogic.highlightIndex(times, at(18, 44), null))
    }

    @Test fun `a stale or unknown marker never sticks`() {
        assertEquals(4, WidgetLogic.highlightIndex(times, at(17, 25), activeOrdinal = 9))
        assertEquals(4, WidgetLogic.highlightIndex(times, at(17, 25), activeOrdinal = -1))
    }
}
