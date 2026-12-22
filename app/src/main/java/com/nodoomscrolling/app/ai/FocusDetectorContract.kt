package com.nodoomscrolling.app.ai

import kotlinx.coroutines.flow.Flow

/**
 * Output signal emitted by the on-device focus/distraction analyzer.
 */
data class FocusSignal(
    val isFocused: Boolean,
    val confidence: Float,
    val timestampMs: Long,
)

/**
 * Contract for on-device distraction/attention inference.
 * Implementations must not persist raw camera frames off-device.
 */
interface FocusDetector {
    val signals: Flow<FocusSignal>

    suspend fun start()
    suspend fun stop()
}
