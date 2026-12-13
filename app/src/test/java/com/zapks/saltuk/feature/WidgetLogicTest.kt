package com.zapks.saltuk.feature

import com.zapks.saltuk.feature.widgets.WidgetLogic
import org.junit.Assert.*
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class WidgetLogicTest {
    private val zone: ZoneId = ZoneId.of("Africa/Casablanca")
    private fun at(h: Int, m: Int) = ZonedDateTime.of(2026, 12, 4, h, m, 0, 0, zone)

    /** أوقات لقطة الهاتف نفسها: فجر 05:50، ظهر 12:20، عصر 15:03، مغرب 17:21، عشاء 18:44. */
    private val shot = listOf(at(5, 50), at(12, 20), at(15, 3), at(17, 21), at(18, 44))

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

    /** التظليل يدل على الصلاة القادمة: 17:14 والعصر 15:03، فالمظلل المغرب لا العصر. */
    @Test fun `screenshot frame highlights the next prayer maghrib not asr`() {
        assertEquals(3, WidgetLogic.nextIndex(shot, at(17, 14)))   // المغرب
        assertEquals(3, WidgetLogic.nextIndex(shot, at(15, 4)))    // بعد دخول العصر: القادمة المغرب
        assertEquals(2, WidgetLogic.nextIndex(shot, at(13, 0)))    // بعد دخول الظهر: القادمة العصر
        assertEquals(0, WidgetLogic.nextIndex(shot, at(5, 0)))     // قبل الفجر: الفجر
    }

    /** الانتقال عند الحدود: لحظة دخول الوقت تنتقل القادمة إلى ما بعدها. */
    @Test fun `highlight moves exactly at each prayer boundary`() {
        assertEquals(3, WidgetLogic.nextIndex(shot, at(17, 20)))
        assertEquals(4, WidgetLogic.nextIndex(shot, at(17, 21)))   // دخل المغرب: القادمة العشاء
        assertEquals(4, WidgetLogic.nextIndex(shot, at(18, 43)))
        assertEquals(0, WidgetLogic.nextIndex(shot, at(18, 44)))   // دخل العشاء: القادمة فجر الغد
    }

    /** بعد العشاء وحتى منتصف الليل: القادمة فجر الغد، ولا يبقى التظليل على العشاء. */
    @Test fun `after isha the next prayer is tomorrow fajr`() {
        assertEquals(0, WidgetLogic.nextIndex(shot, at(22, 30)))
        assertEquals(0, WidgetLogic.nextIndex(shot, at(23, 59)))
        assertEquals(0, WidgetLogic.nextIndex(shot, at(0, 30)))
    }

    /** جدول التحديث يطابق حدود التظليل: كل وقت صلاة ثم منتصف الليل. */
    @Test fun `update schedule follows the highlight boundaries`() {
        assertEquals(at(17, 21), WidgetLogic.nextUpdate(at(17, 14), shot))
        assertEquals(at(18, 44), WidgetLogic.nextUpdate(at(17, 21), shot))
        assertEquals(at(0, 0).plusDays(1), WidgetLogic.nextUpdate(at(18, 44), shot))
    }
}
