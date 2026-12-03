package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Persistent record of geofence arrival triggers, snoozes, dismissals, and simulated test events.
 */
@Entity(tableName = "alarm_history")
data class AlarmHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val alarmId: String,
    val alarmName: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val radiusMeters: Float,
    val triggeredAt: Long = System.currentTimeMillis(),
    val dismissedAt: Long? = null,
    val eventType: String = EVENT_ARRIVED,
    val isSimulated: Boolean = false
) {
    companion object {
        const val EVENT_ARRIVED = "ARRIVED"
        const val EVENT_SNOOZED = "SNOOZED"
        const val EVENT_DISMISSED = "DISMISSED"
        const val EVENT_SIMULATED = "SIMULATED"
    }
}
