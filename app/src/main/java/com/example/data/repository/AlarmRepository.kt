package com.example.data.repository

import com.example.data.local.AlarmHistoryDao
import com.example.data.local.AlarmHistoryEntity
import com.example.data.local.LocationAlarmDao
import com.example.data.local.LocationAlarmEntity
import kotlinx.coroutines.flow.Flow

class AlarmRepository(
    private val alarmDao: LocationAlarmDao,
    private val historyDao: AlarmHistoryDao
) {
    val allAlarms: Flow<List<LocationAlarmEntity>> = alarmDao.observeAllAlarms()
    val enabledAlarms: Flow<List<LocationAlarmEntity>> = alarmDao.observeEnabledAlarms()
    val allHistory: Flow<List<AlarmHistoryEntity>> = historyDao.observeAllHistory()
    val recentHistory: Flow<List<AlarmHistoryEntity>> = historyDao.observeRecentHistory(limit = 5)

    fun observeHistoryForAlarm(alarmId: String): Flow<List<AlarmHistoryEntity>> =
        historyDao.observeHistoryForAlarm(alarmId)

    suspend fun getAllAlarmsOnce(): List<LocationAlarmEntity> = alarmDao.getAllAlarms()

    suspend fun getEnabledAlarmsOnce(): List<LocationAlarmEntity> = alarmDao.getEnabledAlarms()

    suspend fun getAlarmById(id: String): LocationAlarmEntity? = alarmDao.getAlarmById(id)

    suspend fun saveAlarm(alarm: LocationAlarmEntity) {
        alarmDao.upsertAlarm(
            alarm.copy(
                radiusMeters = alarm.radiusMeters.coerceAtLeast(LocationAlarmEntity.MIN_RADIUS_METERS),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteAlarm(id: String) {
        alarmDao.deleteAlarmById(id)
    }

    suspend fun setAlarmEnabled(id: String, enabled: Boolean) {
        alarmDao.setAlarmEnabled(id, enabled, System.currentTimeMillis())
    }

    suspend fun markAlarmTriggered(id: String, triggeredAt: Long = System.currentTimeMillis()) {
        alarmDao.markTriggered(id, triggeredAt)
    }

    suspend fun resetAlarmTriggered(id: String) {
        alarmDao.resetTriggered(id, System.currentTimeMillis())
    }

    suspend fun recordHistory(entry: AlarmHistoryEntity): Long = historyDao.insertHistory(entry)

    suspend fun markHistoryDismissed(historyId: Long, eventType: String) {
        if (historyId > 0L) {
            historyDao.updateHistoryDismissed(
                id = historyId,
                dismissedAt = System.currentTimeMillis(),
                eventType = eventType
            )
        }
    }

    suspend fun clearHistory() {
        historyDao.clearAllHistory()
    }
}
