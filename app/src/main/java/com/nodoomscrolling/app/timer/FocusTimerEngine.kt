package com.nodoomscrolling.app.timer

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Pure Kotlin + Coroutines focus timer coordinator driven by [FocusSessionStateMachine].
 * Keeps zero Android, Compose, CameraX, or Room dependencies so it can be unit tested
 * deterministically on the JVM.
 */
class FocusTimerEngine(
    private val scope: CoroutineScope,
    private val stateMachine: FocusSessionStateMachine = FocusSessionStateMachine(),
    private val blockerSink: TimerBlockerSink = TimerBlockerSink { _, _ -> },
    private val persistenceSink: TimerPersistenceSink = TimerPersistenceSink { },
    private val clockMs: () -> Long = { System.currentTimeMillis() },
) {
    private val _snapshot = MutableStateFlow(FocusTimerSnapshot())
    val snapshot: StateFlow<FocusTimerSnapshot> = _snapshot.asStateFlow()

    private var tickJob: Job? = null
    private var configuredGraceSeconds: Long = DEFAULT_GRACE_SECONDS
    private var sessionStartedAtEpochMs: Long = 0L
    private var activePauseStartedAtEpochMs: Long? = null
    private var activePauseDurationSeconds: Long = 0L
    private val sessionPauseLogs = mutableListOf<PauseIntervalRecord>()

    fun startSession(
        durationSeconds: Long,
        gracePeriodSeconds: Long = DEFAULT_GRACE_SECONDS,
    ) {
        val safeDuration = durationSeconds.coerceAtLeast(1L)
        configuredGraceSeconds = gracePeriodSeconds.coerceAtLeast(0L)

        val current = stateMachine.state.value
        if (current != SessionState.IDLE && current != SessionState.COMPLETED) {
            return
        }

        val nextState = stateMachine.onEvent(SessionEvent.StartSession)
        if (nextState != SessionState.RUNNING_FOCUSED) {
            return
        }

        tickJob?.cancel()
        sessionStartedAtEpochMs = clockMs()
        activePauseStartedAtEpochMs = null
        activePauseDurationSeconds = 0L
        sessionPauseLogs.clear()

        val initialSnapshot = FocusTimerSnapshot(
            state = nextState,
            plannedDurationSeconds = safeDuration,
            remainingSeconds = safeDuration,
            elapsedSeconds = 0L,
            focusedSeconds = 0L,
            pausedSeconds = 0L,
            graceRemainingSeconds = 0L,
            pauseCount = 0,
            aiStatusMessage = STATUS_FOCUSED,
            lastSummary = null,
        )
        _snapshot.value = initialSnapshot
        blockerSink.onSessionUpdated(nextState, safeDuration)
        startTicker()
    }

    fun onDistractionDetected() {
        val currentState = stateMachine.state.value
        if (currentState != SessionState.RUNNING_FOCUSED) {
            return
        }

        val nextState = stateMachine.onEvent(SessionEvent.DistractionDetected)
        if (nextState != SessionState.GRACE_PERIOD) {
            return
        }

        if (configuredGraceSeconds == 0L) {
            enterPausedDistracted()
            return
        }

        val updated = _snapshot.value.copy(
            state = SessionState.GRACE_PERIOD,
            graceRemainingSeconds = configuredGraceSeconds,
            aiStatusMessage = "Distraction detected — grace period (${configuredGraceSeconds}s)",
        )
        _snapshot.value = updated
        blockerSink.onSessionUpdated(updated.state, updated.remainingSeconds)
    }

    fun onFocusRestored() {
        val currentState = stateMachine.state.value
        if (currentState != SessionState.GRACE_PERIOD &&
            currentState != SessionState.PAUSED_DISTRACTED
        ) {
            return
        }

        val wasPaused = currentState == SessionState.PAUSED_DISTRACTED
        val nextState = stateMachine.onEvent(SessionEvent.FocusRestored)
        if (nextState != SessionState.RUNNING_FOCUSED) {
            return
        }

        if (wasPaused) {
            closeActivePauseInterval(clockMs())
        }

        val updated = _snapshot.value.copy(
            state = SessionState.RUNNING_FOCUSED,
            graceRemainingSeconds = 0L,
            aiStatusMessage = if (wasPaused) STATUS_RESUMED else STATUS_FOCUSED,
        )
        _snapshot.value = updated
        blockerSink.onSessionUpdated(updated.state, updated.remainingSeconds)
    }

    fun emergencyExit() {
        val currentState = stateMachine.state.value
        if (currentState == SessionState.IDLE || currentState == SessionState.COMPLETED) {
            return
        }

        tickJob?.cancel()
        tickJob = null

        val endedAt = clockMs()
        if (currentState == SessionState.PAUSED_DISTRACTED) {
            closeActivePauseInterval(endedAt)
        }

        val current = _snapshot.value
        val summary = SessionSummary(
            startedAtEpochMs = sessionStartedAtEpochMs,
            endedAtEpochMs = endedAt,
            plannedDurationSeconds = current.plannedDurationSeconds,
            focusedDurationSeconds = current.focusedSeconds,
            totalElapsedSeconds = current.elapsedSeconds,
            pausedDurationSeconds = current.pausedSeconds,
            pauseCount = current.pauseCount,
            endReason = SessionEndReason.EMERGENCY_EXIT,
            pauseLogs = sessionPauseLogs.toList(),
        )

        val nextState = stateMachine.onEvent(SessionEvent.EmergencyExit)
        _snapshot.value = current.copy(
            state = nextState,
            remainingSeconds = 0L,
            graceRemainingSeconds = 0L,
            aiStatusMessage = STATUS_EMERGENCY_EXIT,
            lastSummary = summary,
        )
        blockerSink.onSessionUpdated(nextState, 0L)
        scope.launch {
            persistenceSink.onSessionFinished(summary)
        }
    }

    fun reset() {
        tickJob?.cancel()
        tickJob = null
        activePauseStartedAtEpochMs = null
        activePauseDurationSeconds = 0L
        sessionPauseLogs.clear()

        val nextState = stateMachine.onEvent(SessionEvent.Reset)
        _snapshot.value = FocusTimerSnapshot(
            state = nextState,
            plannedDurationSeconds = _snapshot.value.plannedDurationSeconds,
            remainingSeconds = _snapshot.value.plannedDurationSeconds,
            aiStatusMessage = FocusTimerSnapshot.DEFAULT_IDLE_MESSAGE,
            lastSummary = null,
        )
        blockerSink.onSessionUpdated(nextState, 0L)
    }

    private fun startTicker() {
        tickJob?.cancel()
        tickJob = scope.launch {
            while (true) {
                delay(TICK_INTERVAL_MS)
                val shouldContinue = processOneSecondTick()
                if (!shouldContinue) {
                    break
                }
            }
        }
    }

    private fun processOneSecondTick(): Boolean {
        val current = _snapshot.value
        return when (stateMachine.state.value) {
            SessionState.RUNNING_FOCUSED -> {
                val nextRemaining = (current.remainingSeconds - 1L).coerceAtLeast(0L)
                val nextElapsed = current.elapsedSeconds + 1L
                val nextFocused = current.focusedSeconds + 1L

                if (nextRemaining == 0L) {
                    completeSession(
                        focusedSeconds = nextFocused,
                        elapsedSeconds = nextElapsed,
                        pausedSeconds = current.pausedSeconds,
                    )
                    false
                } else {
                    _snapshot.value = current.copy(
                        remainingSeconds = nextRemaining,
                        elapsedSeconds = nextElapsed,
                        focusedSeconds = nextFocused,
                    )
                    blockerSink.onSessionUpdated(SessionState.RUNNING_FOCUSED, nextRemaining)
                    true
                }
            }

            SessionState.GRACE_PERIOD -> {
                val nextRemaining = (current.remainingSeconds - 1L).coerceAtLeast(0L)
                val nextElapsed = current.elapsedSeconds + 1L
                val nextFocused = current.focusedSeconds + 1L
                val nextGrace = (current.graceRemainingSeconds - 1L).coerceAtLeast(0L)

                if (nextRemaining == 0L) {
                    completeSession(
                        focusedSeconds = nextFocused,
                        elapsedSeconds = nextElapsed,
                        pausedSeconds = current.pausedSeconds,
                    )
                    false
                } else {
                    _snapshot.value = current.copy(
                        remainingSeconds = nextRemaining,
                        elapsedSeconds = nextElapsed,
                        focusedSeconds = nextFocused,
                        graceRemainingSeconds = nextGrace,
                        aiStatusMessage = if (nextGrace > 0L) {
                            "Distraction detected — grace period (${nextGrace}s)"
                        } else {
                            STATUS_PAUSED
                        },
                    )
                    if (nextGrace == 0L) {
                        enterPausedDistracted()
                    } else {
                        blockerSink.onSessionUpdated(SessionState.GRACE_PERIOD, nextRemaining)
                    }
                    true
                }
            }

            SessionState.PAUSED_DISTRACTED -> {
                activePauseDurationSeconds += 1L
                val nextElapsed = current.elapsedSeconds + 1L
                val nextPaused = current.pausedSeconds + 1L
                _snapshot.value = current.copy(
                    elapsedSeconds = nextElapsed,
                    pausedSeconds = nextPaused,
                )
                blockerSink.onSessionUpdated(SessionState.PAUSED_DISTRACTED, current.remainingSeconds)
                true
            }

            SessionState.IDLE,
            SessionState.COMPLETED -> false
        }
    }

    private fun enterPausedDistracted() {
        val nextState = stateMachine.onEvent(SessionEvent.GracePeriodExpired)
        if (nextState != SessionState.PAUSED_DISTRACTED) {
            return
        }

        activePauseStartedAtEpochMs = clockMs()
        activePauseDurationSeconds = 0L

        val current = _snapshot.value
        val updated = current.copy(
            state = SessionState.PAUSED_DISTRACTED,
            graceRemainingSeconds = 0L,
            pauseCount = current.pauseCount + 1,
            aiStatusMessage = STATUS_PAUSED,
        )
        _snapshot.value = updated
        blockerSink.onSessionUpdated(SessionState.PAUSED_DISTRACTED, updated.remainingSeconds)
    }

    private fun completeSession(
        focusedSeconds: Long,
        elapsedSeconds: Long,
        pausedSeconds: Long,
    ) {
        val endedAt = clockMs()
        val current = _snapshot.value
        val summary = SessionSummary(
            startedAtEpochMs = sessionStartedAtEpochMs,
            endedAtEpochMs = endedAt,
            plannedDurationSeconds = current.plannedDurationSeconds,
            focusedDurationSeconds = focusedSeconds,
            totalElapsedSeconds = elapsedSeconds,
            pausedDurationSeconds = pausedSeconds,
            pauseCount = current.pauseCount,
            endReason = SessionEndReason.COMPLETED,
            pauseLogs = sessionPauseLogs.toList(),
        )

        val nextState = stateMachine.onEvent(SessionEvent.TimerCompleted)
        _snapshot.value = current.copy(
            state = nextState,
            remainingSeconds = 0L,
            elapsedSeconds = elapsedSeconds,
            focusedSeconds = focusedSeconds,
            pausedSeconds = pausedSeconds,
            graceRemainingSeconds = 0L,
            aiStatusMessage = STATUS_COMPLETED,
            lastSummary = summary,
        )
        blockerSink.onSessionUpdated(nextState, 0L)
        scope.launch {
            persistenceSink.onSessionFinished(summary)
        }
    }

    private fun closeActivePauseInterval(resumedAtEpochMs: Long) {
        val startedAt = activePauseStartedAtEpochMs ?: return
        sessionPauseLogs += PauseIntervalRecord(
            pausedAtEpochMs = startedAt,
            resumedAtEpochMs = resumedAtEpochMs,
            durationSeconds = activePauseDurationSeconds,
            reason = PAUSE_REASON_DISTRACTED,
        )
        activePauseStartedAtEpochMs = null
        activePauseDurationSeconds = 0L
    }

    companion object {
        const val TICK_INTERVAL_MS: Long = 1_000L
        const val DEFAULT_GRACE_SECONDS: Long = 10L
        const val PAUSE_REASON_DISTRACTED: String = "DISTRACTION_DETECTED"

        const val STATUS_FOCUSED: String = "Focused — blocking active"
        const val STATUS_RESUMED: String = "Focus restored — timer resumed"
        const val STATUS_PAUSED: String = "Paused — return to focus to resume"
        const val STATUS_COMPLETED: String = "Session complete — blocking released"
        const val STATUS_EMERGENCY_EXIT: String = "Ended early — blocking released"
    }
}
