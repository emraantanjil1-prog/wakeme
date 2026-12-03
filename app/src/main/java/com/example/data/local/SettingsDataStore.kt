package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.whereAlarmDataStore: DataStore<Preferences> by preferencesDataStore(name = "where_alarm_prefs")

data class AppPreferences(
    val onboardingCompleted: Boolean = false,
    val defaultRadiusMeters: Float = LocationAlarmEntity.DEFAULT_RADIUS_METERS,
    val defaultSoundKey: String = LocationAlarmEntity.SOUND_KEY_BUNDLED_PULSE,
    val defaultVibrationEnabled: Boolean = true,
    val snoozeDurationMinutes: Int = 2,
    val developerTestingMode: Boolean = false
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val DEFAULT_RADIUS_METERS = floatPreferencesKey("default_radius_meters")
        val DEFAULT_SOUND_KEY = stringPreferencesKey("default_sound_key")
        val DEFAULT_VIBRATION = booleanPreferencesKey("default_vibration")
        val SNOOZE_DURATION_MINUTES = intPreferencesKey("snooze_duration_minutes")
        val DEVELOPER_TESTING_MODE = booleanPreferencesKey("developer_testing_mode")
    }

    val preferences: Flow<AppPreferences> = context.whereAlarmDataStore.data.map { prefs ->
        AppPreferences(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            defaultRadiusMeters = (prefs[Keys.DEFAULT_RADIUS_METERS] ?: LocationAlarmEntity.DEFAULT_RADIUS_METERS)
                .coerceAtLeast(LocationAlarmEntity.MIN_RADIUS_METERS),
            defaultSoundKey = prefs[Keys.DEFAULT_SOUND_KEY] ?: LocationAlarmEntity.SOUND_KEY_BUNDLED_PULSE,
            defaultVibrationEnabled = prefs[Keys.DEFAULT_VIBRATION] ?: true,
            snoozeDurationMinutes = (prefs[Keys.SNOOZE_DURATION_MINUTES] ?: 2).coerceIn(1, 30),
            developerTestingMode = prefs[Keys.DEVELOPER_TESTING_MODE] ?: false
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.whereAlarmDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setDefaultRadiusMeters(radiusMeters: Float) {
        context.whereAlarmDataStore.edit {
            it[Keys.DEFAULT_RADIUS_METERS] = radiusMeters.coerceAtLeast(LocationAlarmEntity.MIN_RADIUS_METERS)
        }
    }

    suspend fun setDefaultSoundKey(soundKey: String) {
        context.whereAlarmDataStore.edit { it[Keys.DEFAULT_SOUND_KEY] = soundKey }
    }

    suspend fun setDefaultVibrationEnabled(enabled: Boolean) {
        context.whereAlarmDataStore.edit { it[Keys.DEFAULT_VIBRATION] = enabled }
    }

    suspend fun setSnoozeDurationMinutes(minutes: Int) {
        context.whereAlarmDataStore.edit { it[Keys.SNOOZE_DURATION_MINUTES] = minutes.coerceIn(1, 30) }
    }

    suspend fun setDeveloperTestingMode(enabled: Boolean) {
        context.whereAlarmDataStore.edit { it[Keys.DEVELOPER_TESTING_MODE] = enabled }
    }
}
