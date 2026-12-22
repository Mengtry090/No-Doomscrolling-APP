package com.nodoomscrolling.app.blocker

import com.nodoomscrolling.app.timer.SessionState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockerSessionBridgeTest {

    @Test
    fun `blocking is active only during running, grace period, and paused distracted states`() {
        assertFalse(BlockerSessionBridge.isBlockingActive(SessionState.IDLE))
        assertTrue(BlockerSessionBridge.isBlockingActive(SessionState.RUNNING_FOCUSED))
        assertTrue(BlockerSessionBridge.isBlockingActive(SessionState.GRACE_PERIOD))
        assertTrue(BlockerSessionBridge.isBlockingActive(SessionState.PAUSED_DISTRACTED))
        assertFalse(BlockerSessionBridge.isBlockingActive(SessionState.COMPLETED))
    }

    @Test
    fun `formatRemainingTime formats minutes and seconds cleanly`() {
        assertEquals("00:00", formatRemainingTime(-5L))
        assertEquals("00:09", formatRemainingTime(9L))
        assertEquals("25:00", formatRemainingTime(1_500L))
        assertEquals("03:42", formatRemainingTime(222L))
    }
}
