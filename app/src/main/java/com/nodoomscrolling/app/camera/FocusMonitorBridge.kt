package com.nodoomscrolling.app.camera

import com.nodoomscrolling.app.ai.FocusCheckResult
import com.nodoomscrolling.app.timer.SessionEvent
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * In-process bridge connecting [FocusMonitorService] to the timer/UI layer.
 * Keeps CameraX and Android Service details isolated inside `camera/`.
 */
object FocusMonitorBridge {
    const val DEFAULT_SAMPLING_INTERVAL_MS: Long = 15_000L

    private val _isMonitoring = MutableStateFlow(false)
    val isMonitoring: StateFlow<Boolean> = _isMonitoring.asStateFlow()

    private val _lastCheckResult = MutableStateFlow<FocusCheckResult?>(null)
    val lastCheckResult: StateFlow<FocusCheckResult?> = _lastCheckResult.asStateFlow()

    private val _statusMessage = MutableStateFlow("Camera monitoring idle")
    val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

    private val _sessionEvents = MutableSharedFlow<SessionEvent>(extraBufferCapacity = 16)
    val sessionEvents: SharedFlow<SessionEvent> = _sessionEvents.asSharedFlow()

    fun setMonitoring(active: Boolean) {
        _isMonitoring.value = active
    }

    fun setStatusMessage(message: String) {
        _statusMessage.value = message
    }

    fun emitCheckResult(result: FocusCheckResult) {
        _lastCheckResult.value = result
    }

    fun emitSessionEvent(event: SessionEvent) {
        _sessionEvents.tryEmit(event)
    }

    fun reset() {
        _isMonitoring.value = false
        _lastCheckResult.value = null
        _statusMessage.value = "Camera monitoring idle"
    }
}
