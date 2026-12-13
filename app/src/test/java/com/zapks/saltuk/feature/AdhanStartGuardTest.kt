package com.zapks.saltuk.feature

import com.zapks.saltuk.feature.adhan.AdhanStartGuard
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** منع تشغيل صوتين لنفس الوقت، مع السماح بالصلوات المتتابعة. */
class AdhanStartGuardTest {

    @Test fun `second start for the same prayer within the window is a duplicate`() {
        assertTrue(AdhanStartGuard.isDuplicate("ASR|fajr.mp3|false", 1_000L, "ASR|fajr.mp3|false", 1_500L))
        assertTrue(AdhanStartGuard.isDuplicate("ASR|fajr.mp3|false", 1_000L, "ASR|fajr.mp3|false", 1_000L + AdhanStartGuard.WINDOW_MS))
    }

    @Test fun `first start is never a duplicate`() {
        assertFalse(AdhanStartGuard.isDuplicate(null, 0L, "ASR|fajr.mp3|false", 5_000L))
    }

    @Test fun `a different prayer or a later time still plays`() {
        assertFalse(AdhanStartGuard.isDuplicate("ASR|fajr.mp3|false", 1_000L, "MAGHRIB|fajr.mp3|false", 1_500L))
        assertFalse(AdhanStartGuard.isDuplicate("ASR|fajr.mp3|false", 1_000L, "ASR|fajr.mp3|false", 1_000L + AdhanStartGuard.WINDOW_MS + 1))
        // صلاة العشاء بعد المغرب بساعتين تُشغَّل طبعاً
        assertFalse(AdhanStartGuard.isDuplicate("MAGHRIB|fajr.mp3|false", 1_000L, "ISHA|fajr.mp3|false", 7_200_000L))
    }

    @Test fun `a test start after a real one is not silenced by the guard`() {
        assertFalse(AdhanStartGuard.isDuplicate("ASR|fajr.mp3|false", 1_000L, "ASR|fajr.mp3|true", 1_200L))
    }
}
