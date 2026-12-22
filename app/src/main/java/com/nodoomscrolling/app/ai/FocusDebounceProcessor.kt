package com.nodoomscrolling.app.ai

import com.nodoomscrolling.app.timer.SessionEvent

/**
 * Debounces raw [FocusCheckResult] emissions into deterministic [SessionEvent] triggers.
 *
 * Rules:
 * - Emits [SessionEvent.DistractionDetected] after [consecutiveDistractedRequired] (default 2)
 *   consecutive `DISTRACTED` results meeting [distractedConfidenceThreshold] (default 0.6f).
 * - Emits [SessionEvent.FocusRestored] after 1 `FOCUSED` result meeting
 *   [focusedConfidenceThreshold] (default 0.7f) when currently marked distracted.
 * - Treats `UNCERTAIN` and low-confidence results as neutral (neither pauses nor resets).
 */
class FocusDebounceProcessor(
    private val distractedConfidenceThreshold: Float = DEFAULT_DISTRACTED_CONFIDENCE,
    private val focusedConfidenceThreshold: Float = DEFAULT_FOCUSED_CONFIDENCE,
    private val consecutiveDistractedRequired: Int = DEFAULT_CONSECUTIVE_DISTRACTED,
) {
    var consecutiveDistractedCount: Int = 0
        private set

    var isDistractedActive: Boolean = false
        private set

    fun onResult(result: FocusCheckResult): SessionEvent? {
        return when (result.status) {
            FocusStatus.DISTRACTED -> {
                if (result.confidence < distractedConfidenceThreshold) {
                    null
                } else {
                    consecutiveDistractedCount += 1
                    if (!isDistractedActive && consecutiveDistractedCount >= consecutiveDistractedRequired) {
                        isDistractedActive = true
                        SessionEvent.DistractionDetected
                    } else {
                        null
                    }
                }
            }

            FocusStatus.FOCUSED -> {
                if (result.confidence < focusedConfidenceThreshold) {
                    null
                } else {
                    consecutiveDistractedCount = 0
                    if (isDistractedActive) {
                        isDistractedActive = false
                        SessionEvent.FocusRestored
                    } else {
                        null
                    }
                }
            }

            FocusStatus.UNCERTAIN -> null
        }
    }

    fun reset() {
        consecutiveDistractedCount = 0
        isDistractedActive = false
    }

    companion object {
        const val DEFAULT_DISTRACTED_CONFIDENCE = 0.6f
        const val DEFAULT_FOCUSED_CONFIDENCE = 0.7f
        const val DEFAULT_CONSECUTIVE_DISTRACTED = 2
    }
}
