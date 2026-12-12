package com.zapks.saltuk.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** قراءة رقم الإصدار من وسم الإصدار، والمقارنة بين الإصدارات. */
class UpdaterVersionTest {

    @Test
    fun readsVersionFromEveryTagShape() {
        assertEquals(listOf(1, 7, 0), Updater.parseVersion("v1.7.0"))
        assertEquals(listOf(1, 7, 0), Updater.parseVersion("saltuk-v1.7.0"))
        assertEquals(listOf(1, 7, 0), Updater.parseVersion("saltuk-v1.7.0-beta"))
        assertEquals(listOf(1, 7, 0), Updater.parseVersion("1.7.0"))
        assertEquals(listOf(1, 10, 0), Updater.parseVersion("saltuk-v1.10.0"))
    }

    @Test
    fun junkTagNeverLooksNewer() {
        assertFalse(Updater.isNewer("nightly", local = "1.7.0"))
        assertEquals(listOf(0), Updater.parseVersion("latest"))
    }

    @Test
    fun saltukPrefixIsNewerThanOlderLocalVersion() {
        assertTrue(Updater.isNewer("saltuk-v1.7.0", local = "1.6.2"))
        assertTrue(Updater.isNewer("saltuk-v1.8.0-beta", local = "1.7.0"))
    }

    @Test
    fun sameVersionIsNotNewer() {
        assertFalse(Updater.isNewer("saltuk-v1.7.0", local = "1.7.0"))
        assertFalse(Updater.isNewer("v1.7.0", local = "1.7.0"))
        assertFalse(Updater.isNewer("saltuk-v1.7.0-beta", local = "1.7.0"))
    }

    @Test
    fun numericComparisonNotStringComparison() {
        assertTrue(Updater.isNewer("saltuk-v1.10.0", local = "1.9.9"))
        assertFalse(Updater.isNewer("saltuk-v1.9.0", local = "1.10.0"))
    }
}
