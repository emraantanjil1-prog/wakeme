package com.example.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ActiveRingingAlarm(
    val alarmId: String,
    val historyId: Long,
    val alarmName: String,
    val address: String,
    val soundKey: String,
    val vibrateEnabled: Boolean,
    val isSimulated: Boolean,
    val snoozeMinutes: Int,
    val startedAt: Long = System.currentTimeMillis()
)

/**
 * Manages looping native MediaPlayer alarm audio (on USAGE_ALARM) and continuous vibration
 * until the user explicitly taps STOP ALARM or SNOOZE.
 */
class AlarmPlaybackController(
    private val context: Context,
    private val soundCatalog: AlarmSoundCatalog
) {
    private val lock = Any()
    private var mediaPlayer: MediaPlayer? = null
    private var previewPlayer: MediaPlayer? = null
    private var wakeLock: PowerManager.WakeLock? = null

    private val _activeRingingAlarm = MutableStateFlow<ActiveRingingAlarm?>(null)
    val activeRingingAlarm: StateFlow<ActiveRingingAlarm?> = _activeRingingAlarm.asStateFlow()

    fun startAlarm(alarm: ActiveRingingAlarm) {
        synchronized(lock) {
            stopPreviewInternal()
            stopAudioAndVibrationInternal()
            _activeRingingAlarm.value = alarm

            acquireShortWakeLock()
            startLoopingMediaPlayer(alarm.soundKey)
            if (alarm.vibrateEnabled) {
                startVibration()
            }
        }
    }

    fun ensurePlayingIfActive(alarm: ActiveRingingAlarm) {
        synchronized(lock) {
            val current = _activeRingingAlarm.value
            if (current?.alarmId == alarm.alarmId && mediaPlayer?.isPlaying == true) {
                return
            }
            startAlarm(alarm)
        }
    }

    fun stopAlarm() {
        synchronized(lock) {
            stopAudioAndVibrationInternal()
            releaseWakeLock()
            _activeRingingAlarm.value = null
        }
    }

    fun previewSound(soundKey: String) {
        synchronized(lock) {
            stopPreviewInternal()
            val player = buildMediaPlayer(soundKey, looping = false) ?: return
            player.setOnCompletionListener {
                synchronized(lock) {
                    stopPreviewInternal()
                }
            }
            try {
                player.start()
                previewPlayer = player
            } catch (_: Exception) {
                player.release()
            }
        }
    }

    fun stopPreview() {
        synchronized(lock) {
            stopPreviewInternal()
        }
    }

    private fun startLoopingMediaPlayer(soundKey: String) {
        val player = buildMediaPlayer(soundKey, looping = true)
        if (player != null) {
            try {
                player.start()
                mediaPlayer = player
                return
            } catch (_: Exception) {
                player.release()
            }
        }

        // Guaranteed fallback to bundled radar pulse so arrival alarms never fail silently
        val fallback = buildMediaPlayerFromRaw(R.raw.alarm_pulse, looping = true)
        try {
            fallback?.start()
            mediaPlayer = fallback
        } catch (_: Exception) {
            fallback?.release()
        }
    }

    private fun buildMediaPlayer(soundKey: String, looping: Boolean): MediaPlayer? {
        val option = soundCatalog.resolveOption(soundKey)
        option.rawResId?.let { resId ->
            return buildMediaPlayerFromRaw(resId, looping)
        }
        val uriStr = option.uriString ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)?.toString()
        if (uriStr != null) {
            try {
                val player = MediaPlayer().apply {
                    setAudioAttributes(alarmAudioAttributes())
                    setDataSource(context, Uri.parse(uriStr))
                    isLooping = looping
                    prepare()
                }
                return player
            } catch (_: Exception) {
                // Fall through to bundled audio fallback
            }
        }
        return buildMediaPlayerFromRaw(R.raw.alarm_pulse, looping)
    }

    private fun buildMediaPlayerFromRaw(rawResId: Int, looping: Boolean): MediaPlayer? {
        return try {
            val afd = context.resources.openRawResourceFd(rawResId) ?: return null
            MediaPlayer().apply {
                setAudioAttributes(alarmAudioAttributes())
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                isLooping = looping
                prepare()
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun alarmAudioAttributes(): AudioAttributes =
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

    private fun startVibration() {
        val vibrator = getVibrator() ?: return
        if (!vibrator.hasVibrator()) return
        val pattern = longArrayOf(0L, 650L, 350L, 650L, 500L)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val attrs = VibrationAttributes.Builder()
                .setUsage(VibrationAttributes.USAGE_ALARM)
                .build()
            vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0), attrs)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            @Suppress("DEPRECATION")
            vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0), alarmAudioAttributes())
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(pattern, 0)
        }
    }

    private fun stopVibration() {
        try {
            getVibrator()?.cancel()
        } catch (_: Exception) {
        }
    }

    private fun getVibrator(): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private fun stopAudioAndVibrationInternal() {
        try {
            mediaPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        } catch (_: Exception) {
        } finally {
            mediaPlayer = null
        }
        stopVibration()
    }

    private fun stopPreviewInternal() {
        try {
            previewPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        } catch (_: Exception) {
        } finally {
            previewPlayer = null
        }
    }

    private fun acquireShortWakeLock() {
        try {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
            releaseWakeLock()
            wakeLock = pm.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "WhereAlarm::AlarmPlaybackWakeLock"
            ).apply {
                setReferenceCounted(false)
                acquire(2 * 60 * 1000L)
            }
        } catch (_: Exception) {
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (_: Exception) {
        } finally {
            wakeLock = null
        }
    }
}
