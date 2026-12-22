package com.nodoomscrolling.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.nodoomscrolling.app.blocker.AccessibilityPermissionHelper
import com.nodoomscrolling.app.blocker.DefaultBlockerController
import com.nodoomscrolling.app.data.FocusDatabase
import com.nodoomscrolling.app.data.FocusSessionRepository
import com.nodoomscrolling.app.data.UserPreferencesDataStore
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
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        viewModel.refreshBlockerPermission(
            AccessibilityPermissionHelper.isAccessibilityServiceEnabled(this),
        )

        setContent {
            NoDoomscrollingTheme {
                val uiState by viewModel.uiState.collectAsState()
                FocusScreen(
                    uiState = uiState,
                    onSelectDurationMinutes = viewModel::selectDurationMinutes,
                    onToggleShortFormFeedBlocking = viewModel::setShortFormFeedBlockingEnabled,
                    onOpenAccessibilitySettings = {
                        AccessibilityPermissionHelper.openAccessibilitySettings(this)
                    },
                    onStartSession = viewModel::startSession,
                    onSimulateDistracted = viewModel::simulateDistracted,
                    onSimulateFocused = viewModel::simulateFocused,
                    onEmergencyExit = viewModel::emergencyExit,
                    onReturnHome = viewModel::returnHome,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshBlockerPermission(
            AccessibilityPermissionHelper.isAccessibilityServiceEnabled(this),
        )
    }
}
