package com.nodoomscrolling.app.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.nodoomscrolling.app.timer.SessionState

@Composable
fun FocusScreen(
    uiState: FocusUiState,
    onSelectDurationMinutes: (Int) -> Unit,
    onToggleShortFormFeedBlocking: (Boolean) -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onRequestCameraPermission: () -> Unit,
    onStartSession: () -> Unit,
    onSimulateDistracted: () -> Unit,
    onSimulateFocused: () -> Unit,
    onEmergencyExit: () -> Unit,
    onReturnHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDisclosure by remember { mutableStateOf(false) }

    if (showDisclosure) {
        AccessibilityDisclosureDialog(
            onConfirmOpenSettings = {
                showDisclosure = false
                onOpenAccessibilitySettings()
            },
            onDismiss = { showDisclosure = false },
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding)
        val snapshot = uiState.timer
        val summary = snapshot.lastSummary

        when {
            summary != null &&
                (snapshot.state == SessionState.COMPLETED || snapshot.state == SessionState.IDLE) -> {
                SessionSummaryScreen(
                    summary = summary,
                    onReturnHome = onReturnHome,
                    modifier = contentModifier,
                )
            }

            snapshot.state == SessionState.RUNNING_FOCUSED ||
                snapshot.state == SessionState.GRACE_PERIOD ||
                snapshot.state == SessionState.PAUSED_DISTRACTED -> {
                ActiveSessionScreen(
                    snapshot = snapshot,
                    isCameraMonitoring = uiState.isCameraMonitoring,
                    aiMonitorStatus = uiState.aiMonitorStatus,
                    onSimulateDistracted = onSimulateDistracted,
                    onSimulateFocused = onSimulateFocused,
                    onEmergencyExit = onEmergencyExit,
                    modifier = contentModifier,
                )
            }

            else -> {
                HomeSetupScreen(
                    selectedDurationMinutes = uiState.selectedDurationMinutes,
                    blockedAppCount = uiState.blockedAppCount,
                    isBlockerEnabled = uiState.isBlockerEnabled,
                    isCameraPermissionGranted = uiState.isCameraPermissionGranted,
                    shortFormFeedBlockingEnabled = uiState.shortFormFeedBlockingEnabled,
                    onSelectDurationMinutes = onSelectDurationMinutes,
                    onToggleShortFormFeedBlocking = onToggleShortFormFeedBlocking,
                    onRequestAccessibilitySettings = { showDisclosure = true },
                    onRequestCameraPermission = onRequestCameraPermission,
                    onStartSession = onStartSession,
                    modifier = contentModifier,
                )
            }
        }
    }
}
