package com.nodoomscrolling.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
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
    }

    val defaultSessionMinutes: Flow<Int> = context.userPreferencesDataStore.data.map { prefs ->
        prefs[Keys.DEFAULT_SESSION_MINUTES] ?: 25
    }

    val gracePeriodSeconds: Flow<Int> = context.userPreferencesDataStore.data.map { prefs ->
        prefs[Keys.GRACE_PERIOD_SECONDS] ?: 10
    }

    val blockedPackages: Flow<Set<String>> = context.userPreferencesDataStore.data.map { prefs ->
        prefs[Keys.BLOCKED_PACKAGES] ?: emptySet()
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
}
