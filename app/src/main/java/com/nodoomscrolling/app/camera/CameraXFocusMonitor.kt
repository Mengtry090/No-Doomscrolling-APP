package com.nodoomscrolling.app.camera

import android.content.Context
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.nodoomscrolling.app.ai.FocusFrameSample
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * CameraX 1.6.2 implementation of [CameraMonitor] using the front camera and
 * [ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST] with periodic frame throttling.
 */
class CameraXFocusMonitor(
    private val context: Context,
    private val lifecycleOwner: LifecycleOwner,
    private val samplingIntervalMs: Long = FocusMonitorBridge.DEFAULT_SAMPLING_INTERVAL_MS,
    private val onFrameSampled: (FocusFrameSample) -> Unit,
    private val onError: (String) -> Unit = {},
) : CameraMonitor {

    private val _isMonitoring = MutableStateFlow(false)
    override val isMonitoring: StateFlow<Boolean> = _isMonitoring.asStateFlow()

    private var cameraProvider: ProcessCameraProvider? = null
    private var analysisExecutor: ExecutorService? = null

    @Volatile
    private var startGeneration: Long = 0L

    override fun startMonitoring() {
        if (_isMonitoring.value) return

        val generation = ++startGeneration
        releaseExecutor()
        val executor = Executors.newSingleThreadExecutor()
        analysisExecutor = executor

        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener(
            {
                if (generation != startGeneration) {
                    executor.shutdownNow()
                    return@addListener
                }
                try {
                    val provider = providerFuture.get()
                    if (generation != startGeneration) {
                        executor.shutdownNow()
                        return@addListener
                    }
                    cameraProvider = provider

                    val imageAnalysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                        .also { analysis ->
                            analysis.setAnalyzer(
                                executor,
                                CameraFrameAnalyzer(
                                    samplingIntervalMs = samplingIntervalMs,
                                    onFrameSampled = onFrameSampled,
                                ),
                            )
                        }

                    val selector = if (provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    } else {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    }

                    provider.unbindAll()
                    provider.bindToLifecycle(lifecycleOwner, selector, imageAnalysis)
                    _isMonitoring.value = true
                } catch (ex: Exception) {
                    if (generation == startGeneration) {
                        _isMonitoring.value = false
                        onError("Camera unavailable: ${ex.message ?: "failed to bind"}")
                        releaseExecutor()
                    } else {
                        executor.shutdownNow()
                    }
                }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    override fun stopMonitoring() {
        startGeneration += 1
        _isMonitoring.value = false
        try {
            cameraProvider?.unbindAll()
        } catch (_: Exception) {
            // Safe cleanup when lifecycle is tearing down.
        }
        cameraProvider = null
        releaseExecutor()
    }

    private fun releaseExecutor() {
        analysisExecutor?.shutdownNow()
        analysisExecutor = null
    }
}
