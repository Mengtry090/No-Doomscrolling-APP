package com.nodoomscrolling.app.camera

import androidx.camera.core.Preview
import com.nodoomscrolling.app.ai.FocusCheckResult
import com.nodoomscrolling.app.timer.SessionEvent
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference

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

    @Volatile
    private var previewAttachmentHandler: ((Preview.SurfaceProvider?) -> Unit)? = null

    @Volatile
    private var pendingPreviewSurfaceProvider: WeakReference<Preview.SurfaceProvider>? = null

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

    /**
     * Registers the active [FocusMonitorService] preview sink. When registered while a UI
     * preview surface is already waiting, forwards that surface immediately.
     */
    fun bindPreviewHandler(handler: ((Preview.SurfaceProvider?) -> Unit)?) {
        previewAttachmentHandler = handler
        if (handler != null) {
            val provider = pendingPreviewSurfaceProvider?.get()
            if (provider != null) {
                handler(provider)
            }
        }
    }

    /**
     * Attaches a UI [Preview.SurfaceProvider] to the shared CameraX session without opening
     * a second camera instance. Safe to call before the service finishes starting.
     */
    fun attachPreviewSurfaceProvider(surfaceProvider: Preview.SurfaceProvider?) {
        if (surfaceProvider == null) {
            detachPreviewSurfaceProvider()
            return
        }
        pendingPreviewSurfaceProvider = WeakReference(surfaceProvider)
        previewAttachmentHandler?.invoke(surfaceProvider)
    }

    /**
     * Detaches the active UI [Preview.SurfaceProvider] without stopping background analysis.
     */
    fun detachPreviewSurfaceProvider() {
        pendingPreviewSurfaceProvider = null
        previewAttachmentHandler?.invoke(null)
    }

    fun reset() {
        detachPreviewSurfaceProvider()
        _isMonitoring.value = false
        _lastCheckResult.value = null
        _statusMessage.value = "Camera monitoring idle"
    }
}
