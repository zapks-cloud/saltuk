package com.zapks.saltuk.notify

import com.zapks.saltuk.domain.Prayer
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * اختبارات مضاد التكرار: رقم الطلب فريد لكل (خانة + صلاة + نوع)، فلا يلغي منبّهٌ
 * منبّهاً آخر بالخطأ، وحارس التسليم يسمح بتسليم واحد لكل (يوم + صلاة + نوع).
 */
class DuplicateDeliveryTest {

    @Test
    fun everySlotPrayerAndKindHasItsOwnRequestCode() {
        val codes = mutableListOf<Int>()
        for (slot in 0 until AlarmSlots.DAYS_AHEAD) {
            for (p in Prayer.values()) {
                codes += AlarmSlots.code(slot, p.ordinal, false)
                codes += AlarmSlots.code(slot, p.ordinal, true)
                codes += AlarmSlots.widgetCode(slot, p.ordinal)
            }
        }
        codes += AlarmSlots.REQUEST_MAINTENANCE
        assertEquals("رقم طلب مكرر يجعل منبّهين يلغي أحدهما الآخر", codes.size, codes.toSet().size)
    }

    @Test
    fun widgetCodesStayOutOfTheAlertRange() {
        for (slot in 0 until AlarmSlots.DAYS_AHEAD) {
            for (p in Prayer.values()) {
                val w = AlarmSlots.widgetCode(slot, p.ordinal)
                for (o in 0 until AlarmSlots.DAYS_AHEAD) {
                    for (q in Prayer.values()) {
                        assertTrue(w != AlarmSlots.code(o, q.ordinal, false))
                        assertTrue(w != AlarmSlots.code(o, q.ordinal, true))
                    }
                }
            }
        }
    }

    @Test
    fun sameDeliveryKeyIsRejectedTheSecondTime() {
        val day = "2026-12-29"
        val key = DeliveryGuard.key(LocalDate.parse(day), Prayer.FAJR, 0)
        assertFalse(DeliveryGuard.isDuplicate(day, emptySet(), day, key))
        val after = DeliveryGuard.nextKeys(day, emptySet(), day, key)
        assertTrue(DeliveryGuard.isDuplicate(day, after, day, key))
    }

    @Test
    fun aNewDayStartsClean() {
        val key = DeliveryGuard.key(LocalDate.parse("2026-12-29"), Prayer.FAJR, 0)
        val stored = setOf(key)
        assertFalse(DeliveryGuard.isDuplicate("2026-12-28", stored, "2026-12-29", key))
        val next = DeliveryGuard.nextKeys("2026-12-28", stored, "2026-12-29", key)
        assertEquals(setOf(key), next)
    }

    @Test
    fun theAlertAndTheReminderAreSeparateDeliveries() {
        val date = LocalDate.parse("2026-12-29")
        val alert = DeliveryGuard.key(date, Prayer.DHUHR, 0)
        val reminder = DeliveryGuard.key(date, Prayer.DHUHR, 15)
        val after = DeliveryGuard.nextKeys("2026-12-29", emptySet(), "2026-12-29", alert)
        assertFalse(DeliveryGuard.isDuplicate("2026-12-29", after, "2026-12-29", reminder))
    }
}
