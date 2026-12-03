package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.WhereAlarmApplication
import com.example.alarm.AlarmSoundOption
import com.example.data.local.LocationAlarmEntity
import com.example.geofence.GeofenceSyncResult
import com.example.location.GeocodedPlace
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

data class AlarmEditorUiState(
    val alarmId: String? = null,
    val name: String = "",
    val address: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val manualLatText: String = "",
    val manualLngText: String = "",
    val radiusMeters: Float = LocationAlarmEntity.DEFAULT_RADIUS_METERS,
    val soundKey: String = LocationAlarmEntity.SOUND_KEY_BUNDLED_PULSE,
    val vibrateEnabled: Boolean = true,
    val repeatEnabled: Boolean = false,
    val useDwellTransition: Boolean = false,
    val loiteringDelaySeconds: Int = 60,
    val isEnabled: Boolean = true,
    val searchQuery: String = "",
    val searchResults: List<GeocodedPlace> = emptyList(),
    val isSearching: Boolean = false,
    val isFetchingGps: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val availableSounds: List<AlarmSoundOption> = emptyList()
)

class AlarmEditorViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as WhereAlarmApplication).container
    private val repository = container.repository
    private val settingsStore = container.settingsDataStore
    private val geofenceCoordinator = container.geofenceCoordinator
    private val locationHelper = container.locationHelper
    private val soundCatalog = container.soundCatalog
    private val playbackController = container.alarmPlaybackController

    private val _uiState = MutableStateFlow(AlarmEditorUiState())
    val uiState: StateFlow<AlarmEditorUiState> = _uiState.asStateFlow()

    private var loadedKey: String? = null

    fun initialize(alarmId: String?) {
        val key = alarmId ?: "__new__"
        if (loadedKey == key) return
        loadedKey = key

        viewModelScope.launch {
            val sounds = soundCatalog.getAvailableSounds()
            val prefs = settingsStore.preferences.first()
            val existing = if (!alarmId.isNullOrBlank()) repository.getAlarmById(alarmId) else null

            if (existing != null) {
                _uiState.value = AlarmEditorUiState(
                    alarmId = existing.id,
                    name = existing.name,
                    address = existing.address,
                    latitude = existing.latitude,
                    longitude = existing.longitude,
                    manualLatText = String.format(Locale.US, "%.6f", existing.latitude),
                    manualLngText = String.format(Locale.US, "%.6f", existing.longitude),
                    radiusMeters = existing.radiusMeters,
                    soundKey = existing.soundKey,
                    vibrateEnabled = existing.vibrateEnabled,
                    repeatEnabled = existing.repeatEnabled,
                    useDwellTransition = existing.useDwellTransition,
                    loiteringDelaySeconds = existing.loiteringDelaySeconds,
                    isEnabled = existing.isEnabled,
                    availableSounds = sounds
                )
            } else {
                _uiState.value = AlarmEditorUiState(
                    radiusMeters = prefs.defaultRadiusMeters,
                    soundKey = prefs.defaultSoundKey,
                    vibrateEnabled = prefs.defaultVibrationEnabled,
                    availableSounds = sounds
                )
            }
        }
    }

    fun resetForNew() {
        loadedKey = null
        initialize(null)
    }

    fun updateName(value: String) {
        _uiState.update { it.copy(name = value, errorMessage = null) }
    }

    fun updateAddress(value: String) {
        _uiState.update { it.copy(address = value, errorMessage = null) }
    }

    fun updateSearchQuery(value: String) {
        _uiState.update { it.copy(searchQuery = value, errorMessage = null) }
    }

    fun searchPlaces() {
        val query = _uiState.value.searchQuery
        if (query.isBlank()) {
            _uiState.update { it.copy(searchResults = emptyList(), errorMessage = "Enter a place name or address to search.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSearching = true, errorMessage = null) }
            val result = locationHelper.searchPlaces(query)
            result.onSuccess { places ->
                _uiState.update {
                    it.copy(
                        isSearching = false,
                        searchResults = places,
                        errorMessage = if (places.isEmpty()) "No matching places found. Try a broader query or tap the map." else null
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(isSearching = false, searchResults = emptyList(), errorMessage = err.message)
                }
            }
        }
    }

    fun selectPlace(place: GeocodedPlace) {
        _uiState.update { state ->
            state.copy(
                name = state.name.ifBlank { place.title },
                address = place.addressLine,
                latitude = place.latitude,
                longitude = place.longitude,
                manualLatText = String.format(Locale.US, "%.6f", place.latitude),
                manualLngText = String.format(Locale.US, "%.6f", place.longitude),
                searchResults = emptyList(),
                errorMessage = null
            )
        }
    }

    fun selectMapPoint(latitude: Double, longitude: Double) {
        _uiState.update {
            it.copy(
                latitude = latitude,
                longitude = longitude,
                manualLatText = String.format(Locale.US, "%.6f", latitude),
                manualLngText = String.format(Locale.US, "%.6f", longitude),
                errorMessage = null
            )
        }
        viewModelScope.launch {
            val resolved = locationHelper.reverseGeocode(latitude, longitude)
            _uiState.update { state ->
                state.copy(
                    address = resolved,
                    name = state.name.ifBlank { resolved.substringBefore(",").take(32) }
                )
            }
        }
    }

    fun useCurrentGpsLocation() {
        viewModelScope.launch {
            _uiState.update { it.copy(isFetchingGps = true, errorMessage = null) }
            val res = locationHelper.fetchCurrentLocation()
            res.onSuccess { reading ->
                val resolved = locationHelper.reverseGeocode(reading.latitude, reading.longitude)
                _uiState.update { state ->
                    state.copy(
                        isFetchingGps = false,
                        latitude = reading.latitude,
                        longitude = reading.longitude,
                        manualLatText = String.format(Locale.US, "%.6f", reading.latitude),
                        manualLngText = String.format(Locale.US, "%.6f", reading.longitude),
                        address = resolved,
                        name = state.name.ifBlank { "Current Location" }
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(isFetchingGps = false, errorMessage = err.message) }
            }
        }
    }

    fun updateManualCoordinates(latText: String, lngText: String) {
        val lat = latText.trim().toDoubleOrNull()
        val lng = lngText.trim().toDoubleOrNull()
        val valid = lat != null && lng != null && lat in -90.0..90.0 && lng in -180.0..180.0
        _uiState.update {
            it.copy(
                manualLatText = latText,
                manualLngText = lngText,
                latitude = if (valid) lat else it.latitude,
                longitude = if (valid) lng else it.longitude,
                errorMessage = null
            )
        }
    }

    fun applyManualCoordinatesWithReverseGeocode() {
        val state = _uiState.value
        val lat = state.manualLatText.trim().toDoubleOrNull()
        val lng = state.manualLngText.trim().toDoubleOrNull()
        if (lat == null || lng == null || lat !in -90.0..90.0 || lng !in -180.0..180.0) {
            _uiState.update { it.copy(errorMessage = "Enter valid coordinates (Lat -90..90, Lng -180..180).") }
            return
        }
        selectMapPoint(lat, lng)
    }

    fun updateRadius(radiusMeters: Float) {
        _uiState.update {
            it.copy(radiusMeters = radiusMeters.coerceIn(LocationAlarmEntity.MIN_RADIUS_METERS, 10000f))
        }
    }

    fun updateSound(soundKey: String) {
        _uiState.update { it.copy(soundKey = soundKey) }
    }

    fun previewSelectedSound() {
        playbackController.previewSound(_uiState.value.soundKey)
    }

    fun stopSoundPreview() {
        playbackController.stopPreview()
    }

    fun updateVibration(enabled: Boolean) {
        _uiState.update { it.copy(vibrateEnabled = enabled) }
    }

    fun updateRepeat(enabled: Boolean) {
        _uiState.update { it.copy(repeatEnabled = enabled) }
    }

    fun updateDwellTransition(enabled: Boolean) {
        _uiState.update { it.copy(useDwellTransition = enabled) }
    }

    fun updateLoiteringDelay(seconds: Int) {
        _uiState.update { it.copy(loiteringDelaySeconds = seconds.coerceIn(10, 600)) }
    }

    fun updateEnabled(enabled: Boolean) {
        _uiState.update { it.copy(isEnabled = enabled) }
    }

    fun saveAlarm(onComplete: (GeofenceSyncResult) -> Unit) {
        val state = _uiState.value
        val lat = state.latitude
        val lng = state.longitude
        if (lat == null || lng == null) {
            _uiState.update { it.copy(errorMessage = "Please select a destination via Search, Map Picker, Current GPS, or Manual Coordinates.") }
            return
        }
        val cleanName = state.name.trim().ifBlank {
            state.address.substringBefore(",").trim().ifBlank { "Location Alarm" }
        }
        val cleanAddress = state.address.trim().ifBlank {
            String.format(Locale.US, "%.5f, %.5f", lat, lng)
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            playbackController.stopPreview()

            val existing = state.alarmId?.let { repository.getAlarmById(it) }
            val entity = LocationAlarmEntity(
                id = state.alarmId ?: UUID.randomUUID().toString(),
                name = cleanName,
                address = cleanAddress,
                latitude = lat,
                longitude = lng,
                radiusMeters = state.radiusMeters.coerceAtLeast(LocationAlarmEntity.MIN_RADIUS_METERS),
                soundKey = state.soundKey,
                vibrateEnabled = state.vibrateEnabled,
                repeatEnabled = state.repeatEnabled,
                useDwellTransition = state.useDwellTransition,
                loiteringDelaySeconds = state.loiteringDelaySeconds,
                isEnabled = state.isEnabled,
                hasTriggered = if (state.isEnabled) false else (existing?.hasTriggered ?: false),
                lastTriggeredAt = existing?.lastTriggeredAt,
                createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )

            repository.saveAlarm(entity)
            val syncResult = geofenceCoordinator.resyncFromDatabase()
            _uiState.update { it.copy(isSaving = false) }
            onComplete(syncResult)
        }
    }

    override fun onCleared() {
        super.onCleared()
        playbackController.stopPreview()
    }
}
