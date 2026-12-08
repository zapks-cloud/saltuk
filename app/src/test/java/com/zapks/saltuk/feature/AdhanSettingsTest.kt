package com.zapks.saltuk.feature

import com.zapks.saltuk.domain.Prayer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** اختبارات إعدادات صفحة الأذان: القيم الافتراضية وحدود مستوى الصوت. */
class AdhanSettingsTest {
    @Test fun defaults() {
        val p = Phase2Settings.parse(emptyMap())
        assertEquals(100, p.adhanVolume)
        assertFalse(p.adhanInSilent)
        assertTrue(p.adhanFriday)
        assertTrue(p.adhanIds.containsKey(Prayer.FAJR))
    }

    @Test fun volumeIsClamped() {
        assertEquals(10, Phase2Settings.parse(mapOf("adhan_vol" to "0")).adhanVolume)
        assertEquals(100, Phase2Settings.parse(mapOf("adhan_vol" to "500")).adhanVolume)
        assertEquals(60, Phase2Settings.parse(mapOf("adhan_vol" to "60")).adhanVolume)
    }

    @Test fun togglesParse() {
        val p = Phase2Settings.parse(mapOf("adhan_in_silent" to "1", "adhan_friday" to "0", "adhan_FAJR" to ""))
        assertTrue(p.adhanInSilent)
        assertFalse(p.adhanFriday)
        assertFalse(p.adhanIds.containsKey(Prayer.FAJR))
        assertTrue(p.adhanIds.containsKey(Prayer.ASR))
    }
}
