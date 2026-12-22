package com.nodoomscrolling.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.nodoomscrolling.app.blocker.BlockerController
import com.nodoomscrolling.app.blocker.BlockerSessionBridge
import com.nodoomscrolling.app.camera.FocusMonitorBridge
import com.nodoomscrolling.app.data.FocusSessionEntity
import com.nodoomscrolling.app.data.FocusSessionRepository
import com.nodoomscrolling.app.data.InstalledAppInfo
import com.nodoomscrolling.app.data.InstalledAppsProvider
import com.nodoomscrolling.app.data.PauseLogEntity
import com.nodoomscrolling.app.data.UserPreferencesDataStore
import com.nodoomscrolling.app.timer.FocusTimerEngine
import com.nodoomscrolling.app.timer.FocusTimerSnapshot
import com.nodoomscrolling.app.timer.SessionEvent
import com.nodoomscrolling.app.timer.SessionState
import com.nodoomscrolling.app.timer.SessionSummary
import com.nodoomscrolling.app.timer.TimerBlockerSink
import com.nodoomscrolling.app.timer.TimerPersistenceSink
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FocusUiState(
    val selectedDurationMinutes: Int = 25,
    val gracePeriodSeconds: Int = 10,
    val blockedPackages: Set<String> = UserPreferencesDataStore.DEFAULT_BLOCKED_PACKAGES,
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val shortFormFeedBlockingEnabled: Boolean = true,
    val cameraMonitoringEnabled: Boolean = true,
    val aiCheckIntervalSeconds: Int = UserPreferencesDataStore.DEFAULT_AI_CHECK_INTERVAL_SECONDS,
    val recentSessions: List<FocusSessionEntity> = emptyList(),
    val isBlockerEnabled: Boolean = false,
    val isCameraPermissionGranted: Boolean = false,
    val isCameraMonitoring: Boolean = false,
    val aiMonitorStatus: String = "Camera monitoring idle",
    val lastCheckResult: com.nodoomscrolling.app.ai.FocusCheckResult? = null,
    val timer: FocusTimerSnapshot = FocusTimerSnapshot(),
) {
    val blockedAppCount: Int get() = blockedPackages.size
}

class FocusViewModel(
    private val blockerController: BlockerController,
    private val preferences: UserPreferencesDataStore,
    private val sessionRepository: FocusSessionRepository,
    private val installedAppsProvider: InstalledAppsProvider? = null,
) : ViewModel() {

    private val _uiState = MutableStateFlow(FocusUiState())
    val uiState: StateFlow<FocusUiState> = _uiState.asStateFlow()

    private val timerEngine = FocusTimerEngine(
        scope = viewModelScope,
        blockerSink = TimerBlockerSink { state, remainingSeconds ->
            handleBlockerUpdate(state, remainingSeconds)
        },
        persistenceSink = TimerPersistenceSink { summary ->
            persistSessionSummary(summary)
        },
    )

    init {
        observePreferences()
        observeSessions()
        observeTimer()
        observeCameraMonitor()
        loadInstalledApps()
    }

    private fun observePreferences() {
        viewModelScope.launch {
            preferences.defaultSessionMinutes.collect { minutes ->
                _uiState.update { current ->
                    current.copy(selectedDurationMinutes = minutes.coerceIn(MIN_DURATION_MINUTES, MAX_DURATION_MINUTES))
                }
            }
        }
        viewModelScope.launch {
            preferences.gracePeriodSeconds.collect { seconds ->
                _uiState.update { it.copy(gracePeriodSeconds = seconds.coerceAtLeast(0)) }
            }
        }
        viewModelScope.launch {
            preferences.blockedPackages.collect { packages ->
                _uiState.update { it.copy(blockedPackages = packages) }
                if (BlockerSessionBridge.isBlockingActive(_uiState.value.timer.state)) {
                    blockerController.enableBlocking(packages)
                }
            }
        }
        viewModelScope.launch {
            preferences.shortFormFeedBlockingEnabled.collect { enabled ->
                _uiState.update { it.copy(shortFormFeedBlockingEnabled = enabled) }
            }
        }
        viewModelScope.launch {
            preferences.cameraMonitoringEnabled.collect { enabled ->
                _uiState.update { it.copy(cameraMonitoringEnabled = enabled) }
            }
        }
        viewModelScope.launch {
            preferences.aiCheckIntervalSeconds.collect { seconds ->
                _uiState.update { it.copy(aiCheckIntervalSeconds = seconds) }
            }
        }
    }

    private fun observeSessions() {
        viewModelScope.launch {
            sessionRepository.observeSessions().collect { sessions ->
                _uiState.update { it.copy(recentSessions = sessions) }
            }
        }
    }

    private fun observeTimer() {
        viewModelScope.launch {
            timerEngine.snapshot.collect { snapshot ->
                _uiState.update { it.copy(timer = snapshot) }
            }
        }
    }

    private fun observeCameraMonitor() {
        viewModelScope.launch {
            FocusMonitorBridge.isMonitoring.collect { active ->
                _uiState.update { it.copy(isCameraMonitoring = active) }
            }
        }
        viewModelScope.launch {
            FocusMonitorBridge.statusMessage.collect { status ->
                _uiState.update { it.copy(aiMonitorStatus = status) }
            }
        }
        viewModelScope.launch {
            FocusMonitorBridge.lastCheckResult.collect { result ->
                _uiState.update { it.copy(lastCheckResult = result) }
            }
        }
        viewModelScope.launch {
            FocusMonitorBridge.sessionEvents.collect { event ->
                when (event) {
                    SessionEvent.DistractionDetected -> timerEngine.onDistractionDetected()
                    SessionEvent.FocusRestored -> timerEngine.onFocusRestored()
                    else -> Unit
                }
            }
        }
    }

    fun loadInstalledApps() {
        val provider = installedAppsProvider ?: return
        viewModelScope.launch {
            val apps = runCatching { provider.loadLaunchableApps() }.getOrDefault(emptyList())
            _uiState.update { it.copy(installedApps = apps) }
        }
    }

    fun refreshBlockerPermission(enabled: Boolean = blockerController.hasRequiredPermissions()) {
        _uiState.update { it.copy(isBlockerEnabled = enabled) }
    }

    fun refreshCameraPermission(granted: Boolean) {
        _uiState.update { it.copy(isCameraPermissionGranted = granted) }
    }

    fun selectDurationMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(MIN_DURATION_MINUTES, MAX_DURATION_MINUTES)
        _uiState.update { it.copy(selectedDurationMinutes = clamped) }
        viewModelScope.launch {
            preferences.setDefaultSessionMinutes(clamped)
        }
    }

    fun setShortFormFeedBlockingEnabled(enabled: Boolean) {
        _uiState.update { it.copy(shortFormFeedBlockingEnabled = enabled) }
        viewModelScope.launch {
            preferences.setShortFormFeedBlockingEnabled(enabled)
        }
    }

    fun setCameraMonitoringEnabled(enabled: Boolean) {
        _uiState.update { it.copy(cameraMonitoringEnabled = enabled) }
        viewModelScope.launch {
            preferences.setCameraMonitoringEnabled(enabled)
        }
    }

    fun setAiCheckIntervalSeconds(seconds: Int) {
        val sanitized = if (seconds in UserPreferencesDataStore.SUPPORTED_CHECK_INTERVALS_SECONDS) {
            seconds
        } else {
            UserPreferencesDataStore.DEFAULT_AI_CHECK_INTERVAL_SECONDS
        }
        _uiState.update { it.copy(aiCheckIntervalSeconds = sanitized) }
        viewModelScope.launch {
            preferences.setAiCheckIntervalSeconds(sanitized)
        }
    }

    fun toggleBlockedPackage(packageName: String, blocked: Boolean) {
        val updated = if (blocked) {
            _uiState.value.blockedPackages + packageName
        } else {
            _uiState.value.blockedPackages - packageName
        }
        _uiState.update { it.copy(blockedPackages = updated) }
        viewModelScope.launch {
            preferences.setBlockedPackages(updated)
        }
    }

    fun startSession() {
        val current = _uiState.value
        timerEngine.startSession(
            durationSeconds = current.selectedDurationMinutes * 60L,
            gracePeriodSeconds = current.gracePeriodSeconds.toLong(),
        )
    }

    fun simulateDistracted() {
        timerEngine.onDistractionDetected()
    }

    fun simulateFocused() {
        timerEngine.onFocusRestored()
    }

    fun emergencyExit() {
        timerEngine.emergencyExit()
    }

    fun returnHome() {
        timerEngine.reset()
    }

    private fun handleBlockerUpdate(state: SessionState, remainingSeconds: Long) {
        BlockerSessionBridge.updateSession(state, remainingSeconds)
        val shouldBlock = BlockerSessionBridge.isBlockingActive(state)
        viewModelScope.launch {
            if (shouldBlock) {
                blockerController.enableBlocking(_uiState.value.blockedPackages)
            } else {
                blockerController.disableBlocking()
            }
        }
    }

    private suspend fun persistSessionSummary(summary: SessionSummary) {
        val sessionEntity = FocusSessionEntity(
            startedAtEpochMs = summary.startedAtEpochMs,
            endedAtEpochMs = summary.endedAtEpochMs,
            plannedDurationSec = summary.plannedDurationSeconds.toInt(),
            focusedDurationSec = summary.focusedDurationSeconds.toInt(),
            distractionCount = summary.pauseCount,
            finalState = summary.endReason.name,
        )
        val pauseEntities = summary.pauseLogs.map { record ->
            PauseLogEntity(
                sessionId = 0L,
                pausedAtEpochMs = record.pausedAtEpochMs,
                resumedAtEpochMs = record.resumedAtEpochMs,
                durationSec = record.durationSeconds,
                reason = record.reason,
            )
        }
        runCatching {
            sessionRepository.saveSessionWithPauseLogs(sessionEntity, pauseEntities)
        }
    }

    class Factory(
        private val blockerController: BlockerController,
        private val preferences: UserPreferencesDataStore,
        private val sessionRepository: FocusSessionRepository,
        private val installedAppsProvider: InstalledAppsProvider? = null,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(FocusViewModel::class.java)) {
                return FocusViewModel(
                    blockerController = blockerController,
                    preferences = preferences,
                    sessionRepository = sessionRepository,
                    installedAppsProvider = installedAppsProvider,
                ) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }

    companion object {
        const val MIN_DURATION_MINUTES = 5
        const val MAX_DURATION_MINUTES = 120
        val PRESET_MINUTES = listOf(15, 25, 45, 60)
    }
}
