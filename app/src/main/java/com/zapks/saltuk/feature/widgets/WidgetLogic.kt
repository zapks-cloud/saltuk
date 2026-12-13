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
     * فهرس الصلاة الحالية: آخر صلاة بدأ وقتها ولم يأتِ وقت الصلاة التالية.
     * قبل الفجر لا صلاة حالية بعد (null)، فلا يُظلّل شيء.
     */
    fun currentIndex(times: List<ZonedDateTime>, now: ZonedDateTime): Int? =
        times.indices.lastOrNull { !times[it].isAfter(now) }

    /** نص العد التنازلي: ساعات ودقائق بأرقام لاتينية. */
    fun countdown(now: ZonedDateTime, target: ZonedDateTime): String {
        val m = java.time.Duration.between(now, target).toMinutes().coerceAtLeast(0)
        return "%d:%02d".format(m / 60, m % 60)
    }
}
