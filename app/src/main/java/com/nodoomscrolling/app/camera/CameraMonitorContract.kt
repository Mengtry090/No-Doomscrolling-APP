package com.nodoomscrolling.app.camera

import kotlinx.coroutines.flow.StateFlow

/**
 * Contract for CameraX-backed frame capture lifecycle.
 * Implementations belong strictly inside the camera/ package and must pin CameraX 1.6.2.
 */
interface CameraMonitor {
    val isMonitoring: StateFlow<Boolean>

    fun startMonitoring()
    fun stopMonitoring()
}
