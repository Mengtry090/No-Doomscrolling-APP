package com.nodoomscrolling.app.blocker

/**
 * Known package names and starter display labels for commonly doomscrolled apps.
 */
object BlockerDefaults {
    const val INSTAGRAM_PACKAGE = "com.instagram.android"
    const val TIKTOK_PACKAGE = "com.zhiliaoapp.musically"
    const val TIKTOK_LITE_ALT_PACKAGE = "com.ss.android.ugc.trill"
    const val YOUTUBE_PACKAGE = "com.google.android.youtube"

    val DEFAULT_BLOCKED_PACKAGES: Set<String> = setOf(
        INSTAGRAM_PACKAGE,
        TIKTOK_PACKAGE,
        TIKTOK_LITE_ALT_PACKAGE,
        YOUTUBE_PACKAGE,
    )

    val IGNORED_PACKAGES: Set<String> = setOf(
        "com.nodoomscrolling.app",
        "com.android.systemui",
        "com.android.settings",
    )

    private val DISPLAY_NAMES: Map<String, String> = mapOf(
        INSTAGRAM_PACKAGE to "Instagram",
        TIKTOK_PACKAGE to "TikTok",
        TIKTOK_LITE_ALT_PACKAGE to "TikTok",
        YOUTUBE_PACKAGE to "YouTube",
    )

    fun packageDisplayName(packageName: String): String =
        DISPLAY_NAMES[packageName] ?: packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }
}
