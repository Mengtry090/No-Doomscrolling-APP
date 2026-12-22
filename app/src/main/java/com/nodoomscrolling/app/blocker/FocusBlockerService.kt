package com.nodoomscrolling.app.blocker

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.nodoomscrolling.app.data.UserPreferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * AccessibilityService that monitors foreground app and short-form feed changes
 * during active focus sessions and presents [BlockedShieldActivity].
 *
 * Only reads foreground package names and limited node metadata (view IDs, class
 * names, and content descriptions) strictly to detect blocked apps/feeds.
 */
class FocusBlockerService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @Volatile
    private var blockedPackages: Set<String> = BlockerDefaults.DEFAULT_BLOCKED_PACKAGES

    @Volatile
    private var shortFormFeedBlockingEnabled: Boolean = true

    private var lastBlockedLaunchElapsedMs: Long = 0L
    private var lastBlockedKey: String? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        val preferences = UserPreferencesDataStore(applicationContext)

        serviceScope.launch {
            preferences.blockedPackages.collectLatest { packages ->
                blockedPackages = packages
                BlockerSessionBridge.updateActiveBlocks(packages)
            }
        }
        serviceScope.launch {
            preferences.shortFormFeedBlockingEnabled.collectLatest { enabled ->
                shortFormFeedBlockingEnabled = enabled
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        val packageName = event.packageName?.toString() ?: return
        if (packageName in BlockerDefaults.IGNORED_PACKAGES) return
        if (!BlockerSessionBridge.isBlockingActive()) return

        // 1. Check full-app blocklist first.
        if (packageName in blockedPackages) {
            launchShieldIfAllowed(
                blockedPackage = packageName,
                displayLabel = BlockerDefaults.packageDisplayName(packageName),
                feedName = null,
            )
            return
        }

        // 2. Otherwise inspect short-form feed hooks when enabled.
        if (!shortFormFeedBlockingEnabled) return
        if (packageName !in SHORT_FORM_CANDIDATE_PACKAGES) return

        val snapshot = captureSnapshot(packageName, rootInActiveWindow) ?: return
        val detectedFeed = ShortFormFeedDetector.detectFeed(snapshot) ?: return

        launchShieldIfAllowed(
            blockedPackage = packageName,
            displayLabel = detectedFeed.displayName,
            feedName = detectedFeed.name,
        )
    }

    override fun onInterrupt() {
        // No continuous feedback loop to interrupt.
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun launchShieldIfAllowed(
        blockedPackage: String,
        displayLabel: String,
        feedName: String?,
    ) {
        val now = SystemClock.elapsedRealtime()
        val key = "$blockedPackage:${feedName ?: "APP"}"
        if (key == lastBlockedKey && now - lastBlockedLaunchElapsedMs < LAUNCH_DEBOUNCE_MS) {
            return
        }

        lastBlockedKey = key
        lastBlockedLaunchElapsedMs = now

        val intent = Intent(this, BlockedShieldActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(BlockedShieldActivity.EXTRA_BLOCKED_PACKAGE, blockedPackage)
            putExtra(BlockedShieldActivity.EXTRA_DISPLAY_LABEL, displayLabel)
            putExtra(BlockedShieldActivity.EXTRA_FEED_NAME, feedName)
            putExtra(
                BlockedShieldActivity.EXTRA_REMAINING_SECONDS,
                BlockerSessionBridge.remainingSeconds.value,
            )
        }
        startActivity(intent)
    }

    private fun captureSnapshot(
        packageName: String,
        root: AccessibilityNodeInfo?,
    ): AccessibilityNodeSnapshot? {
        root ?: return null
        val viewIds = mutableSetOf<String>()
        val contentDescriptions = mutableSetOf<String>()
        val classNames = mutableSetOf<String>()
        val visited = ArrayDeque<Pair<AccessibilityNodeInfo, Int>>()
        visited.add(root to 0)

        var nodesInspected = 0
        while (visited.isNotEmpty() && nodesInspected < MAX_INSPECTED_NODES) {
            val (node, depth) = visited.removeFirst()
            nodesInspected++

            node.viewIdResourceName?.let { viewIds.add(it) }
            node.contentDescription?.toString()?.takeIf { it.isNotBlank() }?.let {
                contentDescriptions.add(it)
            }
            node.className?.toString()?.let { classNames.add(it) }

            if (depth < MAX_TREE_DEPTH) {
                for (i in 0 until node.childCount) {
                    val child = node.getChild(i) ?: continue
                    visited.add(child to depth + 1)
                }
            }
        }

        return AccessibilityNodeSnapshot(
            packageName = packageName,
            viewIds = viewIds,
            contentDescriptions = contentDescriptions,
            classNames = classNames,
        )
    }

    companion object {
        private const val LAUNCH_DEBOUNCE_MS = 1_500L
        private const val MAX_INSPECTED_NODES = 64
        private const val MAX_TREE_DEPTH = 6

        private val SHORT_FORM_CANDIDATE_PACKAGES: Set<String> = ShortFormFeed.entries
            .flatMap { it.packageNames }
            .toSet()
    }
}
