package com.zapks.saltuk.feature

import com.zapks.saltuk.feature.fajr.FajrLogic
import com.zapks.saltuk.feature.fajr.SnoozeCounter
import org.junit.Assert.*
import org.junit.Test

class FajrLogicTest {
    @Test fun `snooze counter stops at max`() {
        var c = SnoozeCounter(max = 2)
        assertTrue(c.canSnooze())
        c = c.snooze(); assertEquals(1, c.count)
        c = c.snooze(); assertEquals(2, c.count)
        assertFalse(c.canSnooze())
        c = c.snooze(); assertEquals(2, c.count) // لا يتجاوز الحد
        assertEquals(0, c.reset().count)
    }

    @Test fun `ring time subtracts offset clamped to 0-60`() {
        val fajr = 10_000_000L
        assertEquals(fajr - 30 * 60_000L, FajrLogic.ringTime(fajr, 30))
        assertEquals(fajr, FajrLogic.ringTime(fajr, -5))
        assertEquals(fajr - 60 * 60_000L, FajrLogic.ringTime(fajr, 120))
    }

    @Test fun `snooze at adds minutes`() {
        assertEquals(60_000L * 5 + 123L, FajrLogic.snoozeAt(123L, 5))
    }
}
