package com.nodoomscrolling.app.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Lightweight representation of a launchable app installed on the device.
 */
data class InstalledAppInfo(
    val packageName: String,
    val label: String,
)

/**
 * Pure, unit-testable filtering and sorting helper for the blocklist app picker.
 */
object InstalledAppFilter {
    private val KNOWN_LABELS: Map<String, String> = mapOf(
        "com.instagram.android" to "Instagram",
        "com.zhiliaoapp.musically" to "TikTok",
        "com.ss.android.ugc.trill" to "TikTok",
        "com.google.android.youtube" to "YouTube",
    )

    /**
     * Merges installed launchable apps with any currently blocked packages (so users can
     * still view/uncheck default or uninstalled packages), filters by [query] against
     * label or package name (case-insensitive), and sorts blocked apps first then alphabetically.
     */
    fun filterAndSort(
        installedApps: List<InstalledAppInfo>,
        blockedPackages: Set<String>,
        query: String,
    ): List<InstalledAppInfo> {
        val byPackage = LinkedHashMap<String, InstalledAppInfo>()
        for (app in installedApps) {
            byPackage.putIfAbsent(app.packageName, app)
        }
        for (pkg in blockedPackages) {
            byPackage.putIfAbsent(
                pkg,
                InstalledAppInfo(
                    packageName = pkg,
                    label = KNOWN_LABELS[pkg] ?: pkg,
                ),
            )
        }

        val normalizedQuery = query.trim().lowercase()
        val filtered = if (normalizedQuery.isEmpty()) {
            byPackage.values
        } else {
            byPackage.values.filter { app ->
                app.label.lowercase().contains(normalizedQuery) ||
                    app.packageName.lowercase().contains(normalizedQuery)
            }
        }

        return filtered.sortedWith(
            compareByDescending<InstalledAppInfo> { it.packageName in blockedPackages }
                .thenBy { it.label.lowercase() }
                .thenBy { it.packageName },
        )
    }
}

/**
 * Queries launchable apps installed on the device (requires `<queries>` in AndroidManifest.xml
 * for Android 11+ / API 30+).
 */
class InstalledAppsProvider(
    private val context: Context,
) {
    suspend fun loadLaunchableApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val selfPackage = context.packageName

        val resolved = runCatching {
            pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        }.getOrDefault(emptyList())

        resolved
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == selfPackage) return@mapNotNull null
                val label = runCatching { info.loadLabel(pm)?.toString() }
                    .getOrNull()
                    ?.takeIf { it.isNotBlank() }
                    ?: pkg
                InstalledAppInfo(packageName = pkg, label = label)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }
}
