package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.WhereAlarmApplication
import com.example.data.local.AlarmHistoryEntity
import com.example.data.local.LocationAlarmEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Handles STOP ALARM and SNOOZE actions from the notification bar and scheduled snooze re-rings.
 */
class AlarmActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? WhereAlarmApplication ?: return
        val container = app.container
        val action = intent.action ?: return

        val alarmId = intent.getStringExtra(AlarmNotifier.EXTRA_ALARM_ID) ?: ""
        val historyId = intent.getLongExtra(AlarmNotifier.EXTRA_HISTORY_ID, -1L)
        val alarmName = intent.getStringExtra(AlarmNotifier.EXTRA_ALARM_NAME) ?: "Saved Destination"
        val address = intent.getStringExtra(AlarmNotifier.EXTRA_ALARM_ADDRESS) ?: ""
        val soundKey = intent.getStringExtra(AlarmNotifier.EXTRA_SOUND_KEY)
            ?: LocationAlarmEntity.SOUND_KEY_BUNDLED_PULSE
        val vibrate = intent.getBooleanExtra(AlarmNotifier.EXTRA_VIBRATE, true)
        val isSimulated = intent.getBooleanExtra(AlarmNotifier.EXTRA_IS_SIMULATED, false)
        val snoozeMinutes = intent.getIntExtra(AlarmNotifier.EXTRA_SNOOZE_MINUTES, 2)

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                when (action) {
                    AlarmNotifier.ACTION_STOP_ALARM -> {
                        container.alarmPlaybackController.stopAlarm()
                        container.alarmNotifier.dismissNotification()
                        container.alarmNotifier.cancelSnooze()
                        container.repository.markHistoryDismissed(
                            historyId,
                            if (isSimulated) AlarmHistoryEntity.EVENT_SIMULATED else AlarmHistoryEntity.EVENT_DISMISSED
                        )
                    }

                    AlarmNotifier.ACTION_SNOOZE_ALARM -> {
                        container.alarmPlaybackController.stopAlarm()
                        container.alarmNotifier.dismissNotification()
                        container.repository.markHistoryDismissed(
                            historyId,
                            AlarmHistoryEntity.EVENT_SNOOZED
                        )
                        val ringing = ActiveRingingAlarm(
                            alarmId = alarmId,
                            historyId = historyId,
                            alarmName = alarmName,
                            address = address,
                            soundKey = soundKey,
                            vibrateEnabled = vibrate,
                            isSimulated = isSimulated,
                            snoozeMinutes = snoozeMinutes
                        )
                        container.alarmNotifier.scheduleSnooze(ringing)
                    }

                    AlarmNotifier.ACTION_SNOOZE_FIRE -> {
                        val ringing = ActiveRingingAlarm(
                            alarmId = alarmId,
                            historyId = historyId,
                            alarmName = alarmName,
                            address = address,
                            soundKey = soundKey,
                            vibrateEnabled = vibrate,
                            isSimulated = isSimulated,
                            snoozeMinutes = snoozeMinutes
                        )
                        container.alarmNotifier.showArrivalAlarmNotification(
                            alarm = ringing,
                            playbackController = container.alarmPlaybackController
                        )
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
