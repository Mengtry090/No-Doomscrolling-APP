package com.nodoomscrolling.app.ai

import kotlin.math.abs

/**
 * Extracted, privacy-safe face metrics from a single in-memory frame.
 * Contains no raw pixel data or biometric embeddings.
 */
data class FaceFocusMetrics(
    val faceCount: Int,
    val headEulerAngleX: Float? = null,
    val headEulerAngleY: Float? = null,
    val leftEyeOpenProbability: Float? = null,
    val rightEyeOpenProbability: Float? = null,
)

/**
 * Pure, unit-testable heuristic evaluator mapping ML Kit face metrics to a [FocusCheckResult].
 */
object FocusHeuristicEvaluator {
    const val MAX_YAW_DEGREES = 35f
    const val MAX_PITCH_DEGREES = 30f
    const val EYE_CLOSED_THRESHOLD = 0.25f

    const val CONFIDENCE_NO_FACE = 0.85f
    const val CONFIDENCE_LOOKING_AWAY = 0.75f
    const val CONFIDENCE_EYES_CLOSED = 0.75f
    const val CONFIDENCE_FOCUSED = 0.85f
    const val CONFIDENCE_UNCERTAIN = 0.40f

    const val REASON_NO_FACE = "No face detected at desk"
    const val REASON_LOOKING_AWAY = "Looking away from desk"
    const val REASON_EYES_CLOSED = "Eyes closed"
    const val REASON_FOCUSED = "Focused at desk"
    const val REASON_INCOMPLETE_POSE = "Incomplete head pose data"
    const val REASON_MISSING_EYE_PROBABILITY = "Eye-open probability unavailable"

    fun evaluate(metrics: FaceFocusMetrics, timestampMs: Long): FocusCheckResult {
        if (metrics.faceCount <= 0) {
            return FocusCheckResult(
                status = FocusStatus.DISTRACTED,
                confidence = CONFIDENCE_NO_FACE,
                reason = REASON_NO_FACE,
                timestampMs = timestampMs,
            )
        }

        val pitch = metrics.headEulerAngleX
        val yaw = metrics.headEulerAngleY
        if (pitch == null || yaw == null || pitch.isNaN() || yaw.isNaN()) {
            return FocusCheckResult(
                status = FocusStatus.UNCERTAIN,
                confidence = CONFIDENCE_UNCERTAIN,
                reason = REASON_INCOMPLETE_POSE,
                timestampMs = timestampMs,
            )
        }

        if (abs(yaw) > MAX_YAW_DEGREES || pitch > MAX_PITCH_DEGREES || pitch < -MAX_PITCH_DEGREES) {
            return FocusCheckResult(
                status = FocusStatus.DISTRACTED,
                confidence = CONFIDENCE_LOOKING_AWAY,
                reason = REASON_LOOKING_AWAY,
                timestampMs = timestampMs,
            )
        }

        val leftEye = metrics.leftEyeOpenProbability
        val rightEye = metrics.rightEyeOpenProbability
        if (!isValidProbability(leftEye) || !isValidProbability(rightEye)) {
            return FocusCheckResult(
                status = FocusStatus.UNCERTAIN,
                confidence = CONFIDENCE_UNCERTAIN,
                reason = REASON_MISSING_EYE_PROBABILITY,
                timestampMs = timestampMs,
            )
        }

        if (leftEye!! < EYE_CLOSED_THRESHOLD && rightEye!! < EYE_CLOSED_THRESHOLD) {
            return FocusCheckResult(
                status = FocusStatus.DISTRACTED,
                confidence = CONFIDENCE_EYES_CLOSED,
                reason = REASON_EYES_CLOSED,
                timestampMs = timestampMs,
            )
        }

        return FocusCheckResult(
            status = FocusStatus.FOCUSED,
            confidence = CONFIDENCE_FOCUSED,
            reason = REASON_FOCUSED,
            timestampMs = timestampMs,
        )
    }

    private fun isValidProbability(value: Float?): Boolean =
        value != null && !value.isNaN() && value in 0f..1f
}
