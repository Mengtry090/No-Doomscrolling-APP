package com.nodoomscrolling.app.blocker

import android.content.Context
import com.nodoomscrolling.app.timer.SessionState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Shared in-process state bridge between the focus timer, FocusBlockerService,
 * and BlockedShieldActivity. Keeps enforcement decoupled from Compose UI.
 */
object BlockerSessionBridge {
    private val _sessionState = MutableStateFlow(SessionState.IDLE)
    val sessionState: StateFlow<SessionState> = _sessionState.asStateFlow()

    private val _remainingSeconds = MutableStateFlow(0L)
    val remainingSeconds: StateFlow<Long> = _remainingSeconds.asStateFlow()

    private val _activeBlocks = MutableStateFlow<Set<String>>(emptySet())
    val activeBlocks: StateFlow<Set<String>> = _activeBlocks.asStateFlow()

    fun updateSession(state: SessionState, remainingSeconds: Long) {
        _sessionState.value = state
        _remainingSeconds.value = remainingSeconds.coerceAtLeast(0L)
    }

    fun updateActiveBlocks(blockedPackages: Set<String>) {
        _activeBlocks.value = blockedPackages
    }

    fun isBlockingActive(state: SessionState = _sessionState.value): Boolean = when (state) {
        SessionState.RUNNING_FOCUSED,
        SessionState.GRACE_PERIOD,
        SessionState.PAUSED_DISTRACTED -> true

        SessionState.IDLE,
        SessionState.COMPLETED -> false
    }
}

/**
 * Default [BlockerController] backed by [BlockerSessionBridge] and
 * [AccessibilityPermissionHelper].
 */
class DefaultBlockerController(
    private val context: Context,
) : BlockerController {
    override val activeBlocks: Flow<Set<String>> = BlockerSessionBridge.activeBlocks

    override suspend fun enableBlocking(blockedPackages: Set<String>) {
        BlockerSessionBridge.updateActiveBlocks(blockedPackages)
    }

    override suspend fun disableBlocking() {
        BlockerSessionBridge.updateActiveBlocks(emptySet())
    }

    override fun hasRequiredPermissions(): Boolean =
        AccessibilityPermissionHelper.isAccessibilityServiceEnabled(
            context = context,
            serviceClass = FocusBlockerService::class.java,
        )
}
