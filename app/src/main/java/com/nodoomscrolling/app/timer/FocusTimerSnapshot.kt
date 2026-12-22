package com.nodoomscrolling.app.timer

/**
 * Reason a focus session ended and produced a [SessionSummary].
 */
enum class SessionEndReason {
    COMPLETED,
    EMERGENCY_EXIT,
}

/**
 * Pure-Kotlin record of a single pause interval during a focus session.
 */
data class PauseIntervalRecord(
    val pausedAtEpochMs: Long,
    val resumedAtEpochMs: Long,
    val durationSeconds: Long,
    val reason: String,
)

/**
 * Summary snapshot produced when a focus session finishes or exits early.
 */
data class SessionSummary(
    val startedAtEpochMs: Long,
    val endedAtEpochMs: Long,
    val plannedDurationSeconds: Long,
    val focusedDurationSeconds: Long,
    val totalElapsedSeconds: Long,
    val pausedDurationSeconds: Long,
    val pauseCount: Int,
    val endReason: SessionEndReason,
    val pauseLogs: List<PauseIntervalRecord> = emptyList(),
)

/**
 * Immutable snapshot emitted by [FocusTimerEngine] for UI and blocker consumers.
 */
data class FocusTimerSnapshot(
    val state: SessionState = SessionState.IDLE,
    val plannedDurationSeconds: Long = DEFAULT_DURATION_SECONDS,
    val remainingSeconds: Long = DEFAULT_DURATION_SECONDS,
    val elapsedSeconds: Long = 0L,
    val focusedSeconds: Long = 0L,
    val pausedSeconds: Long = 0L,
    val graceRemainingSeconds: Long = 0L,
    val pauseCount: Int = 0,
    val aiStatusMessage: String = DEFAULT_IDLE_MESSAGE,
    val lastSummary: SessionSummary? = null,
) {
    companion object {
        const val DEFAULT_DURATION_SECONDS: Long = 25L * 60L
        const val DEFAULT_IDLE_MESSAGE: String = "Ready to lock in"
    }
}

/**
 * Pure-Kotlin sink notified whenever timer state or remaining time changes.
 */
fun interface TimerBlockerSink {
    fun onSessionUpdated(state: SessionState, remainingSeconds: Long)
}

/**
 * Pure-Kotlin sink for persisting completed or emergency-exited sessions.
 */
fun interface TimerPersistenceSink {
    suspend fun onSessionFinished(summary: SessionSummary)
}

/**
 * Formats seconds as `MM:SS` (supports durations over 59 minutes without wrapping).
 */
fun formatTimerSeconds(totalSeconds: Long): String {
    val safeSeconds = totalSeconds.coerceAtLeast(0L)
    val minutes = safeSeconds / 60L
    val seconds = safeSeconds % 60L
    return "%02d:%02d".format(minutes, seconds)
}
