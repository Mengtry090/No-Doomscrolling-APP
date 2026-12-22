package com.nodoomscrolling.app.camera

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.nodoomscrolling.app.MainActivity
import com.nodoomscrolling.app.R
import com.nodoomscrolling.app.ai.FocusCheckResult
import com.nodoomscrolling.app.ai.FocusClassifier
import com.nodoomscrolling.app.ai.FocusClassifierProvider
import com.nodoomscrolling.app.ai.FocusDebounceProcessor
import com.nodoomscrolling.app.ai.FocusFrameSample
import com.nodoomscrolling.app.ai.FocusStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Foreground [LifecycleService] running periodic front-camera focus checks during
 * an active lock-in session. Must ONLY be started from a visible foreground
 * Activity/user action after runtime CAMERA permission is granted.
 */
class FocusMonitorService : LifecycleService() {

    private var cameraMonitor: CameraXFocusMonitor? = null
    private var activeSamplingIntervalMs: Long? = null
    private val debounceProcessor = FocusDebounceProcessor()
    private var classifier: FocusClassifier? = null
    private var activeFrameJob: Job? = null
    private var isStartedInForeground = false

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)

        when (intent?.action) {
            ACTION_STOP -> {
                stopMonitoringAndSelf()
                return START_NOT_STICKY
            }

            ACTION_START, null -> {
                if (!hasCameraPermission(this)) {
                    FocusMonitorBridge.setMonitoring(false)
                    FocusMonitorBridge.setStatusMessage("Camera permission denied — timer running without AI checks")
                    stopSelf()
                    return START_NOT_STICKY
                }

                val intervalMs = intent
                    ?.getLongExtra(EXTRA_SAMPLING_INTERVAL_MS, FocusMonitorBridge.DEFAULT_SAMPLING_INTERVAL_MS)
                    ?.coerceAtLeast(MIN_SAMPLING_INTERVAL_MS)
                    ?: FocusMonitorBridge.DEFAULT_SAMPLING_INTERVAL_MS

                startForegroundMonitoring(intervalMs)
                return START_NOT_STICKY
            }

            else -> return START_NOT_STICKY
        }
    }

    private fun startForegroundMonitoring(intervalMs: Long) {
        if (!isStartedInForeground) {
            ensureNotificationChannel()
            val notification = buildNotification("Monitoring active • Checking focus")
            val foregroundType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA
            } else {
                0
            }
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, foregroundType)
            isStartedInForeground = true
        }

        if (cameraMonitor != null && activeSamplingIntervalMs == intervalMs) {
            return
        }

        // Cleanly tear down any previous monitor if restarting with a new interval.
        cameraMonitor?.stopMonitoring()
        cameraMonitor = null
        activeFrameJob?.cancel()
        activeFrameJob = null

        if (classifier == null) {
            classifier = FocusClassifierProvider.create()
        }

        debounceProcessor.reset()
        activeSamplingIntervalMs = intervalMs
        FocusMonitorBridge.setMonitoring(true)
        FocusMonitorBridge.setStatusMessage("Monitoring active • Waiting for first check")

        val monitor = CameraXFocusMonitor(
            context = this,
            lifecycleOwner = this,
            samplingIntervalMs = intervalMs,
            onFrameSampled = ::handleSampledFrame,
            onError = { message ->
                FocusMonitorBridge.setStatusMessage(message)
                updateNotification(message)
            },
        )
        cameraMonitor = monitor
        FocusMonitorBridge.bindPreviewHandler(monitor::setPreviewSurfaceProvider)
        monitor.startMonitoring()
    }

    private fun handleSampledFrame(sample: FocusFrameSample) {
        val currentClassifier = classifier ?: run {
            sample.release()
            return
        }

        activeFrameJob?.cancel()
        activeFrameJob = lifecycleScope.launch(Dispatchers.Default) {
            val result = try {
                currentClassifier.classify(sample)
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (ex: Exception) {
                FocusCheckResult(
                    status = FocusStatus.UNCERTAIN,
                    confidence = 0f,
                    reason = "Classifier error: ${ex.message ?: "unknown"}",
                    timestampMs = sample.timestampMs,
                )
            } finally {
                // Immediately zero and discard ephemeral in-memory pixel bytes.
                sample.release()
            }

            FocusMonitorBridge.emitCheckResult(result)
            val statusText = formatStatusText(result)
            FocusMonitorBridge.setStatusMessage(statusText)
            updateNotification(statusText)

            val event = debounceProcessor.onResult(result)
            if (event != null) {
                FocusMonitorBridge.emitSessionEvent(event)
            }
        }
    }

    private fun formatStatusText(result: FocusCheckResult): String {
        val label = when (result.status) {
            FocusStatus.FOCUSED -> "Focused"
            FocusStatus.DISTRACTED -> "Distracted"
            FocusStatus.UNCERTAIN -> "Uncertain"
        }
        val pct = (result.confidence.coerceIn(0f, 1f) * 100f).toInt()
        return "Monitoring active • $label ($pct%)"
    }

    private fun ensureNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing != null) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.monitor_notification_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = getString(R.string.monitor_notification_channel_description)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(statusText: String): Notification {
        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setContentTitle(getString(R.string.monitor_notification_title))
            .setContentText(statusText)
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun updateNotification(statusText: String) {
        if (!isStartedInForeground) return
        val manager = getSystemService(NotificationManager::class.java) ?: return
        manager.notify(NOTIFICATION_ID, buildNotification(statusText))
    }

    private fun stopMonitoringAndSelf() {
        releaseResources()
        FocusMonitorBridge.reset()
        if (isStartedInForeground) {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            isStartedInForeground = false
        }
        stopSelf()
    }

    override fun onDestroy() {
        releaseResources()
        FocusMonitorBridge.setMonitoring(false)
        super.onDestroy()
    }

    private fun releaseResources() {
        FocusMonitorBridge.bindPreviewHandler(null)
        activeFrameJob?.cancel()
        activeFrameJob = null
        cameraMonitor?.stopMonitoring()
        cameraMonitor = null
        activeSamplingIntervalMs = null
        classifier?.close()
        classifier = null
        debounceProcessor.reset()
    }

    companion object {
        const val ACTION_START = "com.nodoomscrolling.app.camera.action.START_MONITOR"
        const val ACTION_STOP = "com.nodoomscrolling.app.camera.action.STOP_MONITOR"
        const val EXTRA_SAMPLING_INTERVAL_MS = "extra_sampling_interval_ms"

        private const val CHANNEL_ID = "focus_monitor_channel"
        private const val NOTIFICATION_ID = 4102
        private const val MIN_SAMPLING_INTERVAL_MS = 1_000L

        fun hasCameraPermission(context: Context): Boolean =
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA,
            ) == PackageManager.PERMISSION_GRANTED

        /**
         * Starts [FocusMonitorService] ONLY when called from a visible foreground
         * Activity/user action and runtime CAMERA permission is already granted.
         */
        fun startFromForeground(
            context: Context,
            samplingIntervalMs: Long = FocusMonitorBridge.DEFAULT_SAMPLING_INTERVAL_MS,
        ): Boolean {
            if (!hasCameraPermission(context)) {
                FocusMonitorBridge.setMonitoring(false)
                FocusMonitorBridge.setStatusMessage("Camera off — running timer without AI checks")
                return false
            }

            val intent = Intent(context, FocusMonitorService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_SAMPLING_INTERVAL_MS, samplingIntervalMs)
            }
            ContextCompat.startForegroundService(context, intent)
            return true
        }

        fun stop(context: Context) {
            FocusMonitorBridge.reset()
            context.stopService(Intent(context, FocusMonitorService::class.java))
        }
    }
}
