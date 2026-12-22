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
                val nv21Bytes = imageProxyToNv21OrNull(imageProxy)
                FocusFrameSample(
                    width = imageProxy.width,
                    height = imageProxy.height,
                    rotationDegrees = imageProxy.imageInfo.rotationDegrees,
                    timestampMs = nowMs,
                    luminanceMean = meanLuma,
                    nv21Bytes = nv21Bytes,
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
     * Converts a YUV_420_888 [ImageProxy] to an ephemeral in-memory NV21 byte array.
     * Respects plane rowStride and pixelStride. Never persisted or logged.
     */
    private fun imageProxyToNv21OrNull(imageProxy: ImageProxy): ByteArray? {
        val planes = imageProxy.planes
        if (planes.size < 3) return null

        val width = imageProxy.width
        val height = imageProxy.height
        if (width <= 0 || height <= 0) return null

        val ySize = width * height
        val uvSize = (width / 2) * (height / 2) * 2
        val nv21 = ByteArray(ySize + uvSize)

        // Copy Y plane
        val yPlane = planes[0]
        val yBuffer = yPlane.buffer.duplicate()
        val yRowStride = yPlane.rowStride
        val yPixelStride = yPlane.pixelStride
        var outPos = 0
        for (row in 0 until height) {
            val rowOffset = row * yRowStride
            if (yPixelStride == 1 && rowOffset + width <= yBuffer.limit()) {
                yBuffer.position(rowOffset)
                yBuffer.get(nv21, outPos, width)
                outPos += width
            } else {
                for (col in 0 until width) {
                    val idx = rowOffset + col * yPixelStride
                    nv21[outPos++] = if (idx < yBuffer.limit()) yBuffer.get(idx) else 0
                }
            }
        }

        // Interleave V and U planes into NV21 (VU order)
        val uPlane = planes[1]
        val vPlane = planes[2]
        val uBuffer = uPlane.buffer.duplicate()
        val vBuffer = vPlane.buffer.duplicate()
        val chromaHeight = height / 2
        val chromaWidth = width / 2
        val uRowStride = uPlane.rowStride
        val uPixelStride = uPlane.pixelStride
        val vRowStride = vPlane.rowStride
        val vPixelStride = vPlane.pixelStride

        for (row in 0 until chromaHeight) {
            val uRowOffset = row * uRowStride
            val vRowOffset = row * vRowStride
            for (col in 0 until chromaWidth) {
                val vIdx = vRowOffset + col * vPixelStride
                val uIdx = uRowOffset + col * uPixelStride
                nv21[outPos++] = if (vIdx < vBuffer.limit()) vBuffer.get(vIdx) else 128.toByte()
                nv21[outPos++] = if (uIdx < uBuffer.limit()) uBuffer.get(uIdx) else 128.toByte()
            }
        }

        return nv21
    }

    /**
     * Reads a sparse strided luminance average directly from the in-memory Y plane
     * without allocating or copying frame buffers.
     */
    private fun computeLuminanceMeanOrNull(imageProxy: ImageProxy): Float? {
        val yPlane = imageProxy.planes.firstOrNull() ?: return null
        val buffer = yPlane.buffer.duplicate()
        val capacity = buffer.remaining()
        if (capacity <= 0) return null

        val step = (capacity / 256).coerceAtLeast(1)
        var sum = 0L
        var count = 0
        var index = buffer.position()
        val end = buffer.limit()
        while (index < end) {
            sum += (buffer.get(index).toInt() and 0xFF)
            count += 1
            index += step
        }
        return if (count > 0) sum.toFloat() / count.toFloat() else null
    }
}
