package com.zapks.saltuk.feature.fajr

/** عدّاد غفوة المنبه: منطق خالص للاختبار. */
data class SnoozeCounter(val count: Int = 0, val max: Int = 3) {
    fun canSnooze(): Boolean = count < max
    fun snooze(): SnoozeCounter = if (canSnooze()) copy(count = count + 1) else this
    fun reset(): SnoozeCounter = copy(count = 0)
}

object FajrLogic {
    /** وقت رنين المنبه = وقت الفجر ناقص الإزاحة (0 إلى 60 دقيقة). */
    fun ringTime(fajrMs: Long, offsetMin: Int): Long = fajrMs - offsetMin.coerceIn(0, 60) * 60_000L
    fun snoozeAt(nowMs: Long, snoozeMin: Int): Long = nowMs + snoozeMin * 60_000L
}
