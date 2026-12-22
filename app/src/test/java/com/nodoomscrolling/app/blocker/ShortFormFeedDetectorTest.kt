package com.nodoomscrolling.app.blocker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ShortFormFeedDetectorTest {

    @Test
    fun `detects Instagram Reels by view id`() {
        val snapshot = AccessibilityNodeSnapshot(
            packageName = BlockerDefaults.INSTAGRAM_PACKAGE,
            viewIds = setOf("com.instagram.android:id/clips_viewer_view_pager"),
        )
        assertEquals(ShortFormFeed.INSTAGRAM_REELS, ShortFormFeedDetector.detectFeed(snapshot))
    }

    @Test
    fun `ignores normal Instagram home screen`() {
        val snapshot = AccessibilityNodeSnapshot(
            packageName = BlockerDefaults.INSTAGRAM_PACKAGE,
            viewIds = setOf("com.instagram.android:id/main_feed_list"),
            contentDescriptions = setOf("Home", "Search"),
        )
        assertNull(ShortFormFeedDetector.detectFeed(snapshot))
    }

    @Test
    fun `detects YouTube Shorts by view id or label`() {
        val byId = AccessibilityNodeSnapshot(
            packageName = BlockerDefaults.YOUTUBE_PACKAGE,
            viewIds = setOf("com.google.android.youtube:id/reel_player_page_container"),
        )
        val byLabel = AccessibilityNodeSnapshot(
            packageName = BlockerDefaults.YOUTUBE_PACKAGE,
            contentDescriptions = setOf("Shorts player"),
        )
        assertEquals(ShortFormFeed.YOUTUBE_SHORTS, ShortFormFeedDetector.detectFeed(byId))
        assertEquals(ShortFormFeed.YOUTUBE_SHORTS, ShortFormFeedDetector.detectFeed(byLabel))
    }

    @Test
    fun `detects TikTok feed on both package variants`() {
        val main = AccessibilityNodeSnapshot(
            packageName = BlockerDefaults.TIKTOK_PACKAGE,
            viewIds = setOf("com.zhiliaoapp.musically:id/viewpager"),
        )
        val alt = AccessibilityNodeSnapshot(
            packageName = BlockerDefaults.TIKTOK_LITE_ALT_PACKAGE,
            contentDescriptions = setOf("For You"),
        )
        assertEquals(ShortFormFeed.TIKTOK_FEED, ShortFormFeedDetector.detectFeed(main))
        assertEquals(ShortFormFeed.TIKTOK_FEED, ShortFormFeedDetector.detectFeed(alt))
    }
}
