package com.nodoomscrolling.app.blocker

/**
 * Supported short-form video feed surfaces that can be blocked independently
 * even when the host app itself is allowed.
 */
enum class ShortFormFeed(
    val displayName: String,
    val packageNames: Set<String>,
) {
    INSTAGRAM_REELS(
        displayName = "Instagram Reels",
        packageNames = setOf(BlockerDefaults.INSTAGRAM_PACKAGE),
    ),
    YOUTUBE_SHORTS(
        displayName = "YouTube Shorts",
        packageNames = setOf(BlockerDefaults.YOUTUBE_PACKAGE),
    ),
    TIKTOK_FEED(
        displayName = "TikTok Feed",
        packageNames = setOf(BlockerDefaults.TIKTOK_PACKAGE, BlockerDefaults.TIKTOK_LITE_ALT_PACKAGE),
    ),
}

/**
 * Immutable snapshot of observable UI signals from an accessibility node tree.
 * Kept Android-free so feed matching rules are fast and deterministic to unit test.
 */
data class AccessibilityNodeSnapshot(
    val packageName: String,
    val viewIds: Set<String> = emptySet(),
    val contentDescriptions: Set<String> = emptySet(),
    val classNames: Set<String> = emptySet(),
)

/**
 * Starter heuristic rules for detecting short-form video feeds.
 * Resource IDs and accessibility labels evolve across app versions, so rules are
 * intentionally centralized here for easy tuning.
 */
object ShortFormFeedDetector {

    private val instagramReelViewIds = setOf(
        "com.instagram.android:id/clips_viewer_view_pager",
        "com.instagram.android:id/clips_video_container",
        "com.instagram.android:id/reels_viewer_container",
    )

    private val youtubeShortsViewIds = setOf(
        "com.google.android.youtube:id/reel_player_page_container",
        "com.google.android.youtube:id/reel_recycler",
        "com.google.android.youtube:id/shorts_player",
    )

    private val tiktokFeedViewIds = setOf(
        "com.zhiliaoapp.musically:id/viewpager",
        "com.ss.android.ugc.trill:id/viewpager",
        "com.zhiliaoapp.musically:id/feed_container",
        "com.ss.android.ugc.trill:id/feed_container",
    )

    private val instagramReelKeywords = setOf("reel", "reels")
    private val youtubeShortsKeywords = setOf("shorts")
    private val tiktokFeedKeywords = setOf("for you", "following", "tiktok")

    fun detectFeed(snapshot: AccessibilityNodeSnapshot): ShortFormFeed? = when (snapshot.packageName) {
        BlockerDefaults.INSTAGRAM_PACKAGE -> {
            if (matchesRule(snapshot, instagramReelViewIds, instagramReelKeywords)) {
                ShortFormFeed.INSTAGRAM_REELS
            } else {
                null
            }
        }

        BlockerDefaults.YOUTUBE_PACKAGE -> {
            if (matchesRule(snapshot, youtubeShortsViewIds, youtubeShortsKeywords)) {
                ShortFormFeed.YOUTUBE_SHORTS
            } else {
                null
            }
        }

        BlockerDefaults.TIKTOK_PACKAGE,
        BlockerDefaults.TIKTOK_LITE_ALT_PACKAGE -> {
            if (matchesRule(snapshot, tiktokFeedViewIds, tiktokFeedKeywords) ||
                snapshot.classNames.any { it.contains("ViewPager", ignoreCase = true) }
            ) {
                ShortFormFeed.TIKTOK_FEED
            } else {
                null
            }
        }

        else -> null
    }

    private fun matchesRule(
        snapshot: AccessibilityNodeSnapshot,
        viewIdHints: Set<String>,
        descriptionKeywords: Set<String>,
    ): Boolean {
        if (snapshot.viewIds.any { id -> viewIdHints.any { hint -> id.equals(hint, ignoreCase = true) } }) {
            return true
        }
        return snapshot.contentDescriptions.any { desc ->
            val normalized = desc.trim().lowercase()
            descriptionKeywords.any { keyword ->
                normalized == keyword || normalized.contains("$keyword player") || normalized.contains("$keyword tab")
            }
        }
    }
}
