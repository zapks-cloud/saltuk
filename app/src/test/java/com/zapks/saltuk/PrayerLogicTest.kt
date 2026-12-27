package com.zapks.saltuk

import com.zapks.saltuk.data.SavedCity
import com.zapks.saltuk.domain.AppSettings
import com.zapks.saltuk.domain.Authorities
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

    private val casablanca = SavedCity(
        name = "Casablanca", nameAr = "الدار البيضاء", countryCode = "MA",
        latitude = 33.5731, longitude = -7.5898, timezone = "Africa/Casablanca"
    )

    private val prayerOrder = listOf(Prayer.FAJR, Prayer.SUNRISE, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA)

    /** المدينة المغربية تأخذ مرجع الأوقاف تلقائياً: 19° فجراً، 17° عشاءً، ومعامل ظل 1. */
    @Test fun moroccoIsTheDefaultAuthorityForMoroccanCities() {
        val s = AppSettings()
        assertEquals(Authorities.MA_HABOUS, PrayerCalculator.effectiveAuthority(s, casablanca))
        val p = PrayerCalculator.parameters(s, casablanca)
        assertEquals(19.0, p.fajrAngle, 0.001)
        assertEquals(17.0, p.ishaAngle, 0.001)
        assertTrue(p.ishaInterval == 0)
    }

    /**
     * الجدول المطبوع لوزارة الأوقاف المغربية في الدار البيضاء (بتوقيت UTC)،
     * من نافذة 27 أغسطس إلى 31 ديسمبر 2026. الهوامش المضبوطة تجعل الفرق دقيقة
     * واحدة على الأكثر، وتطابق تماماً في أكثر الأيام.
     */
    @Test fun moroccoHabousStaysWithinOneMinuteOfThePrintedTable() {
        val s = AppSettings(timezone = "UTC")
        val cases = listOf(
            LocalDate.of(2026, 12, 27) to listOf("05:59", "07:30", "12:37", "15:12", "17:35", "18:54"),
            LocalDate.of(2026, 9, 15) to listOf("04:45", "06:11", "12:31", "15:57", "18:42", "19:56"),
            LocalDate.of(2026, 10, 20) to listOf("05:11", "06:36", "12:20", "15:25", "17:56", "19:09"),
            LocalDate.of(2026, 12, 10) to listOf("05:50", "07:20", "12:28", "15:05", "17:27", "18:47")
        )
        for ((date, want) in cases) {
            val t = PrayerCalculator.compute(casablanca, s, date).times
            prayerOrder.forEachIndexed { i, p ->
                val got = t.getValue(p)
                val gotMin = got.hour * 60 + got.minute
                val w = want[i].split(":")
                val wantMin = w[0].toInt() * 60 + w[1].toInt()
                assertTrue("$date $p: $gotMin != $wantMin", Math.abs(gotMin - wantMin) <= 1)
            }
        }
    }

    /** يوم يطابق فيه الجدول تماماً: الظهر 12:31، المغرب 18:42، العشاء 19:56. */    @Test fun moroccoHabousMatchesOnePrintedDayExactly() {
        val s = AppSettings(timezone = "UTC")
        val t = PrayerCalculator.compute(casablanca, s, LocalDate.of(2026, 9, 15)).times
        val got = prayerOrder.map { t.getValue(it).let { z -> "%02d:%02d".format(z.hour, z.minute) } }
        assertEquals(listOf("04:45", "06:11", "12:31", "15:57", "18:42", "19:56"), got)
    }

    /**
     * قاعدة المغرب المدني المؤرَّخة: من 20 سبتمبر 2026 صار UTC+0،
     * فيعرض التطبيق توقيت الجدول المطبوع ولو كانت قاعدة توقيت الجهاز متأخرة (+01).
     */
    @Test fun moroccoShowsUtcZeroAfterTheSeptemberSwitch() {
        val t = PrayerCalculator.compute(casablanca, AppSettings(), LocalDate.of(2026, 12, 27)).times
        assertEquals(0, t.getValue(Prayer.FAJR).offset.totalSeconds)
        assertEquals("05:59", "%02d:%02d".format(t.getValue(Prayer.FAJR).hour, t.getValue(Prayer.FAJR).minute))
        assertEquals("07:30", "%02d:%02d".format(t.getValue(Prayer.SUNRISE).hour, t.getValue(Prayer.SUNRISE).minute))
        assertEquals("18:54", "%02d:%02d".format(t.getValue(Prayer.ISHA).hour, t.getValue(Prayer.ISHA).minute))
    }

    /** قبل التحول يبقى الحكم لقاعدة توقيت الجهاز، وفي سبتمبر 2026 هي +01. */
    @Test fun moroccoKeepsTheDeviceRuleBeforeTheSwitch() {
        val t = PrayerCalculator.compute(casablanca, AppSettings(), LocalDate.of(2026, 9, 15)).times
        assertEquals(3600, t.getValue(Prayer.FAJR).offset.totalSeconds)
        assertEquals("07:11", "%02d:%02d".format(t.getValue(Prayer.SUNRISE).hour, t.getValue(Prayer.SUNRISE).minute))
    }
}
