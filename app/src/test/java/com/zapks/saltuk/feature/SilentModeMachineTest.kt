package com.zapks.saltuk.feature

import com.zapks.saltuk.feature.silent.RestoreDecision
import com.zapks.saltuk.feature.silent.SilentModeMachine
import com.zapks.saltuk.feature.silent.SilentState
import com.zapks.saltuk.feature.silent.StartDecision
import org.junit.Assert.*
import org.junit.Test

class SilentModeMachineTest {
    private val now = 1_000_000L

    @Test fun `normal phone applies silent and stores previous mode`() {
        val d = SilentModeMachine.start(SilentState(), SilentState.NORMAL, SilentState.SILENT, now, 15)
        assertTrue(d is StartDecision.Apply)
        d as StartDecision.Apply
        assertEquals(SilentState.SILENT, d.setMode)
        assertEquals(SilentState.NORMAL, d.state.previousMode)
        assertEquals(now + 15 * 60_000L, d.state.restoreAtMs)
    }

    @Test fun `already silent phone is skipped without storing`() {
        val d = SilentModeMachine.start(SilentState(), SilentState.SILENT, SilentState.SILENT, now, 15)
        assertTrue(d is StartDecision.Skip)
    }

    @Test fun `second prayer extends window keeping original previous mode`() {
        val st = SilentState(true, previousMode = SilentState.NORMAL, appliedMode = SilentState.SILENT, restoreAtMs = now + 5 * 60_000L)
        val d = SilentModeMachine.start(st, SilentState.SILENT, SilentState.SILENT, now, 15)
        assertTrue(d is StartDecision.Extend)
        d as StartDecision.Extend
        assertEquals(now + 15 * 60_000L, d.state.restoreAtMs)
        assertEquals(SilentState.NORMAL, d.state.previousMode)
    }

    @Test fun `manual change during window is not overwritten at restore`() {
        val st = SilentState(true, previousMode = SilentState.NORMAL, appliedMode = SilentState.SILENT, restoreAtMs = now - 1)
        val (off, d) = SilentModeMachine.onRestoreDue(st, SilentState.VIBRATE, now)
        assertEquals(RestoreDecision.KeepUserChoice, d)
        assertFalse(off.active)
    }

    @Test fun `restore brings back previous mode when mode untouched`() {
        val st = SilentState(true, previousMode = SilentState.VIBRATE, appliedMode = SilentState.SILENT, restoreAtMs = now - 1)
        val (off, d) = SilentModeMachine.onRestoreDue(st, SilentState.SILENT, now)
        assertEquals(RestoreDecision.Restore(SilentState.VIBRATE), d)
        assertFalse(off.active)
    }

    @Test fun `stale restore alarm after extend does nothing`() {
        val st = SilentState(true, previousMode = SilentState.NORMAL, appliedMode = SilentState.SILENT, restoreAtMs = now + 600_000L)
        val (st2, d) = SilentModeMachine.onRestoreDue(st, SilentState.SILENT, now)
        assertEquals(RestoreDecision.Nothing, d)
        assertTrue(st2.active)
    }

    @Test fun `disable restores only our applied mode`() {
        val st = SilentState(true, previousMode = SilentState.NORMAL, appliedMode = SilentState.SILENT, restoreAtMs = now + 99999)
        assertEquals(RestoreDecision.Restore(SilentState.NORMAL), SilentModeMachine.onDisable(st, SilentState.SILENT).second)
        assertEquals(RestoreDecision.KeepUserChoice, SilentModeMachine.onDisable(st, SilentState.VIBRATE).second)
    }

    @Test fun `inactive state does nothing on restore or disable`() {
        assertEquals(RestoreDecision.Nothing, SilentModeMachine.onRestoreDue(SilentState(), SilentState.NORMAL, now).second)
        assertEquals(RestoreDecision.Nothing, SilentModeMachine.onDisable(SilentState(), SilentState.NORMAL).second)
    }
}
