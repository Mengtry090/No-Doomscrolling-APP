package com.nodoomscrolling.app.ui

import com.nodoomscrolling.app.ai.FocusCheckResult
import com.nodoomscrolling.app.ai.FocusStatus
import com.nodoomscrolling.app.timer.SessionState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraPreviewGuideTest {

    @Test
    fun `focused result while running shows green guide without hint`() {
        val result = FocusCheckResult(FocusStatus.FOCUSED, 0.85f, "Face centered", 1_000L)
        val guide = resolveCameraPreviewGuide(SessionState.RUNNING_FOCUSED, result)

        assertEquals(PreviewGuideLevel.FOCUSED, guide.level)
        assertNull(guide.hintText)
    }

    @Test
    fun `null result shows warning guide for first check`() {
        val guide = resolveCameraPreviewGuide(SessionState.RUNNING_FOCUSED, null)

        assertEquals(PreviewGuideLevel.WARNING, guide.level)
        assertEquals("Center your face for first check", guide.hintText)
    }

    @Test
    fun `grace period shows warning guide even if last check was focused`() {
        val result = FocusCheckResult(FocusStatus.FOCUSED, 0.85f, "Face centered", 1_000L)
        val guide = resolveCameraPreviewGuide(SessionState.GRACE_PERIOD, result)

        assertEquals(PreviewGuideLevel.WARNING, guide.level)
        assertEquals("Adjust angle — center your face", guide.hintText)
    }

    @Test
    fun `uncertain result shows warning guide`() {
        val result = FocusCheckResult(FocusStatus.UNCERTAIN, 0.3f, "Low confidence", 1_000L)
        val guide = resolveCameraPreviewGuide(SessionState.RUNNING_FOCUSED, result)

        assertEquals(PreviewGuideLevel.WARNING, guide.level)
        assertEquals("Adjust angle or lighting", guide.hintText)
    }

    @Test
    fun `distracted no face shows red guide with specific hint`() {
        val result = FocusCheckResult(FocusStatus.DISTRACTED, 0.85f, "No face detected", 1_000L)
        val guide = resolveCameraPreviewGuide(SessionState.RUNNING_FOCUSED, result)

        assertEquals(PreviewGuideLevel.DISTRACTED, guide.level)
        assertTrue(guide.hintText!!.contains("No face detected"))
    }

    @Test
    fun `distracted looking away shows red guide with specific hint`() {
        val result = FocusCheckResult(FocusStatus.DISTRACTED, 0.75f, "Looking away (yaw 42 deg)", 1_000L)
        val guide = resolveCameraPreviewGuide(SessionState.PAUSED_DISTRACTED, result)

        assertEquals(PreviewGuideLevel.DISTRACTED, guide.level)
        assertEquals("Looking away — face the screen", guide.hintText)
    }
}
