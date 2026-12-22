package com.nodoomscrolling.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class InstalledAppFilterTest {

    private val sampleApps = listOf(
        InstalledAppInfo("com.spotify.music", "Spotify"),
        InstalledAppInfo("com.instagram.android", "Instagram"),
        InstalledAppInfo("org.mozilla.firefox", "Firefox"),
        InstalledAppInfo("com.reddit.frontpage", "Reddit"),
    )

    @Test
    fun `blocked apps appear before unblocked apps and sorted alphabetically`() {
        val blocked = setOf("com.reddit.frontpage", "com.instagram.android")
        val result = InstalledAppFilter.filterAndSort(sampleApps, blocked, query = "")

        assertEquals(
            listOf("Instagram", "Reddit", "Firefox", "Spotify"),
            result.map { it.label },
        )
    }

    @Test
    fun `filter matches app label and package name case-insensitively`() {
        val byLabel = InstalledAppFilter.filterAndSort(sampleApps, emptySet(), query = "SPOT")
        assertEquals(listOf("com.spotify.music"), byLabel.map { it.packageName })

        val byPackage = InstalledAppFilter.filterAndSort(sampleApps, emptySet(), query = "mozilla")
        assertEquals(listOf("org.mozilla.firefox"), byPackage.map { it.packageName })
    }

    @Test
    fun `uninstalled blocked defaults remain visible with friendly labels`() {
        val blocked = setOf("com.zhiliaoapp.musically", "com.google.android.youtube")
        val result = InstalledAppFilter.filterAndSort(sampleApps, blocked, query = "")

        assertEquals(
            listOf("TikTok", "YouTube"),
            result.take(2).map { it.label },
        )
    }
}
