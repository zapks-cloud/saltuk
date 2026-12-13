package com.zapks.saltuk.feature.widgets

import java.time.ZonedDateTime

/** حساب موعد التحديث التالي للأدوات: عند أقرب وقت صلاة قادم أو منتصف الليل، أيهما أقرب. بلا تحديث كل دقيقة. */
object WidgetLogic {
    fun nextUpdate(now: ZonedDateTime, prayerTimes: List<ZonedDateTime>): ZonedDateTime {
        val midnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
        val nextPrayer = prayerTimes.filter { it.isAfter(now) }.minOrNull()
        return if (nextPrayer != null && nextPrayer.isBefore(midnight)) nextPrayer else midnight
    }

    /**
     * فهرس الصلاة القادمة: أول صلاة لم يدخل وقتها بعد.
     * بعد العشاء لا صلاة قادمة في قائمة اليوم، فالقادمة هي فجر الغد (الفهرس ٠).
     */
    fun nextIndex(times: List<ZonedDateTime>, now: ZonedDateTime): Int =
        times.indexOfFirst { it.isAfter(now) }.let { if (it >= 0) it else 0 }

    /**
     * فهرس الصلاة المظللة: الصلاة التي يُرفع أذانها الآن، وإلا الصلاة القادمة.
     * بعد انتهاء الأذان يُمسح المؤشر فتنتقل التظليلة إلى الصلاة التالية.
     */
    fun highlightIndex(times: List<ZonedDateTime>, now: ZonedDateTime, activeOrdinal: Int?): Int =
        activeOrdinal?.takeIf { it in times.indices } ?: nextIndex(times, now)

    /** نص العد التنازلي: ساعات ودقائق بأرقام لاتينية. */
    fun countdown(now: ZonedDateTime, target: ZonedDateTime): String {
        val m = java.time.Duration.between(now, target).toMinutes().coerceAtLeast(0)
        return "%d:%02d".format(m / 60, m % 60)
    }
}
