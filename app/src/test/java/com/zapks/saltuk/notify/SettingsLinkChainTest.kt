package com.zapks.saltuk.notify

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** سلسلة الشاشات الاحتياطية لفتح إعدادات النظام. */
class SettingsLinkChainTest {

    private fun label(i: String) = i

    @Test
    fun fallsThroughToTheNextScreenWhenTheFirstIsMissing() {
        val chain = listOf("request", "list", "details")
        // أول خيارين غير متاحين على هذا الجهاز
        val picked = SystemReadiness.firstResolvable(chain) { it == "details" }
        assertEquals("details", picked)
    }

    @Test
    fun usesTheDirectScreenWhenTheDeviceHasIt() {
        val chain = listOf("request", "list", "details")
        assertEquals("request", SystemReadiness.firstResolvable(chain) { true })
    }

    @Test
    fun returnsNullWhenNoScreenExists() {
        val chain = listOf("request", "list", "details")
        assertNull(SystemReadiness.firstResolvable(chain) { false })
    }

    @Test
    fun aThrowingResolverIsTreatedAsUnavailable() {
        val chain = listOf("request", "details")
        // محاكاة packageManager يرمي استثناءً على الخيار الأول
        val picked = SystemReadiness.firstResolvable(chain) { i ->
            if (i == "request") throw IllegalStateException("no activity") else true
        }
        assertEquals("details", picked)
    }
}
