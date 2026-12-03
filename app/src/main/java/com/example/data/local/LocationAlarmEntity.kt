package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

/**
 * Persistent Room entity representing a user-created location-based alarm.
 * The [id] is also used as the unique requestId for Google Play Services GeofencingClient.
 */
@Entity(tableName = "location_alarms")
data class LocationAlarmEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val radiusMeters: Float = 500f,
    val soundKey: String = SOUND_KEY_BUNDLED_PULSE,
    val vibrateEnabled: Boolean = true,
    val repeatEnabled: Boolean = false,
    val useDwellTransition: Boolean = false,
    val loiteringDelaySeconds: Int = 60,
    val isEnabled: Boolean = true,
    val hasTriggered: Boolean = false,
    val lastTriggeredAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val MIN_RADIUS_METERS = 100f
        const val DEFAULT_RADIUS_METERS = 500f
        const val SOUND_KEY_BUNDLED_PULSE = "bundled:alarm_pulse"
        const val SOUND_KEY_BUNDLED_CHIME = "bundled:alarm_chime"
        const val SOUND_KEY_BUNDLED_SIREN = "bundled:alarm_siren"
        const val SOUND_KEY_SYSTEM_DEFAULT = "system:default_alarm"
    }
}
