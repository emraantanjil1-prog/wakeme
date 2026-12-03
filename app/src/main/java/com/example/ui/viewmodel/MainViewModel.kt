package com.example.ui.viewmodel

import android.app.Application
import android.location.Location
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.WhereAlarmApplication
import com.example.alarm.ActiveRingingAlarm
import com.example.alarm.AlarmSoundOption
import com.example.data.local.AlarmHistoryEntity
import com.example.data.local.AppPreferences
import com.example.data.local.LocationAlarmEntity
import com.example.geofence.GeofenceMonitoringState
import com.example.location.GpsReading
import com.example.location.PermissionAndSystemSnapshot
import com.example.location.PermissionHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NextDestinationInfo(
    val alarm: LocationAlarmEntity,
    val distanceMeters: Float?
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as WhereAlarmApplication).container
    private val repository = container.repository
    private val settingsStore = container.settingsDataStore
    private val geofenceCoordinator = container.geofenceCoordinator
    private val locationHelper = container.locationHelper
    private val soundCatalog = container.soundCatalog
    private val playbackController = container.alarmPlaybackController
    private val alarmNotifier = container.alarmNotifier

    val preferences: StateFlow<AppPreferences> = settingsStore.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppPreferences())

    val allAlarms: StateFlow<List<LocationAlarmEntity>> = repository.allAlarms
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allHistory: StateFlow<List<AlarmHistoryEntity>> = repository.allHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentHistory: StateFlow<List<AlarmHistoryEntity>> = repository.recentHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val monitoringState: StateFlow<GeofenceMonitoringState> = geofenceCoordinator.monitoringState

    val activeRingingAlarm: StateFlow<ActiveRingingAlarm?> = playbackController.activeRingingAlarm

    private val _systemSnapshot = MutableStateFlow(PermissionHelper.snapshot(application))
    val systemSnapshot: StateFlow<PermissionAndSystemSnapshot> = _systemSnapshot.asStateFlow()

    private val _gpsReading = MutableStateFlow<GpsReading?>(null)
    val gpsReading: StateFlow<GpsReading?> = _gpsReading.asStateFlow()

    private val _gpsError = MutableStateFlow<String?>(null)
    val gpsError: StateFlow<String?> = _gpsError.asStateFlow()

    private val _isFetchingGps = MutableStateFlow(false)
    val isFetchingGps: StateFlow<Boolean> = _isFetchingGps.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _availableSounds = MutableStateFlow<List<AlarmSoundOption>>(emptyList())
    val availableSounds: StateFlow<List<AlarmSoundOption>> = _availableSounds.asStateFlow()

    val nextDestination: StateFlow<NextDestinationInfo?> = combine(
        allAlarms,
        _gpsReading
    ) { alarms, gps ->
        val enabled = alarms.filter { it.isEnabled }
        if (enabled.isEmpty()) return@combine null
        if (gps == null) {
            NextDestinationInfo(enabled.first(), null)
        } else {
            enabled.map { alarm ->
                val result = FloatArray(1)
                Location.distanceBetween(gps.latitude, gps.longitude, alarm.latitude, alarm.longitude, result)
                NextDestinationInfo(alarm, result[0])
            }.minByOrNull { it.distanceMeters ?: Float.MAX_VALUE }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    init {
        refreshSystemSnapshot()
        loadAvailableSounds()
    }

    fun loadAvailableSounds() {
        viewModelScope.launch {
            _availableSounds.value = soundCatalog.getAvailableSounds()
        }
    }

    fun getSoundDisplayName(soundKey: String): String = soundCatalog.getDisplayName(soundKey)

    fun refreshSystemSnapshot(fetchLocationToo: Boolean = true) {
        val snap = PermissionHelper.snapshot(getApplication())
        _systemSnapshot.value = snap
        if (fetchLocationToo && (snap.hasFineLocation || snap.hasCoarseLocation) && snap.isLocationEnabled) {
            refreshGpsFix()
        }
    }

    fun refreshGpsFix() {
        viewModelScope.launch {
            _isFetchingGps.value = true
            _gpsError.value = null
            val res = locationHelper.fetchCurrentLocation()
            res.onSuccess { reading ->
                _gpsReading.value = reading
            }.onFailure { err ->
                _gpsError.value = err.message
            }
            _isFetchingGps.value = false
        }
    }

    fun resyncGeofences() {
        viewModelScope.launch {
            _systemSnapshot.value = PermissionHelper.snapshot(getApplication())
            val result = geofenceCoordinator.resyncFromDatabase()
            _statusMessage.value = result.message
        }
    }

    fun toggleAlarmEnabled(alarm: LocationAlarmEntity, enabled: Boolean) {
        viewModelScope.launch {
            repository.setAlarmEnabled(alarm.id, enabled)
            val result = geofenceCoordinator.resyncFromDatabase()
            if (!result.success && enabled) {
                _statusMessage.value = result.message
            } else if (enabled) {
                _statusMessage.value = "${alarm.name} armed (${alarm.radiusMeters.toInt()} m)."
            } else {
                _statusMessage.value = "${alarm.name} paused."
            }
        }
    }

    fun deleteAlarm(alarm: LocationAlarmEntity) {
        viewModelScope.launch {
            repository.deleteAlarm(alarm.id)
            geofenceCoordinator.resyncFromDatabase()
            _statusMessage.value = "Deleted ${alarm.name}."
        }
    }

    fun postStatusMessage(message: String) {
        _statusMessage.value = message
    }

    fun clearMessage() {
        _statusMessage.value = null
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            settingsStore.setOnboardingCompleted(true)
        }
    }

    fun updateDefaultRadius(radiusMeters: Float) {
        viewModelScope.launch {
            settingsStore.setDefaultRadiusMeters(radiusMeters)
        }
    }

    fun updateDefaultSound(soundKey: String) {
        viewModelScope.launch {
            settingsStore.setDefaultSoundKey(soundKey)
        }
    }

    fun updateDefaultVibration(enabled: Boolean) {
        viewModelScope.launch {
            settingsStore.setDefaultVibrationEnabled(enabled)
        }
    }

    fun updateSnoozeDuration(minutes: Int) {
        viewModelScope.launch {
            settingsStore.setSnoozeDurationMinutes(minutes)
        }
    }

    fun setDeveloperTestingMode(enabled: Boolean) {
        viewModelScope.launch {
            settingsStore.setDeveloperTestingMode(enabled)
        }
    }

    fun previewSound(soundKey: String) {
        playbackController.previewSound(soundKey)
    }

    fun stopSoundPreview() {
        playbackController.stopPreview()
    }

    fun triggerTestAlarm(alarm: LocationAlarmEntity? = null) {
        viewModelScope.launch {
            val prefs = preferences.first()
            val targetName = alarm?.name ?: "Sample Destination Test"
            val targetAddr = alarm?.address ?: "Manual Alarm Audio & Screen Test"
            val soundKey = alarm?.soundKey ?: prefs.defaultSoundKey
            val vibrate = alarm?.vibrateEnabled ?: prefs.defaultVibrationEnabled
            val now = System.currentTimeMillis()

            val historyId = repository.recordHistory(
                AlarmHistoryEntity(
                    alarmId = alarm?.id ?: "test-alarm",
                    alarmName = targetName,
                    address = targetAddr,
                    latitude = alarm?.latitude ?: 0.0,
                    longitude = alarm?.longitude ?: 0.0,
                    radiusMeters = alarm?.radiusMeters ?: prefs.defaultRadiusMeters,
                    triggeredAt = now,
                    eventType = AlarmHistoryEntity.EVENT_SIMULATED,
                    isSimulated = true
                )
            )

            alarmNotifier.showArrivalAlarmNotification(
                alarm = ActiveRingingAlarm(
                    alarmId = alarm?.id ?: "test-alarm",
                    historyId = historyId,
                    alarmName = targetName,
                    address = targetAddr,
                    soundKey = soundKey,
                    vibrateEnabled = vibrate,
                    isSimulated = true,
                    snoozeMinutes = prefs.snoozeDurationMinutes,
                    startedAt = now
                ),
                playbackController = playbackController
            )
        }
    }

    fun simulateGeofenceEntry(alarm: LocationAlarmEntity) {
        viewModelScope.launch {
            if (!preferences.value.developerTestingMode) {
                _statusMessage.value = "Enable Developer Testing Mode in Settings/Diagnostics first."
                return@launch
            }
            val prefs = preferences.first()
            val now = System.currentTimeMillis()
            val historyId = repository.recordHistory(
                AlarmHistoryEntity(
                    alarmId = alarm.id,
                    alarmName = alarm.name,
                    address = alarm.address,
                    latitude = alarm.latitude,
                    longitude = alarm.longitude,
                    radiusMeters = alarm.radiusMeters,
                    triggeredAt = now,
                    eventType = AlarmHistoryEntity.EVENT_SIMULATED,
                    isSimulated = true
                )
            )
            alarmNotifier.showArrivalAlarmNotification(
                alarm = ActiveRingingAlarm(
                    alarmId = alarm.id,
                    historyId = historyId,
                    alarmName = alarm.name,
                    address = alarm.address,
                    soundKey = alarm.soundKey,
                    vibrateEnabled = alarm.vibrateEnabled,
                    isSimulated = true,
                    snoozeMinutes = prefs.snoozeDurationMinutes,
                    startedAt = now
                ),
                playbackController = playbackController
            )
            _statusMessage.value = "Simulated arrival triggered for ${alarm.name}."
        }
    }

    fun sendTestNotificationOnly() {
        viewModelScope.launch {
            val prefs = preferences.first()
            val active = ActiveRingingAlarm(
                alarmId = "dev-notif-test",
                historyId = -1L,
                alarmName = "Notification Check",
                address = "Tap STOP ALARM to silence alert",
                soundKey = prefs.defaultSoundKey,
                vibrateEnabled = prefs.defaultVibrationEnabled,
                isSimulated = true,
                snoozeMinutes = prefs.snoozeDurationMinutes
            )
            alarmNotifier.showArrivalAlarmNotification(active, playbackController)
            _statusMessage.value = "Test alarm notification posted."
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
            _statusMessage.value = "Trigger history cleared."
        }
    }

    fun observeHistoryForAlarm(alarmId: String) = repository.observeHistoryForAlarm(alarmId)
}
