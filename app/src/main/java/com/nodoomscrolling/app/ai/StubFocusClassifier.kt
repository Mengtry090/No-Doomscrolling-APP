package com.nodoomscrolling.app.ai

/**
 * Offline stub [FocusClassifier] used when no on-device or cloud vision LLM
 * is configured. Keeps the app runnable without an API key.
 */
class StubFocusClassifier(
    private val defaultStatus: FocusStatus = FocusStatus.FOCUSED,
    private val defaultConfidence: Float = 0.85f,
    private val defaultReason: String = "Stub classifier — offline mode",
) : FocusClassifier {
    override suspend fun classify(frame: FocusFrameSample): FocusCheckResult =
        FocusCheckResult(
            status = defaultStatus,
            confidence = defaultConfidence,
            reason = defaultReason,
            timestampMs = frame.timestampMs,
        )
}

/**
 * Clean provider factory so Step 5 can plug in an on-device or cloud vision LLM
 * without changing camera/ or ui/ callers.
 */
object FocusClassifierProvider {
    @Volatile
    private var factory: () -> FocusClassifier = { StubFocusClassifier() }

    fun setFactory(classifierFactory: () -> FocusClassifier) {
        factory = classifierFactory
    }

    fun resetToStub() {
        factory = { StubFocusClassifier() }
    }

    fun create(): FocusClassifier = factory()
}
