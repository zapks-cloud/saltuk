package com.zapks.saltuk.feature

import com.zapks.saltuk.feature.adhan.AdhanLock
import com.zapks.saltuk.feature.adhan.AdhanLockState
import com.zapks.saltuk.feature.adhan.dismissVisible
import com.zapks.saltuk.feature.adhan.lockAfterConfirmation
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** اختبارات آلة حالة «قفل شاشة الأذان» وقواعد الواجهة المرتبطة بها. */
class AdhanLockTest {

    @Test
    fun settingOff_neverLocks() {
        val s = AdhanLockState(enabled = false)
        s.start(nowMs = 0)
        assertFalse(s.active)
        assertFalse(s.consumesBackPress())
    }

    @Test
    fun settingOn_locksUntilAudioEnds() {
        val s = AdhanLockState(enabled = true)
        s.start(nowMs = 1_000)
        assertTrue(s.active)
        assertTrue(s.consumesBackPress())
        s.onAudioEnded()
        assertFalse(s.active)
        assertFalse(s.consumesBackPress())
    }

    @Test
    fun settingOn_endsAtFiveMinuteMaximum() {
        val s = AdhanLockState(enabled = true)
        s.start(nowMs = 0)
        s.onTick(AdhanLock.MAX_DURATION_MS - 1)
        assertTrue(s.active)
        s.onTick(AdhanLock.MAX_DURATION_MS)
        assertFalse(s.active)
    }

    @Test
    fun settingOn_interruptionEndsLockAndDoesNotResume() {
        val s = AdhanLockState(enabled = true)
        s.start(nowMs = 0)
        s.onInterrupted()
        assertFalse(s.active)
        s.onTick(10_000)
        assertFalse(s.active)
    }

    @Test
    fun backPressIsConsumedOnlyWhileLocked() {
        val locked = AdhanLockState(enabled = true).apply { start(0) }
        val unlocked = AdhanLockState(enabled = false).apply { start(0) }
        assertTrue(locked.consumesBackPress())
        assertFalse(unlocked.consumesBackPress())
    }

    @Test
    fun dismissButtonHiddenOnlyWhenSettingOn() {
        assertFalse(dismissVisible(lockEnabled = true))
        assertTrue(dismissVisible(lockEnabled = false))
    }

    @Test
    fun cancellingTheConfirmationLeavesTheSettingOff() {
        assertFalse(lockAfterConfirmation(confirmed = false, previous = false))
        assertTrue(lockAfterConfirmation(confirmed = true, previous = false))
        // الإلغاء لا يغيّر إعداداً كان مفعّلاً سابقاً
        assertTrue(lockAfterConfirmation(confirmed = false, previous = true))
    }
}
