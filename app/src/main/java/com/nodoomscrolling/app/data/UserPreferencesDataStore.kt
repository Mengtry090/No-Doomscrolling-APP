package com.nodoomscrolling.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "user_preferences",
)

/**
 * Preferences DataStore wrapper for lightweight user settings.
 */
class UserPreferencesDataStore(
    private val context: Context,
) {
    private object Keys {
        val DEFAULT_SESSION_MINUTES = intPreferencesKey("default_session_minutes")
        val GRACE_PERIOD_SECONDS = intPreferencesKey("grace_period_seconds")
        val BLOCKED_PACKAGES = stringSetPreferencesKey("blocked_packages")
        val SHORT_FORM_FEED_BLOCKING_ENABLED = booleanPreferencesKey("short_form_feed_blocking_enabled")
        val CAMERA_MONITORING_ENABLED = booleanPreferencesKey("camera_monitoring_enabled")
        val AI_CHECK_INTERVAL_SECONDS = intPreferencesKey("ai_check_interval_seconds")
    }

    val defaultSessionMinutes: Flow<Int> = context.userPreferencesDataStore.data.map { prefs ->
        prefs[Keys.DEFAULT_SESSION_MINUTES] ?: 25
    }

    val gracePeriodSeconds: Flow<Int> = context.userPreferencesDataStore.data.map { prefs ->
        prefs[Keys.GRACE_PERIOD_SECONDS] ?: 10
    }

    val blockedPackages: Flow<Set<String>> = context.userPreferencesDataStore.data.map { prefs ->
        prefs[Keys.BLOCKED_PACKAGES] ?: DEFAULT_BLOCKED_PACKAGES
    }

    val shortFormFeedBlockingEnabled: Flow<Boolean> = context.userPreferencesDataStore.data.map { prefs ->
        prefs[Keys.SHORT_FORM_FEED_BLOCKING_ENABLED] ?: true
    }

    val cameraMonitoringEnabled: Flow<Boolean> = context.userPreferencesDataStore.data.map { prefs ->
        prefs[Keys.CAMERA_MONITORING_ENABLED] ?: true
    }

    val aiCheckIntervalSeconds: Flow<Int> = context.userPreferencesDataStore.data.map { prefs ->
        val raw = prefs[Keys.AI_CHECK_INTERVAL_SECONDS] ?: DEFAULT_AI_CHECK_INTERVAL_SECONDS
        if (raw in SUPPORTED_CHECK_INTERVALS_SECONDS) raw else DEFAULT_AI_CHECK_INTERVAL_SECONDS
    }

    suspend fun setDefaultSessionMinutes(minutes: Int) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_SESSION_MINUTES] = minutes.coerceAtLeast(1)
        }
    }

    suspend fun setGracePeriodSeconds(seconds: Int) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.GRACE_PERIOD_SECONDS] = seconds.coerceAtLeast(0)
        }
    }

    suspend fun setBlockedPackages(packages: Set<String>) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.BLOCKED_PACKAGES] = packages
        }
    }

    suspend fun setShortFormFeedBlockingEnabled(enabled: Boolean) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.SHORT_FORM_FEED_BLOCKING_ENABLED] = enabled
        }
    }

    suspend fun setCameraMonitoringEnabled(enabled: Boolean) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.CAMERA_MONITORING_ENABLED] = enabled
        }
    }

    suspend fun setAiCheckIntervalSeconds(seconds: Int) {
        val sanitized = if (seconds in SUPPORTED_CHECK_INTERVALS_SECONDS) {
            seconds
        } else {
            DEFAULT_AI_CHECK_INTERVAL_SECONDS
        }
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.AI_CHECK_INTERVAL_SECONDS] = sanitized
        }
    }

    companion object {
        const val DEFAULT_AI_CHECK_INTERVAL_SECONDS = 15
        val SUPPORTED_CHECK_INTERVALS_SECONDS: List<Int> = listOf(10, 15, 20, 30)

        val DEFAULT_BLOCKED_PACKAGES: Set<String> = setOf(
            "com.instagram.android",
            "com.zhiliaoapp.musically",
            "com.ss.android.ugc.trill",
            "com.google.android.youtube",
        )
    }
}
