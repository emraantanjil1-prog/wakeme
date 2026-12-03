package com.example.alarm

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R

/**
 * Coordinates high-importance alarm notifications, Android 14+ full-screen intent checks,
 * fallback action notifications, and scheduled snooze re-triggers.
 */
class AlarmNotifier(private val context: Context) {

    companion object {
        const val CHANNEL_ID_ALARM = "where_alarm_arrival_channel_v1"
        const val NOTIFICATION_ID_ALARM = 4091
        const val ACTION_STOP_ALARM = "com.example.alarm.ACTION_STOP_ALARM"
        const val ACTION_SNOOZE_ALARM = "com.example.alarm.ACTION_SNOOZE_ALARM"
        const val ACTION_SNOOZE_FIRE = "com.example.alarm.ACTION_SNOOZE_FIRE"

        const val EXTRA_ALARM_ID = "extra_alarm_id"
        const val EXTRA_HISTORY_ID = "extra_history_id"
        const val EXTRA_ALARM_NAME = "extra_alarm_name"
        const val EXTRA_ALARM_ADDRESS = "extra_alarm_address"
        const val EXTRA_SOUND_KEY = "extra_sound_key"
        const val EXTRA_VIBRATE = "extra_vibrate"
        const val EXTRA_IS_SIMULATED = "extra_is_simulated"
        const val EXTRA_SNOOZE_MINUTES = "extra_snooze_minutes"
    }

    fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val existing = manager.getNotificationChannel(CHANNEL_ID_ALARM)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID_ALARM,
                    context.getString(R.string.notification_channel_alarm_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.notification_channel_alarm_desc)
                    // Looping alarm audio & vibration are driven continuously by AlarmPlaybackController
                    // until the user explicitly presses STOP ALARM.
                    setSound(null, null)
                    enableVibration(false)
                    enableLights(true)
                    setBypassDnd(true)
                    lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun canPostNotifications(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun canUseFullScreenIntent(): Boolean {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            manager.canUseFullScreenIntent()
        } else {
            true
        }
    }

    fun showArrivalAlarmNotification(
        alarm: ActiveRingingAlarm,
        playbackController: AlarmPlaybackController
    ) {
        ensureNotificationChannel()

        // Start continuous looping alarm audio and vibration right away
        playbackController.startAlarm(alarm)

        val alarmActivityIntent = Intent(context, AlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putAlarmExtras(alarm)
        }

        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID_ALARM,
            alarmActivityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(context, AlarmActionReceiver::class.java).apply {
            action = ACTION_STOP_ALARM
            putAlarmExtras(alarm)
        }
        val stopPendingIntent = PendingIntent.getBroadcast(
            context,
            4092,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, AlarmActionReceiver::class.java).apply {
            action = ACTION_SNOOZE_ALARM
            putAlarmExtras(alarm)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            4093,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (alarm.isSimulated) {
            "[SIMULATED] YOU HAVE ARRIVED!"
        } else {
            context.getString(R.string.alarm_arrived_title)
        }
        val body = buildString {
            append(alarm.alarmName)
            if (alarm.address.isNotBlank()) {
                append(" • ")
                append(alarm.address)
            }
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_ID_ALARM)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullScreenPendingIntent)
            .addAction(0, context.getString(R.string.alarm_stop), stopPendingIntent)
            .addAction(0, "SNOOZE ${alarm.snoozeMinutes} MIN", snoozePendingIntent)

        val fullScreenAllowed = canUseFullScreenIntent()
        if (fullScreenAllowed) {
            builder.setFullScreenIntent(fullScreenPendingIntent, true)
        }

        if (canPostNotifications()) {
            try {
                NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_ALARM, builder.build())
            } catch (_: SecurityException) {
            }
        }

        // Also open AlarmActivity when full-screen intent is permitted (or app is in foreground)
        if (fullScreenAllowed) {
            try {
                context.startActivity(alarmActivityIntent)
            } catch (_: Exception) {
                // Notification fullScreenIntent / contentIntent handles user entry if startActivity is blocked
            }
        }
    }

    fun dismissNotification() {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID_ALARM)
    }

    fun scheduleSnooze(alarm: ActiveRingingAlarm) {
        val triggerAtMillis = System.currentTimeMillis() + (alarm.snoozeMinutes.coerceIn(1, 30) * 60_000L)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val fireIntent = Intent(context, AlarmActionReceiver::class.java).apply {
            action = ACTION_SNOOZE_FIRE
            putAlarmExtras(alarm)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            4095,
            fireIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showIntent = Intent(context, AlarmActivity::class.java).apply {
            putAlarmExtras(alarm)
        }
        val showPendingIntent = PendingIntent.getActivity(
            context,
            4096,
            showIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            alarmManager.setAlarmClock(
                AlarmManager.AlarmClockInfo(triggerAtMillis, showPendingIntent),
                pendingIntent
            )
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    fun cancelSnooze() {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val fireIntent = Intent(context, AlarmActionReceiver::class.java).apply {
            action = ACTION_SNOOZE_FIRE
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            4095,
            fireIntent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
        }
    }

    private fun Intent.putAlarmExtras(alarm: ActiveRingingAlarm) {
        putExtra(EXTRA_ALARM_ID, alarm.alarmId)
        putExtra(EXTRA_HISTORY_ID, alarm.historyId)
        putExtra(EXTRA_ALARM_NAME, alarm.alarmName)
        putExtra(EXTRA_ALARM_ADDRESS, alarm.address)
        putExtra(EXTRA_SOUND_KEY, alarm.soundKey)
        putExtra(EXTRA_VIBRATE, alarm.vibrateEnabled)
        putExtra(EXTRA_IS_SIMULATED, alarm.isSimulated)
        putExtra(EXTRA_SNOOZE_MINUTES, alarm.snoozeMinutes)
    }
}
