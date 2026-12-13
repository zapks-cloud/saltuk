package com.zapks.saltuk.feature.widgets

/**
 * جدول واحد يربط كل مزوّد (receiver) بودجته وبمعاينته. هو مصدر الحقيقة الوحيد،
 * ومُختبر في الوحدة، حتى لا يتبادل مزوّدان تخطيطاً أو ودجتاً بصمت.
 */
object WidgetCatalog {

    data class Entry(
        /** اسم صنف المستقبل كما هو في البيان. */
        val providerClass: String,
        /** اسم صنف الودجت الذي يرسمه هذا المزوّد. */
        val widgetClass: String,
        /** تخطيط المعاينة في المنتقي؛ يجب أن يطابق شكل الودجت الحقيقي. */
        val previewLayout: String
    )

    const val CLOCK_PROVIDER = "com.zapks.saltuk.feature.widgets.ClockWidgetReceiver"
    const val NEXT_PROVIDER = "com.zapks.saltuk.feature.widgets.NextPrayerWidgetReceiver"
    const val ALL_PROVIDER = "com.zapks.saltuk.feature.widgets.AllPrayersWidgetReceiver"
    const val ROW_PROVIDER = "com.zapks.saltuk.feature.widgets.CompactRowWidgetReceiver"

    val entries: List<Entry> = listOf(
        Entry(CLOCK_PROVIDER, "ClockWidget", "widget_preview_clock"),
        Entry(NEXT_PROVIDER, "NextPrayerWidget", "widget_preview_next"),
        Entry(ALL_PROVIDER, "AllPrayersWidget", "widget_preview_all"),
        Entry(ROW_PROVIDER, "CompactRowWidget", "widget_preview_row")
    )

    fun entryFor(providerClass: String): Entry? = entries.firstOrNull { it.providerClass == providerClass }
}

/**
 * فلترة أرقام الودجات الواردة في بثّ التحديث: يُقبل الرقم فقط إذا كان مالكه هذا المزوّد.
 * أندرويد يسلّم البثّ لأي مستقبل مُصدَّر، فبلا هذه الفلترة يمكن أن يُرسم تخطيط مزوّد
 * داخل رقم مزوّد آخر، وهو ما يجعل ودجتاً موضوعاً يتحوّل إلى نوع آخر.
 */
object WidgetIds {
    fun owned(requested: IntArray, providerClass: String, ownerOf: (Int) -> String?): IntArray =
        requested.filter { ownerOf(it) == providerClass }.toIntArray()
}
