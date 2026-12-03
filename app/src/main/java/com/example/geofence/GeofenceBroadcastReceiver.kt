package com.example.geofence

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.WhereAlarmApplication
import com.example.alarm.ActiveRingingAlarm
import com.example.data.local.AlarmHistoryEntity
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Receives real Google Play Services geofence transition PendingIntents even when the app is
 * closed or the device screen is locked.
 */
class GeofenceBroadcastReceiver : BroadcastReceiver() {

    companion object {
        private const val REPEAT_COOLDOWN_MS = 10 * 60 * 1000L
    }

    override fun onReceive(context: Context, intent: Intent) {
        val geofencingEvent = GeofencingEvent.fromIntent(intent) ?: return
        val app = context.applicationContext as? WhereAlarmApplication ?: return
        val container = app.container

        if (geofencingEvent.hasError()) {
            container.geofenceCoordinator.reportGeofenceBroadcastError(geofencingEvent.errorCode)
            return
        }

        val transition = geofencingEvent.geofenceTransition
        if (transition != Geofence.GEOFENCE_TRANSITION_ENTER &&
            transition != Geofence.GEOFENCE_TRANSITION_DWELL
        ) {
            return
        }

        val triggeredGeofences = geofencingEvent.triggeringGeofences.orEmpty()
        if (triggeredGeofences.isEmpty()) return

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val prefs = container.settingsDataStore.preferences.first()
                val now = System.currentTimeMillis()

                for (geofence in triggeredGeofences) {
                    val alarm = container.repository.getAlarmById(geofence.requestId) ?: continue

                    // Prevent duplicates and ignore disabled alarms
                    if (!alarm.isEnabled) continue
                    if (!alarm.repeatEnabled && alarm.hasTriggered) continue
                    if (alarm.repeatEnabled && alarm.lastTriggeredAt != null &&
                        (now - alarm.lastTriggeredAt) < REPEAT_COOLDOWN_MS
                    ) {
                        continue
                    }

                    // Mark triggered immediately in Room before launching audio/UI
                    container.repository.markAlarmTriggered(alarm.id, now)

                    // For one-time alarms, unregister this geofence immediately
                    if (!alarm.repeatEnabled) {
                        container.geofenceCoordinator.removeGeofenceById(alarm.id)
                    }

                    val historyId = container.repository.recordHistory(
                        AlarmHistoryEntity(
                            alarmId = alarm.id,
                            alarmName = alarm.name,
                            address = alarm.address,
                            latitude = alarm.latitude,
                            longitude = alarm.longitude,
                            radiusMeters = alarm.radiusMeters,
                            triggeredAt = now,
                            eventType = AlarmHistoryEntity.EVENT_ARRIVED,
                            isSimulated = false
                        )
                    )

                    val activeAlarm = ActiveRingingAlarm(
                        alarmId = alarm.id,
                        historyId = historyId,
                        alarmName = alarm.name,
                        address = alarm.address,
                        soundKey = alarm.soundKey,
                        vibrateEnabled = alarm.vibrateEnabled,
                        isSimulated = false,
                        snoozeMinutes = prefs.snoozeDurationMinutes,
                        startedAt = now
                    )

                    container.alarmNotifier.showArrivalAlarmNotification(
                        alarm = activeAlarm,
                        playbackController = container.alarmPlaybackController
                    )
                    // Trigger one arrival screen at a time cleanly if multiple geofences overlap
                    break
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
