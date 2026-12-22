package com.nodoomscrolling.app.ui

import android.view.ViewGroup
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.nodoomscrolling.app.ai.FocusCheckResult
import com.nodoomscrolling.app.ai.FocusStatus
import com.nodoomscrolling.app.camera.FocusMonitorBridge
import com.nodoomscrolling.app.timer.FocusTimerSnapshot
import com.nodoomscrolling.app.timer.SessionState
import com.nodoomscrolling.app.timer.formatTimerSeconds
import com.nodoomscrolling.app.ui.theme.FocusColors

internal enum class PreviewGuideLevel {
    FOCUSED,
    WARNING,
    DISTRACTED,
}

internal data class CameraPreviewGuideState(
    val level: PreviewGuideLevel,
    val hintText: String?,
)

internal fun resolveCameraPreviewGuide(
    sessionState: SessionState,
    lastCheckResult: FocusCheckResult?,
): CameraPreviewGuideState = when {
    lastCheckResult?.status == FocusStatus.DISTRACTED ||
        sessionState == SessionState.PAUSED_DISTRACTED -> {
        val reason = lastCheckResult?.reason?.lowercase().orEmpty()
        val hint = when {
            "no face" in reason -> "No face detected — center your face"
            "looking" in reason || "yaw" in reason || "pitch" in reason ->
                "Looking away — face the screen"
            "eye" in reason -> "Eyes closed — look at the screen"
            else -> "Adjust angle — center your face"
        }
        CameraPreviewGuideState(PreviewGuideLevel.DISTRACTED, hint)
    }

    sessionState == SessionState.GRACE_PERIOD -> {
        CameraPreviewGuideState(
            PreviewGuideLevel.WARNING,
            "Adjust angle — center your face",
        )
    }

    lastCheckResult == null -> {
        CameraPreviewGuideState(
            PreviewGuideLevel.WARNING,
            "Center your face for first check",
        )
    }

    lastCheckResult.status == FocusStatus.UNCERTAIN -> {
        CameraPreviewGuideState(
            PreviewGuideLevel.WARNING,
            "Adjust angle or lighting",
        )
    }

    else -> {
        CameraPreviewGuideState(PreviewGuideLevel.FOCUSED, hintText = null)
    }
}

@Composable
fun ActiveSessionScreen(
    snapshot: FocusTimerSnapshot,
    isCameraMonitoring: Boolean,
    aiMonitorStatus: String,
    lastCheckResult: FocusCheckResult? = null,
    onSimulateDistracted: () -> Unit,
    onSimulateFocused: () -> Unit,
    onEmergencyExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showEmergencyDialog by remember { mutableStateOf(false) }
    var showDebugControls by remember { mutableStateOf(false) }
    var showCameraPreview by remember { mutableStateOf(true) }

    val (badgeLabel, accentColor) = when (snapshot.state) {
        SessionState.RUNNING_FOCUSED -> "Focused" to FocusColors.FocusedAccent
        SessionState.GRACE_PERIOD -> "Grace Period · ${snapshot.graceRemainingSeconds}s" to FocusColors.GraceAmber
        SessionState.PAUSED_DISTRACTED -> "Paused" to FocusColors.PausedCoral
        else -> "Checking" to FocusColors.TextSecondary
    }

    val progress = if (snapshot.plannedDurationSeconds > 0L) {
        (snapshot.remainingSeconds.toFloat() / snapshot.plannedDurationSeconds.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    if (showEmergencyDialog) {
        AlertDialog(
            onDismissRequest = { showEmergencyDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            title = {
                Text(
                    text = "End Focus Session Early?",
                    color = MaterialTheme.colorScheme.onBackground,
                )
            },
            text = {
                Text(
                    text = "Emergency exit immediately stops blocking and ends this lock-in session early. This session will be logged as an early exit.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showEmergencyDialog = false
                        onEmergencyExit()
                    },
                ) {
                    Text(
                        text = "Confirm Emergency Exit",
                        color = FocusColors.PausedCoral,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showEmergencyDialog = false }) {
                    Text(
                        text = "Keep Focusing",
                        color = FocusColors.FocusedAccent,
                    )
                }
            },
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Status header
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            StatusBadge(label = badgeLabel, accentColor = accentColor)
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = snapshot.aiStatusMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (isCameraMonitoring) aiMonitorStatus else "Camera off • Timer-only mode",
                style = MaterialTheme.typography.labelMedium,
                color = if (isCameraMonitoring) FocusColors.FocusedAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            if (isCameraMonitoring) {
                Spacer(modifier = Modifier.height(10.dp))
                CameraPreviewSection(
                    sessionState = snapshot.state,
                    lastCheckResult = lastCheckResult,
                    showPreview = showCameraPreview,
                    onTogglePreview = { showCameraPreview = !showCameraPreview },
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Countdown ring
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(252.dp),
        ) {
            val trackColor = MaterialTheme.colorScheme.outline
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 14.dp.toPx()
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
                drawArc(
                    color = accentColor,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = formatTimerSeconds(snapshot.remainingSeconds),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 56.sp,
                        letterSpacing = 1.sp,
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = if (snapshot.state == SessionState.PAUSED_DISTRACTED) {
                        "timer paused"
                    } else {
                        "remaining"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Compact metrics row
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp, horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                MetricItem(
                    label = "Elapsed",
                    value = formatTimerSeconds(snapshot.elapsedSeconds),
                )
                MetricItem(
                    label = "Pauses",
                    value = snapshot.pauseCount.toString(),
                )
                MetricItem(
                    label = "Paused",
                    value = formatTimerSeconds(snapshot.pausedSeconds),
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Collapsible manual AI test controls (kept for offline/dev testing)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "MANUAL TEST CONTROLS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 1.sp,
                    )
                    TextButton(onClick = { showDebugControls = !showDebugControls }) {
                        Text(
                            text = if (showDebugControls) "Hide" else "Show",
                            style = MaterialTheme.typography.labelMedium,
                            color = FocusColors.FocusedAccent,
                        )
                    }
                }
                if (showDebugControls) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = onSimulateDistracted,
                            enabled = snapshot.state == SessionState.RUNNING_FOCUSED,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = FocusColors.GraceAmber,
                            ),
                        ) {
                            Text(
                                text = "AI Distracted",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Button(
                            onClick = onSimulateFocused,
                            enabled = snapshot.state == SessionState.GRACE_PERIOD ||
                                snapshot.state == SessionState.PAUSED_DISTRACTED,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = FocusColors.FocusedAccent,
                            ),
                        ) {
                            Text(
                                text = "AI Focused",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        OutlinedButton(
            onClick = { showEmergencyDialog = true },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, FocusColors.PausedCoral.copy(alpha = 0.65f)),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = FocusColors.PausedCoral,
            ),
        ) {
            Text(
                text = "Emergency Exit",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun StatusBadge(
    label: String,
    accentColor: Color,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = accentColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = accentColor,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun MetricItem(
    label: String,
    value: String,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CameraPreviewSection(
    sessionState: SessionState,
    lastCheckResult: FocusCheckResult?,
    showPreview: Boolean,
    onTogglePreview: () -> Unit,
) {
    val guideState = remember(sessionState, lastCheckResult) {
        resolveCameraPreviewGuide(sessionState, lastCheckResult)
    }
    val borderColor = when (guideState.level) {
        PreviewGuideLevel.FOCUSED -> FocusColors.FocusedAccent
        PreviewGuideLevel.WARNING -> FocusColors.GraceAmber
        PreviewGuideLevel.DISTRACTED -> FocusColors.PausedCoral
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        TextButton(onClick = onTogglePreview) {
            Text(
                text = if (showPreview) "Hide Camera" else "Show Camera",
                style = MaterialTheme.typography.labelMedium,
                color = FocusColors.FocusedAccent,
                fontWeight = FontWeight.Medium,
            )
        }

        if (showPreview) {
            val context = LocalContext.current
            val lifecycleOwner = LocalLifecycleOwner.current
            val previewShape = RoundedCornerShape(18.dp)

            val previewView = remember(context) {
                PreviewView(context).apply {
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                }
            }

            DisposableEffect(lifecycleOwner, previewView) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> {
                            FocusMonitorBridge.attachPreviewSurfaceProvider(previewView.surfaceProvider)
                        }
                        Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                            FocusMonitorBridge.detachPreviewSurfaceProvider()
                        }
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                    FocusMonitorBridge.attachPreviewSurfaceProvider(previewView.surfaceProvider)
                }
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                    FocusMonitorBridge.detachPreviewSurfaceProvider()
                }
            }

            Box(
                modifier = Modifier
                    .width(156.dp)
                    .aspectRatio(3f / 4f)
                    .clip(previewShape)
                    .border(width = 2.5.dp, color = borderColor, shape = previewShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                AndroidView(
                    factory = { previewView },
                    modifier = Modifier.fillMaxSize(),
                )

                val hint = guideState.hintText
                if (hint != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.68f))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = hint,
                            style = MaterialTheme.typography.labelSmall,
                            color = borderColor,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}
