package com.nodoomscrolling.app.timer

import org.junit.Assert.assertEquals
import org.junit.Test

class FocusSessionStateMachineTest {

    @Test
    fun `happy path transitions from IDLE to RUNNING_FOCUSED to COMPLETED`() {
        val machine = FocusSessionStateMachine()
        assertEquals(SessionState.IDLE, machine.state.value)

        machine.onEvent(SessionEvent.StartSession)
        assertEquals(SessionState.RUNNING_FOCUSED, machine.state.value)

        machine.onEvent(SessionEvent.TimerCompleted)
        assertEquals(SessionState.COMPLETED, machine.state.value)
    }

    @Test
    fun `distraction moves to GRACE_PERIOD then PAUSED_DISTRACTED on expiry`() {
        val machine = FocusSessionStateMachine(SessionState.RUNNING_FOCUSED)

        machine.onEvent(SessionEvent.DistractionDetected)
        assertEquals(SessionState.GRACE_PERIOD, machine.state.value)

        machine.onEvent(SessionEvent.GracePeriodExpired)
        assertEquals(SessionState.PAUSED_DISTRACTED, machine.state.value)

        machine.onEvent(SessionEvent.FocusRestored)
        assertEquals(SessionState.RUNNING_FOCUSED, machine.state.value)
    }

    @Test
    fun `focus restored during GRACE_PERIOD resumes RUNNING_FOCUSED`() {
        val machine = FocusSessionStateMachine(SessionState.GRACE_PERIOD)

        machine.onEvent(SessionEvent.FocusRestored)
        assertEquals(SessionState.RUNNING_FOCUSED, machine.state.value)
    }

    @Test
    fun `emergency exit transitions active states back to IDLE`() {
        val running = FocusSessionStateMachine(SessionState.RUNNING_FOCUSED)
        assertEquals(SessionState.IDLE, running.onEvent(SessionEvent.EmergencyExit))

        val grace = FocusSessionStateMachine(SessionState.GRACE_PERIOD)
        assertEquals(SessionState.IDLE, grace.onEvent(SessionEvent.EmergencyExit))

        val paused = FocusSessionStateMachine(SessionState.PAUSED_DISTRACTED)
        assertEquals(SessionState.IDLE, paused.onEvent(SessionEvent.EmergencyExit))
    }

    @Test
    fun `invalid transitions are ignored`() {
        val machine = FocusSessionStateMachine(SessionState.IDLE)

        machine.onEvent(SessionEvent.TimerCompleted)
        assertEquals(SessionState.IDLE, machine.state.value)

        machine.onEvent(SessionEvent.GracePeriodExpired)
        assertEquals(SessionState.IDLE, machine.state.value)

        machine.onEvent(SessionEvent.EmergencyExit)
        assertEquals(SessionState.IDLE, machine.state.value)
    }
}
