package com.example.alarm

import android.content.Context
import android.media.RingtoneManager
import android.net.Uri
import androidx.annotation.RawRes
import com.example.R
import com.example.data.local.LocationAlarmEntity

data class AlarmSoundOption(
    val key: String,
    val title: String,
    val category: SoundCategory,
    @RawRes val rawResId: Int? = null,
    val uriString: String? = null
)

enum class SoundCategory {
    BUNDLED,
    SYSTEM
}

class AlarmSoundCatalog(private val context: Context) {

    val bundledSounds: List<AlarmSoundOption> = listOf(
        AlarmSoundOption(
            key = LocationAlarmEntity.SOUND_KEY_BUNDLED_PULSE,
            title = "Radar Pulse (Bundled)",
            category = SoundCategory.BUNDLED,
            rawResId = R.raw.alarm_pulse
        ),
        AlarmSoundOption(
            key = LocationAlarmEntity.SOUND_KEY_BUNDLED_CHIME,
            title = "Transit Chime (Bundled)",
            category = SoundCategory.BUNDLED,
            rawResId = R.raw.alarm_chime
        ),
        AlarmSoundOption(
            key = LocationAlarmEntity.SOUND_KEY_BUNDLED_SIREN,
            title = "Beacon Siren (Bundled)",
            category = SoundCategory.BUNDLED,
            rawResId = R.raw.alarm_siren
        )
    )

    fun getAvailableSounds(): List<AlarmSoundOption> {
        val systemTones = mutableListOf(
            AlarmSoundOption(
                key = LocationAlarmEntity.SOUND_KEY_SYSTEM_DEFAULT,
                title = "System Default Alarm",
                category = SoundCategory.SYSTEM,
                uriString = safeDefaultAlarmUri()?.toString()
            )
        )

        try {
            val manager = RingtoneManager(context).apply {
                setType(RingtoneManager.TYPE_ALARM)
            }
            val cursor = manager.cursor
            var count = 0
            while (cursor != null && cursor.moveToNext() && count < 12) {
                val title = cursor.getString(RingtoneManager.TITLE_COLUMN_INDEX) ?: "System Alarm"
                val uri = manager.getRingtoneUri(cursor.position)
                if (uri != null) {
                    val uriStr = uri.toString()
                    systemTones.add(
                        AlarmSoundOption(
                            key = "uri:$uriStr",
                            title = title,
                            category = SoundCategory.SYSTEM,
                            uriString = uriStr
                        )
                    )
                    count++
                }
            }
        } catch (_: Exception) {
            // Gracefully keep bundled + default system alarm if device ringtone query is unavailable
        }

        return bundledSounds + systemTones
    }

    fun resolveOption(soundKey: String): AlarmSoundOption {
        bundledSounds.firstOrNull { it.key == soundKey }?.let { return it }

        if (soundKey == LocationAlarmEntity.SOUND_KEY_SYSTEM_DEFAULT) {
            return AlarmSoundOption(
                key = soundKey,
                title = "System Default Alarm",
                category = SoundCategory.SYSTEM,
                uriString = safeDefaultAlarmUri()?.toString()
            )
        }

        if (soundKey.startsWith("uri:")) {
            val uriStr = soundKey.removePrefix("uri:")
            val title = try {
                RingtoneManager.getRingtone(context, Uri.parse(uriStr))?.getTitle(context)
                    ?: "System Alarm Tone"
            } catch (_: Exception) {
                "System Alarm Tone"
            }
            return AlarmSoundOption(
                key = soundKey,
                title = title,
                category = SoundCategory.SYSTEM,
                uriString = uriStr
            )
        }

        return bundledSounds.first()
    }

    fun getDisplayName(soundKey: String): String = resolveOption(soundKey).title

    private fun safeDefaultAlarmUri(): Uri? {
        return try {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        } catch (_: Exception) {
            null
        }
    }
}
