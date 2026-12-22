package com.nodoomscrolling.app.ai

import org.junit.Assert.assertEquals
import org.junit.Test

class FocusHeuristicEvaluatorTest {

    @Test
    fun `no face detected returns DISTRACTED with high confidence`() {
        val result = FocusHeuristicEvaluator.evaluate(
            metrics = FaceFocusMetrics(faceCount = 0),
            timestampMs = 1_000L,
        )

        assertEquals(FocusStatus.DISTRACTED, result.status)
        assertEquals(FocusHeuristicEvaluator.CONFIDENCE_NO_FACE, result.confidence, 0.001f)
        assertEquals(FocusHeuristicEvaluator.REASON_NO_FACE, result.reason)
        assertEquals(1_000L, result.timestampMs)
    }

    @Test
    fun `head turned strongly left or right returns DISTRACTED`() {
        val turnedRight = FocusHeuristicEvaluator.evaluate(
            metrics = FaceFocusMetrics(
                faceCount = 1,
                headEulerAngleX = 0f,
                headEulerAngleY = 36f,
                leftEyeOpenProbability = 0.9f,
                rightEyeOpenProbability = 0.9f,
            ),
            timestampMs = 2_000L,
        )
        assertEquals(FocusStatus.DISTRACTED, turnedRight.status)
        assertEquals(FocusHeuristicEvaluator.CONFIDENCE_LOOKING_AWAY, turnedRight.confidence, 0.001f)
        assertEquals(FocusHeuristicEvaluator.REASON_LOOKING_AWAY, turnedRight.reason)

        val turnedLeft = FocusHeuristicEvaluator.evaluate(
            metrics = FaceFocusMetrics(
                faceCount = 1,
                headEulerAngleX = 0f,
                headEulerAngleY = -36f,
                leftEyeOpenProbability = 0.9f,
                rightEyeOpenProbability = 0.9f,
            ),
            timestampMs = 3_000L,
        )
        assertEquals(FocusStatus.DISTRACTED, turnedLeft.status)
        assertEquals(FocusHeuristicEvaluator.REASON_LOOKING_AWAY, turnedLeft.reason)
    }

    @Test
    fun `head tilted strongly up or down returns DISTRACTED`() {
        val lookingUp = FocusHeuristicEvaluator.evaluate(
            metrics = FaceFocusMetrics(
                faceCount = 1,
                headEulerAngleX = 31f,
                headEulerAngleY = 0f,
                leftEyeOpenProbability = 0.9f,
                rightEyeOpenProbability = 0.9f,
            ),
            timestampMs = 4_000L,
        )
        assertEquals(FocusStatus.DISTRACTED, lookingUp.status)
        assertEquals(FocusHeuristicEvaluator.REASON_LOOKING_AWAY, lookingUp.reason)

        val lookingDown = FocusHeuristicEvaluator.evaluate(
            metrics = FaceFocusMetrics(
                faceCount = 1,
                headEulerAngleX = -31f,
                headEulerAngleY = 0f,
                leftEyeOpenProbability = 0.9f,
                rightEyeOpenProbability = 0.9f,
            ),
            timestampMs = 5_000L,
        )
        assertEquals(FocusStatus.DISTRACTED, lookingDown.status)
        assertEquals(FocusHeuristicEvaluator.REASON_LOOKING_AWAY, lookingDown.reason)
    }

    @Test
    fun `both eyes closed returns DISTRACTED`() {
        val result = FocusHeuristicEvaluator.evaluate(
            metrics = FaceFocusMetrics(
                faceCount = 1,
                headEulerAngleX = 5f,
                headEulerAngleY = -10f,
                leftEyeOpenProbability = 0.24f,
                rightEyeOpenProbability = 0.10f,
            ),
            timestampMs = 6_000L,
        )

        assertEquals(FocusStatus.DISTRACTED, result.status)
        assertEquals(FocusHeuristicEvaluator.CONFIDENCE_EYES_CLOSED, result.confidence, 0.001f)
        assertEquals(FocusHeuristicEvaluator.REASON_EYES_CLOSED, result.reason)
    }

    @Test
    fun `focused face looking toward desk returns FOCUSED`() {
        val result = FocusHeuristicEvaluator.evaluate(
            metrics = FaceFocusMetrics(
                faceCount = 1,
                headEulerAngleX = 5f,
                headEulerAngleY = -8f,
                leftEyeOpenProbability = 0.92f,
                rightEyeOpenProbability = 0.88f,
            ),
            timestampMs = 7_000L,
        )

        assertEquals(FocusStatus.FOCUSED, result.status)
        assertEquals(FocusHeuristicEvaluator.CONFIDENCE_FOCUSED, result.confidence, 0.001f)
        assertEquals(FocusHeuristicEvaluator.REASON_FOCUSED, result.reason)
    }

    @Test
    fun `boundary values and single closed eye remain FOCUSED`() {
        val boundary = FocusHeuristicEvaluator.evaluate(
            metrics = FaceFocusMetrics(
                faceCount = 1,
                headEulerAngleX = 30f,
                headEulerAngleY = -35f,
                leftEyeOpenProbability = 0.25f,
                rightEyeOpenProbability = 0.25f,
            ),
            timestampMs = 8_000L,
        )
        assertEquals(FocusStatus.FOCUSED, boundary.status)

        val wink = FocusHeuristicEvaluator.evaluate(
            metrics = FaceFocusMetrics(
                faceCount = 1,
                headEulerAngleX = 0f,
                headEulerAngleY = 0f,
                leftEyeOpenProbability = 0.10f,
                rightEyeOpenProbability = 0.85f,
            ),
            timestampMs = 9_000L,
        )
        assertEquals(FocusStatus.FOCUSED, wink.status)
    }

    @Test
    fun `missing or invalid eye probabilities return UNCERTAIN`() {
        val bothNull = FocusHeuristicEvaluator.evaluate(
            metrics = FaceFocusMetrics(
                faceCount = 1,
                headEulerAngleX = 0f,
                headEulerAngleY = 0f,
                leftEyeOpenProbability = null,
                rightEyeOpenProbability = null,
            ),
            timestampMs = 10_000L,
        )
        assertEquals(FocusStatus.UNCERTAIN, bothNull.status)
        assertEquals(FocusHeuristicEvaluator.REASON_MISSING_EYE_PROBABILITY, bothNull.reason)

        val leftNull = FocusHeuristicEvaluator.evaluate(
            metrics = FaceFocusMetrics(
                faceCount = 1,
                headEulerAngleX = 0f,
                headEulerAngleY = 0f,
                leftEyeOpenProbability = null,
                rightEyeOpenProbability = 0.9f,
            ),
            timestampMs = 11_000L,
        )
        assertEquals(FocusStatus.UNCERTAIN, leftNull.status)

        val invalidRange = FocusHeuristicEvaluator.evaluate(
            metrics = FaceFocusMetrics(
                faceCount = 1,
                headEulerAngleX = 0f,
                headEulerAngleY = 0f,
                leftEyeOpenProbability = -0.1f,
                rightEyeOpenProbability = 0.9f,
            ),
            timestampMs = 12_000L,
        )
        assertEquals(FocusStatus.UNCERTAIN, invalidRange.status)
    }

    @Test
    fun `missing or NaN head pose angles return UNCERTAIN`() {
        val missingAngles = FocusHeuristicEvaluator.evaluate(
            metrics = FaceFocusMetrics(
                faceCount = 1,
                headEulerAngleX = null,
                headEulerAngleY = 0f,
                leftEyeOpenProbability = 0.9f,
                rightEyeOpenProbability = 0.9f,
            ),
            timestampMs = 13_000L,
        )
        assertEquals(FocusStatus.UNCERTAIN, missingAngles.status)
        assertEquals(FocusHeuristicEvaluator.REASON_INCOMPLETE_POSE, missingAngles.reason)

        val nanAngle = FocusHeuristicEvaluator.evaluate(
            metrics = FaceFocusMetrics(
                faceCount = 1,
                headEulerAngleX = 0f,
                headEulerAngleY = Float.NaN,
                leftEyeOpenProbability = 0.9f,
                rightEyeOpenProbability = 0.9f,
            ),
            timestampMs = 14_000L,
        )
        assertEquals(FocusStatus.UNCERTAIN, nanAngle.status)
        assertEquals(FocusHeuristicEvaluator.REASON_INCOMPLETE_POSE, nanAngle.reason)
    }
}
