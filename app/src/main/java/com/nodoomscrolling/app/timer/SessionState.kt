package com.nodoomscrolling.app.timer

/**
 * Canonical session lifecycle states for No Doomscrolling.
 * See docs/ARCHITECTURE.md for the full transition table and invariants.
 */
enum class SessionState {
    IDLE,
    RUNNING_FOCUSED,
    GRACE_PERIOD,
    PAUSED_DISTRACTED,
    COMPLETED,
}

sealed interface SessionEvent {
    data object StartSession : SessionEvent
    data object DistractionDetected : SessionEvent
    data object FocusRestored : SessionEvent
    data object GracePeriodExpired : SessionEvent
    data object TimerCompleted : SessionEvent
    data object EmergencyExit : SessionEvent
    data object Reset : SessionEvent
}
