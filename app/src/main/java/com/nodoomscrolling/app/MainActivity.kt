package com.nodoomscrolling.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.nodoomscrolling.app.blocker.AccessibilityPermissionHelper
import com.nodoomscrolling.app.blocker.DefaultBlockerController
import com.nodoomscrolling.app.camera.FocusMonitorBridge
import com.nodoomscrolling.app.camera.FocusMonitorService
import com.nodoomscrolling.app.data.FocusDatabase
import com.nodoomscrolling.app.data.FocusSessionRepository
import com.nodoomscrolling.app.data.InstalledAppsProvider
import com.nodoomscrolling.app.data.UserPreferencesDataStore
import com.nodoomscrolling.app.timer.SessionState
import com.nodoomscrolling.app.ui.FocusScreen
import com.nodoomscrolling.app.ui.FocusViewModel
import com.nodoomscrolling.app.ui.theme.NoDoomscrollingTheme

class MainActivity : ComponentActivity() {
    private val viewModel: FocusViewModel by viewModels {
        val appContext = applicationContext
        val database = FocusDatabase.getInstance(appContext)
        FocusViewModel.Factory(
            blockerController = DefaultBlockerController(appContext),
            preferences = UserPreferencesDataStore(appContext),
            sessionRepository = FocusSessionRepository(database.focusSessionDao()),
            installedAppsProvider = InstalledAppsProvider(appContext),
        )
    }

    private val permissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        refreshPermissions()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        refreshPermissions()

        setContent {
            NoDoomscrollingTheme {
                val uiState by viewModel.uiState.collectAsState()

                // Ensure the foreground camera service stops immediately when a session finishes.
                LaunchedEffect(uiState.timer.state) {
                    if (uiState.timer.state == SessionState.COMPLETED ||
                        uiState.timer.state == SessionState.IDLE
                    ) {
                        FocusMonitorService.stop(this@MainActivity)
                    }
                }

                FocusScreen(
                    uiState = uiState,
                    onSelectDurationMinutes = viewModel::selectDurationMinutes,
                    onToggleCameraMonitoring = viewModel::setCameraMonitoringEnabled,
                    onSelectAiCheckIntervalSeconds = viewModel::setAiCheckIntervalSeconds,
                    onToggleShortFormFeedBlocking = viewModel::setShortFormFeedBlockingEnabled,
                    onToggleBlockedPackage = viewModel::toggleBlockedPackage,
                    onRefreshInstalledApps = viewModel::loadInstalledApps,
                    onOpenAccessibilitySettings = {
                        AccessibilityPermissionHelper.openAccessibilitySettings(this)
                    },
                    onRequestCameraPermission = ::requestCameraPermissions,
                    onStartSession = {
                        viewModel.startSession()
                        if (uiState.cameraMonitoringEnabled) {
                            FocusMonitorService.startFromForeground(
                                context = this,
                                samplingIntervalMs = uiState.aiCheckIntervalSeconds * 1_000L,
                            )
                        } else {
                            FocusMonitorService.stop(this)
                            FocusMonitorBridge.setStatusMessage("Camera off • Timer-only mode")
                        }
                    },
                    onSimulateDistracted = viewModel::simulateDistracted,
                    onSimulateFocused = viewModel::simulateFocused,
                    onEmergencyExit = {
                        FocusMonitorService.stop(this)
                        viewModel.emergencyExit()
                    },
                    onReturnHome = viewModel::returnHome,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshPermissions()
    }

    private fun refreshPermissions() {
        viewModel.refreshBlockerPermission(
            AccessibilityPermissionHelper.isAccessibilityServiceEnabled(this),
        )
        viewModel.refreshCameraPermission(
            FocusMonitorService.hasCameraPermission(this),
        )
    }

    private fun requestCameraPermissions() {
        val permissions = buildList {
            add(Manifest.permission.CAMERA)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
        permissionsLauncher.launch(permissions)
    }
}
