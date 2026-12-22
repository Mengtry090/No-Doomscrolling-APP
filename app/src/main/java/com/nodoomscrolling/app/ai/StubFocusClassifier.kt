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
 * Provider factory for [FocusClassifier]. Defaults to offline on-device [MlKitFocusClassifier],
 * while keeping [StubFocusClassifier] available for tests and fallback via [resetToStub].
 */
object FocusClassifierProvider {
    @Volatile
    private var factory: () -> FocusClassifier = { MlKitFocusClassifier() }

    fun setFactory(classifierFactory: () -> FocusClassifier) {
        factory = classifierFactory
    }

    fun resetToDefault() {
        factory = { MlKitFocusClassifier() }
    }

    fun resetToStub() {
        factory = { StubFocusClassifier() }
    }

    fun create(): FocusClassifier = factory()
}
