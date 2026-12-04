package com.zapks.saltuk.feature

import com.zapks.saltuk.feature.widgets.WidgetLogic
import org.junit.Assert.*
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class WidgetLogicTest {
    private val zone: ZoneId = ZoneId.of("Africa/Casablanca")
    private fun at(h: Int, m: Int) = ZonedDateTime.of(2026, 12, 4, h, m, 0, 0, zone)

    @Test fun `next update is the next prayer before midnight`() {
        val times = listOf(at(6, 30), at(13, 0), at(18, 15))
        assertEquals(at(13, 0), WidgetLogic.nextUpdate(at(10, 0), times))
    }

    @Test fun `after last prayer next update is midnight`() {
        val times = listOf(at(6, 30), at(13, 0), at(18, 15))
        val expected = at(0, 0).plusDays(1)
        assertEquals(expected, WidgetLogic.nextUpdate(at(20, 0), times))
    }

    @Test fun `no future prayers falls back to midnight`() {
        assertEquals(at(0, 0).plusDays(1), WidgetLogic.nextUpdate(at(9, 0), emptyList()))
    }

    @Test fun `past prayers are ignored`() {
        val times = listOf(at(6, 30), at(23, 55))
        assertEquals(at(23, 55), WidgetLogic.nextUpdate(at(7, 0), times))
    }

    @Test fun `countdown formats hours and minutes`() {
        assertEquals("1:05", WidgetLogic.countdown(at(10, 0), at(11, 5)))
        assertEquals("0:00", WidgetLogic.countdown(at(11, 0), at(10, 0)))
    }
}
