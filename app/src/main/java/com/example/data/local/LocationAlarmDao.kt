package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LocationAlarmDao {
    @Query("SELECT * FROM location_alarms ORDER BY isEnabled DESC, updatedAt DESC")
    fun observeAllAlarms(): Flow<List<LocationAlarmEntity>>

    @Query("SELECT * FROM location_alarms WHERE isEnabled = 1 ORDER BY updatedAt DESC")
    fun observeEnabledAlarms(): Flow<List<LocationAlarmEntity>>

    @Query("SELECT * FROM location_alarms WHERE isEnabled = 1")
    suspend fun getEnabledAlarms(): List<LocationAlarmEntity>

    @Query("SELECT * FROM location_alarms ORDER BY updatedAt DESC")
    suspend fun getAllAlarms(): List<LocationAlarmEntity>

    @Query("SELECT * FROM location_alarms WHERE id = :id LIMIT 1")
    suspend fun getAlarmById(id: String): LocationAlarmEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAlarm(alarm: LocationAlarmEntity)

    @Update
    suspend fun updateAlarm(alarm: LocationAlarmEntity)

    @Query("DELETE FROM location_alarms WHERE id = :id")
    suspend fun deleteAlarmById(id: String)

    @Query(
        "UPDATE location_alarms SET isEnabled = :enabled, hasTriggered = CASE WHEN :enabled = 1 THEN 0 ELSE hasTriggered END, updatedAt = :updatedAt WHERE id = :id"
    )
    suspend fun setAlarmEnabled(id: String, enabled: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query(
        "UPDATE location_alarms SET hasTriggered = 1, lastTriggeredAt = :triggeredAt, isEnabled = CASE WHEN repeatEnabled = 1 THEN 1 ELSE 0 END, updatedAt = :triggeredAt WHERE id = :id"
    )
    suspend fun markTriggered(id: String, triggeredAt: Long = System.currentTimeMillis())

    @Query("UPDATE location_alarms SET hasTriggered = 0, updatedAt = :updatedAt WHERE id = :id")
    suspend fun resetTriggered(id: String, updatedAt: Long = System.currentTimeMillis())
}
