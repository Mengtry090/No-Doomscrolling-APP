package com.nodoomscrolling.app.ai

import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.face.FaceDetectorOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * On-device [FocusClassifier] backed by bundled Google ML Kit Face Detection.
 *
 * Privacy guarantee:
 * - Operates strictly in-memory on ephemeral NV21 bytes from [FocusFrameSample].
 * - Never writes frames, crops, or images to disk or transmits them over the network.
 */
class MlKitFocusClassifier(
    private val evaluator: FocusHeuristicEvaluator = FocusHeuristicEvaluator,
    detectorOptions: FaceDetectorOptions = defaultDetectorOptions(),
) : FocusClassifier {

    private val detector: FaceDetector = FaceDetection.getClient(detectorOptions)
    private val isClosed = AtomicBoolean(false)

    override suspend fun classify(frame: FocusFrameSample): FocusCheckResult {
        if (isClosed.get()) {
            return uncertainResult(frame.timestampMs, "Classifier closed")
        }

        val nv21 = frame.nv21Bytes
        if (nv21 == null || nv21.isEmpty() || frame.width <= 0 || frame.height <= 0) {
            return uncertainResult(frame.timestampMs, "No in-memory frame data")
        }

        return try {
            val image = InputImage.fromByteArray(
                nv21,
                frame.width,
                frame.height,
                frame.rotationDegrees,
                InputImage.IMAGE_FORMAT_NV21,
            )

            val faces = detector.process(image).awaitResult()
            val primaryFace = selectPrimaryFace(faces)

            val metrics = if (primaryFace == null) {
                FaceFocusMetrics(faceCount = 0)
            } else {
                FaceFocusMetrics(
                    faceCount = faces.size,
                    headEulerAngleX = primaryFace.headEulerAngleX,
                    headEulerAngleY = primaryFace.headEulerAngleY,
                    leftEyeOpenProbability = primaryFace.leftEyeOpenProbability,
                    rightEyeOpenProbability = primaryFace.rightEyeOpenProbability,
                )
            }

            evaluator.evaluate(metrics, frame.timestampMs)
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (ex: Exception) {
            uncertainResult(
                timestampMs = frame.timestampMs,
                reason = "ML Kit error: ${ex.message ?: "unknown"}",
            )
        }
    }

    override fun close() {
        if (isClosed.compareAndSet(false, true)) {
            try {
                detector.close()
            } catch (_: Exception) {
                // Safe best-effort cleanup during service teardown.
            }
        }
    }

    private fun selectPrimaryFace(faces: List<Face>): Face? =
        faces.maxByOrNull { face ->
            val box = face.boundingBox
            box.width().coerceAtLeast(0) * box.height().coerceAtLeast(0)
        }

    private fun uncertainResult(timestampMs: Long, reason: String): FocusCheckResult =
        FocusCheckResult(
            status = FocusStatus.UNCERTAIN,
            confidence = 0f,
            reason = reason,
            timestampMs = timestampMs,
        )

    private suspend fun <T> Task<T>.awaitResult(): T =
        suspendCancellableCoroutine { continuation ->
            addOnSuccessListener { result ->
                if (continuation.isActive) {
                    continuation.resume(result)
                }
            }
            addOnFailureListener { exception ->
                if (continuation.isActive) {
                    continuation.resumeWithException(exception)
                }
            }
            addOnCanceledListener {
                if (continuation.isActive) {
                    continuation.cancel()
                }
            }
        }

    companion object {
        fun defaultDetectorOptions(): FaceDetectorOptions =
            FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
                .build()
    }
}
