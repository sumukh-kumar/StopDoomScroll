package com.stopdoomscroll.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "stop_doomscroll_settings"
)

data class UserSettings(
    val monitoredPackages: Set<String> = SettingsRepository.DEFAULT_MONITORED_PACKAGES,
    val pauseDurationSeconds: Int = SettingsRepository.DEFAULT_PAUSE_DURATION_SECONDS,
    val cooldownMinutes: Int = SettingsRepository.DEFAULT_COOLDOWN_MINUTES,
) {
    val cooldownDurationMs: Long
        get() = cooldownMinutes * 60_000L
}

class SettingsRepository(private val context: Context) {

    private val dataStore: DataStore<Preferences>
        get() = context.applicationContext.settingsDataStore

    val settingsFlow: Flow<UserSettings> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            UserSettings(
                monitoredPackages = prefs[KEY_MONITORED_PACKAGES] ?: DEFAULT_MONITORED_PACKAGES,
                pauseDurationSeconds = (prefs[KEY_PAUSE_DURATION_SECONDS]
                    ?: DEFAULT_PAUSE_DURATION_SECONDS)
                    .coerceIn(ABSOLUTE_MIN_PAUSE_SECONDS, ABSOLUTE_MAX_PAUSE_SECONDS),
                cooldownMinutes = (prefs[KEY_COOLDOWN_MINUTES] ?: DEFAULT_COOLDOWN_MINUTES)
                    .coerceIn(ABSOLUTE_MIN_COOLDOWN_MINUTES, ABSOLUTE_MAX_COOLDOWN_MINUTES),
            )
        }

    val monitoredPackagesFlow: Flow<Set<String>> = settingsFlow.map { it.monitoredPackages }

    val pauseDurationSecondsFlow: Flow<Int> = settingsFlow.map { it.pauseDurationSeconds }

    val cooldownMinutesFlow: Flow<Int> = settingsFlow.map { it.cooldownMinutes }

    suspend fun getSettingsOnce(): UserSettings = settingsFlow.first()

    suspend fun setPackageEnabled(packageName: String, enabled: Boolean) {
        val trimmed = packageName.trim()
        if (trimmed.isEmpty()) return
        dataStore.edit { prefs ->
            val current = prefs[KEY_MONITORED_PACKAGES] ?: DEFAULT_MONITORED_PACKAGES
            prefs[KEY_MONITORED_PACKAGES] = if (enabled) {
                current + trimmed
            } else {
                current - trimmed
            }
        }
    }

    suspend fun addPackage(packageName: String) {
        setPackageEnabled(packageName, enabled = true)
    }

    suspend fun removePackage(packageName: String) {
        setPackageEnabled(packageName, enabled = false)
    }

    suspend fun setPauseDurationSeconds(seconds: Int) {
        val sanitized = seconds.coerceIn(ABSOLUTE_MIN_PAUSE_SECONDS, ABSOLUTE_MAX_PAUSE_SECONDS)
        dataStore.edit { prefs ->
            prefs[KEY_PAUSE_DURATION_SECONDS] = sanitized
        }
    }

    suspend fun setCooldownMinutes(minutes: Int) {
        val sanitized = minutes.coerceIn(ABSOLUTE_MIN_COOLDOWN_MINUTES, ABSOLUTE_MAX_COOLDOWN_MINUTES)
        dataStore.edit { prefs ->
            prefs[KEY_COOLDOWN_MINUTES] = sanitized
        }
    }

    companion object {
        val DEFAULT_MONITORED_PACKAGES: Set<String> = setOf(
            "com.instagram.android",
            "com.google.android.youtube",
            "com.reddit.frontpage",
            "com.zhiliaoapp.musically",
        )

        const val DEFAULT_PAUSE_DURATION_SECONDS = 5
        const val MIN_PAUSE_DURATION_SECONDS = 3
        const val MAX_PAUSE_DURATION_SECONDS = 15

        const val DEFAULT_COOLDOWN_MINUTES = 10
        const val MIN_COOLDOWN_MINUTES = 1
        const val MAX_COOLDOWN_MINUTES = 60

        const val ABSOLUTE_MIN_PAUSE_SECONDS = 1
        const val ABSOLUTE_MAX_PAUSE_SECONDS = 3_600

        const val ABSOLUTE_MIN_COOLDOWN_MINUTES = 0
        const val ABSOLUTE_MAX_COOLDOWN_MINUTES = 1_440

        private val KEY_MONITORED_PACKAGES = stringSetPreferencesKey("monitored_packages")
        private val KEY_PAUSE_DURATION_SECONDS = intPreferencesKey("pause_duration_seconds")
        private val KEY_COOLDOWN_MINUTES = intPreferencesKey("cooldown_minutes")
    }
}
