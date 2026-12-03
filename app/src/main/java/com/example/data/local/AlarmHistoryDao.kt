package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AlarmHistoryDao {
    @Query("SELECT * FROM alarm_history ORDER BY triggeredAt DESC")
    fun observeAllHistory(): Flow<List<AlarmHistoryEntity>>

    @Query("SELECT * FROM alarm_history ORDER BY triggeredAt DESC LIMIT :limit")
    fun observeRecentHistory(limit: Int = 5): Flow<List<AlarmHistoryEntity>>

    @Query("SELECT * FROM alarm_history WHERE alarmId = :alarmId ORDER BY triggeredAt DESC")
    fun observeHistoryForAlarm(alarmId: String): Flow<List<AlarmHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(entry: AlarmHistoryEntity): Long

    @Query("UPDATE alarm_history SET dismissedAt = :dismissedAt, eventType = :eventType WHERE id = :id")
    suspend fun updateHistoryDismissed(id: Long, dismissedAt: Long, eventType: String)

    @Query("DELETE FROM alarm_history")
    suspend fun clearAllHistory()
}
