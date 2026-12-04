package com.zapks.saltuk

import com.zapks.saltuk.data.SavedCity
import com.zapks.saltuk.domain.AppSettings
import com.zapks.saltuk.domain.Prayer
import com.zapks.saltuk.domain.PrayerCalculator
import com.zapks.saltuk.update.Updater
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PrayerLogicTest {
    private val makkah = SavedCity(name = "Mecca", nameAr = "مكة المكرمة", countryCode = "SA", latitude = 21.4225, longitude = 39.8262, timezone = "Asia/Riyadh")

    @Test fun timesAreInOrder() {
        val d = PrayerCalculator.compute(makkah, AppSettings(), LocalDate.of(2026, 12, 4)).times
        val order = listOf(Prayer.FAJR, Prayer.SUNRISE, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA).map { d.getValue(it) }
        assertEquals(order.sorted(), order)
        // الظهر في مكة في ديسمبر قرابة 12:10 ظهراً
        assertEquals(12, d.getValue(Prayer.DHUHR).hour)
    }

    @Test fun nextPrayerAfterIshaIsTomorrowFajr() {
        val d = PrayerCalculator.compute(makkah, AppSettings(), LocalDate.of(2026, 12, 4)).times
        val (p, at) = PrayerCalculator.next(makkah, AppSettings(), d.getValue(Prayer.ISHA).plusMinutes(5))
        assertEquals(Prayer.FAJR, p)
        assertTrue(at.toLocalDate() == LocalDate.of(2026, 12, 5))
    }

    @Test fun customFajrAngleShiftsFajr() {
        val base = PrayerCalculator.compute(makkah, AppSettings(), LocalDate.of(2026, 12, 4)).times.getValue(Prayer.FAJR)
        val custom = PrayerCalculator.compute(makkah, AppSettings(fajrAngle = 15.0), LocalDate.of(2026, 12, 4)).times.getValue(Prayer.FAJR)
        assertTrue(custom.isAfter(base))
    }

    @Test fun versionComparison() {
        assertTrue(Updater.isNewer("v1.10.0", "1.2.0"))
        assertFalse(Updater.isNewer("v1.0.0", "1.0.0"))
        assertFalse(Updater.isNewer("0.9", "1.0.0"))
    }
}
