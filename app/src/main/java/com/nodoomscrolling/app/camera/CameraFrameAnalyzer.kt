package com.nodoomscrolling.app.camera

import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.nodoomscrolling.app.ai.FocusFrameSample

/**
 * Throttling [ImageAnalysis.Analyzer] that samples 1 frame every [samplingIntervalMs]
 * strictly in memory and guarantees every [ImageProxy] is closed immediately.
 *
 * Privacy guarantee: never writes, caches, or logs raw frames or pixel arrays.
 */
class CameraFrameAnalyzer(
    private val samplingIntervalMs: Long = FocusMonitorBridge.DEFAULT_SAMPLING_INTERVAL_MS,
    private val clockMs: () -> Long = { System.currentTimeMillis() },
    private val onFrameSampled: (FocusFrameSample) -> Unit,
) : ImageAnalysis.Analyzer {

    @Volatile
    private var lastSampledAtMs: Long = 0L

    override fun analyze(imageProxy: ImageProxy) {
        val sample: FocusFrameSample? = try {
            val nowMs = clockMs()
            if (lastSampledAtMs != 0L && nowMs - lastSampledAtMs < samplingIntervalMs) {
                null
            } else {
                lastSampledAtMs = nowMs
                val meanLuma = computeLuminanceMeanOrNull(imageProxy)
                FocusFrameSample(
                    width = imageProxy.width,
                    height = imageProxy.height,
                    rotationDegrees = imageProxy.imageInfo.rotationDegrees,
                    timestampMs = nowMs,
                    luminanceMean = meanLuma,
                )
            }
        } finally {
            imageProxy.close()
        }

        if (sample != null) {
            onFrameSampled(sample)
        }
    }

    /**
     * Reads a sparse strided luminance average directly from the in-memory Y plane
     * without allocating or copying frame buffers.
     */
    private fun computeLuminanceMeanOrNull(imageProxy: ImageProxy): Float? {
        val yPlane = imageProxy.planes.firstOrNull() ?: return null
        val buffer = yPlane.buffer
        val capacity = buffer.remaining()
        if (capacity <= 0) return null

        val step = (capacity / 256).coerceAtLeast(1)
        var sum = 0L
        var count = 0
        val start = buffer.position()
        var index = start
        val end = buffer.limit()
        while (index < end) {
            sum += (buffer.get(index).toInt() and 0xFF)
            count += 1
            index += step
        }
        return if (count > 0) sum.toFloat() / count.toFloat() else null
    }
}
