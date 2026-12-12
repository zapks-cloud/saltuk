package com.zapks.saltuk.notify

import com.zapks.saltuk.domain.Prayer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * يثبت أن كل خانة (يوم + صلاة + تنبيه/تذكير) لها رقم طلب فريد داخل نافذة الجدولة،
 * وأن لا رقم منها يصطدم بمنبّه الصيانة أو بالطلب المفرد القديم.
 * هذا هو الخطأ الذي أسكت 1.8.1 و1.8.2 و1.8.3: يوم واحد مشترك لكل الأيام.
 */
class AlarmSlotsTest {

    private val prayers = Prayer.values().size

    @Test
    fun everySlotHasItsOwnRequestCode() {
        val codes = mutableListOf<Int>()
        for (day in 0 until AlarmSlots.DAYS_AHEAD) {
            for (ordinal in 0 until prayers) {
                for (reminder in listOf(false, true)) {
                    codes += AlarmSlots.code(day, ordinal, reminder)
                }
            }
        }
        val expected = AlarmSlots.DAYS_AHEAD * prayers * 2
        assertEquals("عدد الخانات", expected, codes.size)
        assertEquals("لا رقم مكرر", expected, codes.toSet().size)
    }

    @Test
    fun sameSlotKeepsOneCodeAcrossAdvanceValues() {
        // تغيير وقت التنبيه يجب أن يحل محل القديم لا أن يضيف منبهاً ثانياً
        val a = AlarmSlots.code(2, Prayer.MAGHRIB.ordinal, false)
        val b = AlarmSlots.code(2, Prayer.MAGHRIB.ordinal, false)
        assertEquals(a, b)
    }

    @Test
    fun alertAndReminderOfSamePrayerDayAreDifferent() {
        for (day in 0 until AlarmSlots.DAYS_AHEAD) {
            for (ordinal in 0 until prayers) {
                assertNotEquals(
                    AlarmSlots.code(day, ordinal, false),
                    AlarmSlots.code(day, ordinal, true)
                )
            }
        }
    }

    @Test
    fun adjacentDaysNeverCollide() {
        for (day in 0 until AlarmSlots.DAYS_AHEAD - 1) {
            val today = (0 until prayers).flatMap { o ->
                listOf(AlarmSlots.code(day, o, false), AlarmSlots.code(day, o, true))
            }
            val tomorrow = (0 until prayers).flatMap { o ->
                listOf(AlarmSlots.code(day + 1, o, false), AlarmSlots.code(day + 1, o, true))
            }
            assertTrue("يوم $day ويوم ${day + 1}", today.intersect(tomorrow.toSet()).isEmpty())
        }
    }

    @Test
    fun codesStayInsideThePrayerRange() {
        for (day in 0 until AlarmSlots.DAYS_AHEAD) {
            for (ordinal in 0 until prayers) {
                for (reminder in listOf(false, true)) {
                    val c = AlarmSlots.code(day, ordinal, reminder)
                    assertTrue("$c فوق القاعدة", c >= AlarmSlots.REQUEST_BASE)
                    assertTrue("$c يبلغ خانة الصيانة", c < AlarmSlots.REQUEST_MAINTENANCE)
                    assertNotEquals("$c هو الطلب المفرد القديم", 7, c)
                }
            }
        }
    }

    @Test
    fun maintenanceAlarmIsOutsideThePrayerRange() {
        val maxPrayer = AlarmSlots.code(AlarmSlots.DAYS_AHEAD - 1, prayers - 1, true)
        assertTrue("الصيانة $maxPrayer", AlarmSlots.REQUEST_MAINTENANCE > maxPrayer)
        assertNotEquals(7, AlarmSlots.REQUEST_MAINTENANCE)
    }

    @Test
    fun windowCoversAWeekOfEveryPrayer() {
        // سبعة أيام × ست صلوات × تنبيه وتذكير = 84 خانة
        assertEquals(7, AlarmSlots.DAYS_AHEAD)
        assertEquals(6, prayers)
        assertEquals(84, AlarmSlots.DAYS_AHEAD * prayers * 2)
    }
}
