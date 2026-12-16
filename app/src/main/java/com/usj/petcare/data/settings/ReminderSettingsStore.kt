package com.usj.petcare.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import com.usj.petcare.model.ReminderSettings
import java.io.IOException
import java.time.LocalTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

interface ReminderSettingsStore {
    val settings: Flow<ReminderSettings>
    suspend fun setEnabled(enabled: Boolean)
    suspend fun setDefaultTime(time: LocalTime)
    suspend fun current(): ReminderSettings = settings.first()
}

/**
 * Reminder preferences in Preferences DataStore ("settings.preferences_pb" in the app's files).
 * A missing or unreadable file falls back to the defaults instead of crashing.
 */
class DataStoreReminderSettings(private val dataStore: DataStore<Preferences>) : ReminderSettingsStore {

    override val settings: Flow<ReminderSettings> = dataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { prefs ->
            ReminderSettings(
                enabled = prefs[ENABLED] ?: true,
                defaultTime = prefs[DEFAULT_MINUTE]
                    ?.takeIf { it in 0 until 24 * 60 }
                    ?.let { LocalTime.of(it / 60, it % 60) }
                    ?: ReminderSettings.DEFAULT_TIME
            )
        }

    override suspend fun setEnabled(enabled: Boolean) {
        dataStore.edit { it[ENABLED] = enabled }
    }

    override suspend fun setDefaultTime(time: LocalTime) {
        dataStore.edit { it[DEFAULT_MINUTE] = time.hour * 60 + time.minute }
    }

    private companion object {
        val ENABLED = booleanPreferencesKey("reminders_enabled")
        val DEFAULT_MINUTE = intPreferencesKey("default_reminder_minute")
    }
}
