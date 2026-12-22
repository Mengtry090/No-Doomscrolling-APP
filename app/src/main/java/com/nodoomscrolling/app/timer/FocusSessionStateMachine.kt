package com.nodoomscrolling.app.timer

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Pure, deterministic state machine governing focus session transitions.
 * Invalid transitions are ignored so callers cannot corrupt session state.
 */
class FocusSessionStateMachine(
    initialState: SessionState = SessionState.IDLE,
) {
    private val _state = MutableStateFlow(initialState)
    val state: StateFlow<SessionState> = _state.asStateFlow()

    fun onEvent(event: SessionEvent): SessionState {
        val next = transition(_state.value, event)
        _state.value = next
        return next
    }

    companion object {
        fun transition(current: SessionState, event: SessionEvent): SessionState = when (current) {
            SessionState.IDLE -> when (event) {
                SessionEvent.StartSession -> SessionState.RUNNING_FOCUSED
                else -> current
            }

            SessionState.RUNNING_FOCUSED -> when (event) {
                SessionEvent.DistractionDetected -> SessionState.GRACE_PERIOD
                SessionEvent.TimerCompleted -> SessionState.COMPLETED
                SessionEvent.EmergencyExit,
                SessionEvent.Reset -> SessionState.IDLE
                else -> current
            }

            SessionState.GRACE_PERIOD -> when (event) {
                SessionEvent.FocusRestored -> SessionState.RUNNING_FOCUSED
                SessionEvent.GracePeriodExpired -> SessionState.PAUSED_DISTRACTED
                SessionEvent.TimerCompleted -> SessionState.COMPLETED
                SessionEvent.EmergencyExit,
                SessionEvent.Reset -> SessionState.IDLE
                else -> current
            }

            SessionState.PAUSED_DISTRACTED -> when (event) {
                SessionEvent.FocusRestored -> SessionState.RUNNING_FOCUSED
                SessionEvent.EmergencyExit,
                SessionEvent.Reset -> SessionState.IDLE
                else -> current
            }

            SessionState.COMPLETED -> when (event) {
                SessionEvent.Reset -> SessionState.IDLE
                SessionEvent.StartSession -> SessionState.RUNNING_FOCUSED
                else -> current
            }
        }
    }
}
