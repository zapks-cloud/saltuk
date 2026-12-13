package com.zapks.saltuk.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** إشعار التحديث: مرة واحدة لكل إصدار أحدث، ولا شيء للإصدار المثبّت أو الأقدم. */
class UpdateNotifyRulesTest {

    @Test fun `notifies for a newer release when nothing was notified`() {
        assertTrue(UpdateNotifyRules.shouldNotify("v1.9.1", "1.9.0", null))
    }

    @Test fun `no notification for the installed release`() {
        assertFalse(UpdateNotifyRules.shouldNotify("v1.9.0", "1.9.0", null))
        assertFalse(UpdateNotifyRules.shouldNotify("1.9.0", "1.9.0", "v1.9.0"))
    }

    @Test fun `no notification for an older release`() {
        assertFalse(UpdateNotifyRules.shouldNotify("v1.8.7", "1.9.0", null))
    }

    @Test fun `no duplicate for the same version already notified`() {
        assertFalse(UpdateNotifyRules.shouldNotify("v1.9.1", "1.9.0", "1.9.1"))
        assertFalse(UpdateNotifyRules.shouldNotify("1.9.1", "1.9.0", "v1.9.1"))
    }

    @Test fun `a later newer version notifies again`() {
        assertTrue(UpdateNotifyRules.shouldNotify("v1.9.2", "1.9.0", "1.9.1"))
        assertTrue(UpdateNotifyRules.shouldNotify("v1.10.0", "1.9.0", "1.9.9"))
    }
}
