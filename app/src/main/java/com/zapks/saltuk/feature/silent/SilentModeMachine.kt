package com.zapks.saltuk.feature.silent

/**
 * آلة حالات وضع الصامت أثناء الصلاة (منطق خالص بلا اعتماد على أندرويد، لسهولة الاختبار).
 * أنماط الرنين: 0 صامت، 1 اهتزاز، 2 عادي (مثل AudioManager).
 */
data class SilentState(val active: Boolean = false, val previousMode: Int = NORMAL, val appliedMode: Int = NORMAL, val restoreAtMs: Long = 0L) {
    companion object { const val SILENT = 0; const val VIBRATE = 1; const val NORMAL = 2 }
}

sealed class StartDecision {
    /** الجهاز أصلاً صامت أو يهتز: لا نغيّر شيئاً ولا نخزّن شيئاً */
    object Skip : StartDecision()
    data class Apply(val state: SilentState, val setMode: Int) : StartDecision()
    /** صلاة أخرى بدأت قبل انتهاء النافذة: نمدّد الموعد ونُبقي النمط السابق الأصلي */
    data class Extend(val state: SilentState) : StartDecision()
}

sealed class RestoreDecision {
    object Nothing : RestoreDecision()
    data class Restore(val mode: Int) : RestoreDecision()
    /** غيّر المستخدم النمط يدوياً أثناء النافذة: لا نكتب فوق اختياره */
    object KeepUserChoice : RestoreDecision()
}

object SilentModeMachine {
    fun start(state: SilentState, currentMode: Int, targetMode: Int, nowMs: Long, windowMin: Int): StartDecision {
        val until = nowMs + windowMin * 60_000L
        if (state.active) {
            // إن كان النمط الحالي ما طبّقناه فقط نمدّد، وإلا فالمستخدم غيّره فلا نتدخل
            return if (currentMode == state.appliedMode) StartDecision.Extend(state.copy(restoreAtMs = maxOf(state.restoreAtMs, until)))
            else StartDecision.Skip
        }
        if (currentMode != SilentState.NORMAL) return StartDecision.Skip
        return StartDecision.Apply(SilentState(true, currentMode, targetMode, until), targetMode)
    }

    fun onRestoreDue(state: SilentState, currentMode: Int, nowMs: Long): Pair<SilentState, RestoreDecision> {
        if (!state.active) return state to RestoreDecision.Nothing
        if (nowMs < state.restoreAtMs) return state to RestoreDecision.Nothing // موعد قديم بعد تمديد
        val off = SilentState()
        return if (currentMode == state.appliedMode) off to RestoreDecision.Restore(state.previousMode)
        else off to RestoreDecision.KeepUserChoice
    }

    /** عند تعطيل الميزة: نستعيد النمط فقط إن كان ما زال كما طبّقناه. */
    fun onDisable(state: SilentState, currentMode: Int): Pair<SilentState, RestoreDecision> {
        if (!state.active) return state to RestoreDecision.Nothing
        val off = SilentState()
        return if (currentMode == state.appliedMode) off to RestoreDecision.Restore(state.previousMode) else off to RestoreDecision.KeepUserChoice
    }
}
