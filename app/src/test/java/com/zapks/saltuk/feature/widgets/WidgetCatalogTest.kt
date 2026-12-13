package com.zapks.saltuk.feature.widgets

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * يمنع عودة خلط الودجات بصمت: كل مزوّد له ودجته ومعاينته، والأرقام الغريبة تُرفض.
 */
class WidgetCatalogTest {

    @Test
    fun fourProvidersOnly() {
        assertEquals(4, WidgetCatalog.entries.size)
    }

    @Test
    fun everyProviderIsUnique() {
        val providers = WidgetCatalog.entries.map { it.providerClass }
        assertEquals(providers.size, providers.toSet().size)
    }

    @Test
    fun everyProviderHasItsOwnWidgetClass() {
        val widgets = WidgetCatalog.entries.map { it.widgetClass }
        assertEquals("ودجتان تشتركان في صنف واحد", widgets.size, widgets.toSet().size)
    }

    @Test
    fun everyProviderHasItsOwnPreview() {
        val previews = WidgetCatalog.entries.map { it.previewLayout }
        assertEquals("معاينتان متطابقتان", previews.size, previews.toSet().size)
    }

    @Test
    fun providersMatchTheirWidgets() {
        assertEquals("ClockWidget", WidgetCatalog.entryFor(WidgetCatalog.CLOCK_PROVIDER)?.widgetClass)
        assertEquals("NextPrayerWidget", WidgetCatalog.entryFor(WidgetCatalog.NEXT_PROVIDER)?.widgetClass)
        assertEquals("AllPrayersWidget", WidgetCatalog.entryFor(WidgetCatalog.ALL_PROVIDER)?.widgetClass)
        assertEquals("CompactRowWidget", WidgetCatalog.entryFor(WidgetCatalog.ROW_PROVIDER)?.widgetClass)
    }

    @Test
    fun previewsMatchTheirWidgets() {
        assertEquals("widget_preview_clock", WidgetCatalog.entryFor(WidgetCatalog.CLOCK_PROVIDER)?.previewLayout)
        assertEquals("widget_preview_next", WidgetCatalog.entryFor(WidgetCatalog.NEXT_PROVIDER)?.previewLayout)
        assertEquals("widget_preview_all", WidgetCatalog.entryFor(WidgetCatalog.ALL_PROVIDER)?.previewLayout)
        assertEquals("widget_preview_row", WidgetCatalog.entryFor(WidgetCatalog.ROW_PROVIDER)?.previewLayout)
    }

    @Test
    fun unknownProviderIsNotInTheTable() {
        assertNull(WidgetCatalog.entryFor("com.zapks.saltuk.feature.widgets.SomeOtherReceiver"))
        assertNotNull(WidgetCatalog.entryFor(WidgetCatalog.ROW_PROVIDER))
    }

    @Test
    fun ownershipFilterKeepsOnlyOwnIds() {
        val owners = mapOf(11 to WidgetCatalog.ROW_PROVIDER, 12 to WidgetCatalog.CLOCK_PROVIDER, 13 to WidgetCatalog.ROW_PROVIDER)
        val kept = WidgetIds.owned(intArrayOf(11, 12, 13), WidgetCatalog.ROW_PROVIDER) { owners[it] }
        assertEquals(listOf(11, 13), kept.toList())
    }

    @Test
    fun ownershipFilterDropsForeignAndUnknownIds() {
        val owners = mapOf(21 to WidgetCatalog.CLOCK_PROVIDER)
        val kept = WidgetIds.owned(intArrayOf(21, 22, 23), WidgetCatalog.ROW_PROVIDER) { owners[it] }
        assertTrue("لا رقم أجنبي ولا مجهول", kept.isEmpty())
    }

    @Test
    fun ownershipFilterIsStableForTheSameInput() {
        val owners = mapOf(31 to WidgetCatalog.ALL_PROVIDER, 32 to WidgetCatalog.ALL_PROVIDER)
        val a = WidgetIds.owned(intArrayOf(31, 32), WidgetCatalog.ALL_PROVIDER) { owners[it] }.toList()
        val b = WidgetIds.owned(intArrayOf(31, 32), WidgetCatalog.ALL_PROVIDER) { owners[it] }.toList()
        assertEquals(a, b)
        assertEquals(listOf(31, 32), a)
    }
}
