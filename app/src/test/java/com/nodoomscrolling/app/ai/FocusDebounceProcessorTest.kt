package com.nodoomscrolling.app.ai

import com.nodoomscrolling.app.timer.SessionEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusDebounceProcessorTest {

    @Test
    fun `single distracted result does not emit pause trigger`() {
        val processor = FocusDebounceProcessor()

        val event = processor.onResult(
            FocusCheckResult(
                status = FocusStatus.DISTRACTED,
                confidence = 0.8f,
                reason = "Looking away",
                timestampMs = 1_000L,
            ),
        )

        assertNull(event)
        assertEquals(1, processor.consecutiveDistractedCount)
        assertFalse(processor.isDistractedActive)
    }

    @Test
    fun `two consecutive distracted results emit DistractionDetected without duplicates`() {
        val processor = FocusDebounceProcessor()

        assertNull(
            processor.onResult(
                FocusCheckResult(FocusStatus.DISTRACTED, 0.6f, "Phone glance", 1_000L),
            ),
        )

        val pauseEvent = processor.onResult(
            FocusCheckResult(FocusStatus.DISTRACTED, 0.75f, "Still distracted", 16_000L),
        )
        assertEquals(SessionEvent.DistractionDetected, pauseEvent)
        assertTrue(processor.isDistractedActive)

        // Third consecutive distracted result should not re-emit duplicate trigger
        assertNull(
            processor.onResult(
                FocusCheckResult(FocusStatus.DISTRACTED, 0.9f, "Still distracted", 31_000L),
            ),
        )
    }

    @Test
    fun `uncertain result does not pause, reset streak, or resume active pause`() {
        val processor = FocusDebounceProcessor()

        // 1st distracted -> UNCERTAIN -> 2nd distracted should still trigger pause
        assertNull(
            processor.onResult(
                FocusCheckResult(FocusStatus.DISTRACTED, 0.7f, "Away", 1_000L),
            ),
        )
        assertNull(
            processor.onResult(
                FocusCheckResult(FocusStatus.UNCERTAIN, 0.95f, "Poor lighting", 16_000L),
            ),
        )
        assertEquals(1, processor.consecutiveDistractedCount)

        assertEquals(
            SessionEvent.DistractionDetected,
            processor.onResult(
                FocusCheckResult(FocusStatus.DISTRACTED, 0.7f, "Away", 31_000L),
            ),
        )
        assertTrue(processor.isDistractedActive)

        // UNCERTAIN during active pause must not resume
        assertNull(
            processor.onResult(
                FocusCheckResult(FocusStatus.UNCERTAIN, 0.99f, "Blurry frame", 46_000L),
            ),
        )
        assertTrue(processor.isDistractedActive)
    }

    @Test
    fun `single high-confidence focused result resumes after pause`() {
        val processor = FocusDebounceProcessor()

        processor.onResult(FocusCheckResult(FocusStatus.DISTRACTED, 0.8f, "Away", 1_000L))
        assertEquals(
            SessionEvent.DistractionDetected,
            processor.onResult(FocusCheckResult(FocusStatus.DISTRACTED, 0.8f, "Away", 16_000L)),
        )

        val resumeEvent = processor.onResult(
            FocusCheckResult(FocusStatus.FOCUSED, 0.7f, "Back at desk", 31_000L),
        )
        assertEquals(SessionEvent.FocusRestored, resumeEvent)
        assertFalse(processor.isDistractedActive)
        assertEquals(0, processor.consecutiveDistractedCount)
    }

    @Test
    fun `low-confidence distracted and focused results are ignored`() {
        val processor = FocusDebounceProcessor()

        assertNull(
            processor.onResult(
                FocusCheckResult(FocusStatus.DISTRACTED, 0.59f, "Unclear glance", 1_000L),
            ),
        )
        assertNull(
            processor.onResult(
                FocusCheckResult(FocusStatus.DISTRACTED, 0.55f, "Unclear glance", 16_000L),
            ),
        )
        assertEquals(0, processor.consecutiveDistractedCount)
        assertFalse(processor.isDistractedActive)

        // Trigger real pause
        processor.onResult(FocusCheckResult(FocusStatus.DISTRACTED, 0.65f, "Away", 31_000L))
        assertEquals(
            SessionEvent.DistractionDetected,
            processor.onResult(FocusCheckResult(FocusStatus.DISTRACTED, 0.65f, "Away", 46_000L)),
        )

        // Low-confidence FOCUSED must not resume
        assertNull(
            processor.onResult(
                FocusCheckResult(FocusStatus.FOCUSED, 0.69f, "Maybe back", 61_000L),
            ),
        )
        assertTrue(processor.isDistractedActive)
    }

    @Test
    fun `reset clears distracted streak and active state`() {
        val processor = FocusDebounceProcessor()

        processor.onResult(FocusCheckResult(FocusStatus.DISTRACTED, 0.8f, "Away", 1_000L))
        processor.onResult(FocusCheckResult(FocusStatus.DISTRACTED, 0.8f, "Away", 16_000L))
        assertTrue(processor.isDistractedActive)

        processor.reset()
        assertFalse(processor.isDistractedActive)
        assertEquals(0, processor.consecutiveDistractedCount)
    }
}
