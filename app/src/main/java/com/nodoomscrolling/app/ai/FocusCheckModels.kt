package com.nodoomscrolling.app.ai

/**
 * High-level focus classification emitted for a single sampled camera frame.
 */
enum class FocusStatus {
    FOCUSED,
    DISTRACTED,
    UNCERTAIN,
}

/**
 * Result produced by a [FocusClassifier] for a sampled frame.
 */
data class FocusCheckResult(
    val status: FocusStatus,
    val confidence: Float,
    val reason: String,
    val timestampMs: Long,
)

/**
 * Strictly in-memory representation of a sampled camera frame.
 * Never persisted, cached, or logged with raw pixel data.
 */
class FocusFrameSample(
    val width: Int,
    val height: Int,
    val rotationDegrees: Int,
    val timestampMs: Long,
    val luminanceMean: Float? = null,
) {
    override fun toString(): String =
        "FocusFrameSample(width=$width, height=$height, rotation=$rotationDegrees, ts=$timestampMs)"
}

/**
 * Pluggable classifier contract for evaluating whether the user is focused.
 * Implementations must never persist or log raw camera frames.
 */
interface FocusClassifier {
    suspend fun classify(frame: FocusFrameSample): FocusCheckResult
}
