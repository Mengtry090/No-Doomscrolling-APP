package com.nodoomscrolling.app.timer

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FocusTimerEngineTest {

    @Test
    fun `start initializes RUNNING_FOCUSED snapshot and notifies blocker sink`() = runTest {
        val blockerUpdates = mutableListOf<Pair<SessionState, Long>>()
        val engine = FocusTimerEngine(
            scope = this,
            blockerSink = { state, remaining -> blockerUpdates += state to remaining },
            clockMs = { 1_000L },
        )

        engine.startSession(durationSeconds = 60L, gracePeriodSeconds = 5L)
        runCurrent()

        val snap = engine.snapshot.value
        assertEquals(SessionState.RUNNING_FOCUSED, snap.state)
        assertEquals(60L, snap.plannedDurationSeconds)
        assertEquals(60L, snap.remainingSeconds)
        assertEquals(0L, snap.elapsedSeconds)
        assertEquals(0, snap.pauseCount)
        assertEquals(SessionState.RUNNING_FOCUSED to 60L, blockerUpdates.first())

        engine.reset()
    }

    @Test
    fun `tick decrements remaining time and increments elapsed and focused time`() = runTest {
        val engine = FocusTimerEngine(
            scope = this,
            clockMs = { 1_000L },
        )

        engine.startSession(durationSeconds = 30L, gracePeriodSeconds = 5L)
        advanceTimeBy(3_000L)
        runCurrent()

        val snap = engine.snapshot.value
        assertEquals(SessionState.RUNNING_FOCUSED, snap.state)
        assertEquals(27L, snap.remainingSeconds)
        assertEquals(3L, snap.elapsedSeconds)
        assertEquals(3L, snap.focusedSeconds)
        assertEquals(0L, snap.pausedSeconds)

        engine.reset()
    }

    @Test
    fun `focus restored during grace period returns to RUNNING_FOCUSED without incrementing pause count`() = runTest {
        val engine = FocusTimerEngine(
            scope = this,
            clockMs = { 1_000L },
        )

        engine.startSession(durationSeconds = 30L, gracePeriodSeconds = 5L)
        advanceTimeBy(2_000L)
        runCurrent()

        engine.onDistractionDetected()
        assertEquals(SessionState.GRACE_PERIOD, engine.snapshot.value.state)
        assertEquals(5L, engine.snapshot.value.graceRemainingSeconds)

        advanceTimeBy(2_000L)
        runCurrent()
        assertEquals(SessionState.GRACE_PERIOD, engine.snapshot.value.state)
        assertEquals(3L, engine.snapshot.value.graceRemainingSeconds)

        engine.onFocusRestored()
        val snap = engine.snapshot.value
        assertEquals(SessionState.RUNNING_FOCUSED, snap.state)
        assertEquals(0L, snap.graceRemainingSeconds)
        assertEquals(0, snap.pauseCount)

        engine.reset()
    }

    @Test
    fun `distraction expiring grace period pauses timer, logs pause interval, and resumes on focus restored`() = runTest {
        var fakeClock = 10_000L
        val savedSummaries = mutableListOf<SessionSummary>()
        val engine = FocusTimerEngine(
            scope = this,
            persistenceSink = { savedSummaries += it },
            clockMs = { fakeClock },
        )

        engine.startSession(durationSeconds = 20L, gracePeriodSeconds = 3L)
        advanceTimeBy(2_000L)
        runCurrent()

        // Distraction triggers 3s grace period
        engine.onDistractionDetected()
        advanceTimeBy(3_000L)
        fakeClock = 15_000L
        runCurrent()

        val pausedSnap = engine.snapshot.value
        assertEquals(SessionState.PAUSED_DISTRACTED, pausedSnap.state)
        assertEquals(1, pausedSnap.pauseCount)
        assertEquals(15L, pausedSnap.remainingSeconds)

        // Stay paused for 4 seconds: remaining focus time must NOT decrease
        advanceTimeBy(4_000L)
        runCurrent()
        val stillPaused = engine.snapshot.value
        assertEquals(SessionState.PAUSED_DISTRACTED, stillPaused.state)
        assertEquals(15L, stillPaused.remainingSeconds)
        assertEquals(4L, stillPaused.pausedSeconds)
        assertEquals(9L, stillPaused.elapsedSeconds)

        // Restore focus and finish remaining 15 seconds
        fakeClock = 19_000L
        engine.onFocusRestored()
        assertEquals(SessionState.RUNNING_FOCUSED, engine.snapshot.value.state)

        fakeClock = 34_000L
        advanceTimeBy(15_000L)
        runCurrent()

        val done = engine.snapshot.value
        assertEquals(SessionState.COMPLETED, done.state)
        assertEquals(0L, done.remainingSeconds)
        assertEquals(1, savedSummaries.size)
        val summary = savedSummaries.single()
        assertEquals(SessionEndReason.COMPLETED, summary.endReason)
        assertEquals(1, summary.pauseCount)
        assertEquals(20L, summary.focusedDurationSeconds)
        assertEquals(4L, summary.pausedDurationSeconds)
        assertEquals(24L, summary.totalElapsedSeconds)
        assertEquals(1, summary.pauseLogs.size)
        assertEquals(4L, summary.pauseLogs.single().durationSeconds)
    }

    @Test
    fun `completing timer releases blocker and clears remaining seconds`() = runTest {
        val blockerUpdates = mutableListOf<Pair<SessionState, Long>>()
        val savedSummaries = mutableListOf<SessionSummary>()
        val engine = FocusTimerEngine(
            scope = this,
            blockerSink = { state, remaining -> blockerUpdates += state to remaining },
            persistenceSink = { savedSummaries += it },
            clockMs = { 5_000L },
        )

        engine.startSession(durationSeconds = 3L, gracePeriodSeconds = 5L)
        advanceTimeBy(3_000L)
        runCurrent()

        val snap = engine.snapshot.value
        assertEquals(SessionState.COMPLETED, snap.state)
        assertEquals(0L, snap.remainingSeconds)
        assertEquals(SessionState.COMPLETED to 0L, blockerUpdates.last())
        assertEquals(1, savedSummaries.size)
        assertEquals(SessionEndReason.COMPLETED, savedSummaries.single().endReason)
    }

    @Test
    fun `emergency exit releases blocker, persists early exit summary, and reset clears summary`() = runTest {
        val blockerUpdates = mutableListOf<Pair<SessionState, Long>>()
        val savedSummaries = mutableListOf<SessionSummary>()
        val engine = FocusTimerEngine(
            scope = this,
            blockerSink = { state, remaining -> blockerUpdates += state to remaining },
            persistenceSink = { savedSummaries += it },
            clockMs = { 2_000L },
        )

        engine.startSession(durationSeconds = 60L, gracePeriodSeconds = 5L)
        advanceTimeBy(5_000L)
        runCurrent()

        engine.emergencyExit()
        runCurrent()

        val snap = engine.snapshot.value
        assertEquals(SessionState.IDLE, snap.state)
        assertEquals(0L, snap.remainingSeconds)
        assertEquals(SessionState.IDLE to 0L, blockerUpdates.last())
        assertNotNull(snap.lastSummary)
        assertEquals(SessionEndReason.EMERGENCY_EXIT, snap.lastSummary?.endReason)
        assertEquals(5L, snap.lastSummary?.focusedDurationSeconds)
        assertEquals(1, savedSummaries.size)

        engine.reset()
        assertNull(engine.snapshot.value.lastSummary)
    }
}
