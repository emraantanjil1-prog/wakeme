package com.example.geofence

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.local.LocationAlarmEntity
import com.example.data.repository.AlarmRepository
import com.example.location.PermissionHelper
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofenceStatusCodes
import com.google.android.gms.location.GeofencingClient
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.coroutines.resume

sealed class GeofenceMonitoringState {
    data object Idle : GeofenceMonitoringState()

    data class MonitoringActive(
        val registeredIds: Set<String>,
        val lastSyncedAt: Long = System.currentTimeMillis(),
        val limitWarning: String? = null
    ) : GeofenceMonitoringState()

    data class RegistrationError(
        val message: String,
        val errorType: GeofenceErrorType
    ) : GeofenceMonitoringState()
}

enum class GeofenceErrorType {
    LOCATION_PERMISSION_DENIED,
    BACKGROUND_LOCATION_DENIED,
    GPS_DISABLED,
    PLAY_SERVICES_UNAVAILABLE,
    GEOFENCE_LIMIT_REACHED,
    REGISTRATION_FAILED
}

data class GeofenceSyncResult(
    val success: Boolean,
    val message: String,
    val registeredCount: Int = 0
)

/**
 * Coordinates real Google Play Services GeofencingClient registration and removal.
 * Never reports MonitoringActive unless addGeofences() explicitly succeeds.
 */
class GeofenceCoordinator(
    private val context: Context,
    private val repository: AlarmRepository
) {
    companion object {
        const val MAX_GEOFENCES_PER_APP = 100
        const val WARNING_THRESHOLD = 90
        private const val REQUEST_CODE_GEOFENCE = 3011
    }

    private val geofencingClient: GeofencingClient = LocationServices.getGeofencingClient(context)
    private val syncMutex = Mutex()

    private val _monitoringState = MutableStateFlow<GeofenceMonitoringState>(GeofenceMonitoringState.Idle)
    val monitoringState: StateFlow<GeofenceMonitoringState> = _monitoringState.asStateFlow()

    private val geofencePendingIntent: PendingIntent by lazy {
        val intent = Intent(context, GeofenceBroadcastReceiver::class.java)
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        PendingIntent.getBroadcast(context, REQUEST_CODE_GEOFENCE, intent, flags)
    }

    suspend fun resyncFromDatabase(): GeofenceSyncResult {
        val enabled = repository.getEnabledAlarmsOnce()
        return syncGeofences(enabled)
    }

    @SuppressLint("MissingPermission")
    suspend fun syncGeofences(enabledAlarms: List<LocationAlarmEntity>): GeofenceSyncResult =
        syncMutex.withLock {
            // Remove existing registered geofences first to guarantee clean 1:1 alignment with DB
            awaitRemoveAllGeofences()

            if (enabledAlarms.isEmpty()) {
                _monitoringState.value = GeofenceMonitoringState.Idle
                return@withLock GeofenceSyncResult(
                    success = true,
                    message = "No active alarms armed.",
                    registeredCount = 0
                )
            }

            val snapshot = PermissionHelper.snapshot(context)
            if (!snapshot.hasFineLocation) {
                val msg = "Precise location permission is required to register geofence alarms."
                _monitoringState.value = GeofenceMonitoringState.RegistrationError(
                    message = msg,
                    errorType = GeofenceErrorType.LOCATION_PERMISSION_DENIED
                )
                return@withLock GeofenceSyncResult(false, msg)
            }

            if (!snapshot.hasBackgroundLocation) {
                val msg = "Background location (\"Allow all the time\") is denied. Reliable background arrival alerts are unavailable until enabled in Settings."
                _monitoringState.value = GeofenceMonitoringState.RegistrationError(
                    message = msg,
                    errorType = GeofenceErrorType.BACKGROUND_LOCATION_DENIED
                )
                return@withLock GeofenceSyncResult(false, msg)
            }

            if (!snapshot.isLocationEnabled) {
                val msg = "Device GPS / Location Services are disabled. Turn on Location to arm geofences."
                _monitoringState.value = GeofenceMonitoringState.RegistrationError(
                    message = msg,
                    errorType = GeofenceErrorType.GPS_DISABLED
                )
                return@withLock GeofenceSyncResult(false, msg)
            }

            if (!snapshot.isPlayServicesAvailable) {
                val msg = "Google Play Services unavailable (${snapshot.playServicesStatusMessage}). Geofencing cannot start."
                _monitoringState.value = GeofenceMonitoringState.RegistrationError(
                    message = msg,
                    errorType = GeofenceErrorType.PLAY_SERVICES_UNAVAILABLE
                )
                return@withLock GeofenceSyncResult(false, msg)
            }

            val alarmsToRegister = if (enabledAlarms.size > MAX_GEOFENCES_PER_APP) {
                enabledAlarms.take(MAX_GEOFENCES_PER_APP)
            } else {
                enabledAlarms
            }

            val limitWarning = when {
                enabledAlarms.size > MAX_GEOFENCES_PER_APP ->
                    "Google Play Services allows up to $MAX_GEOFENCES_PER_APP active geofences per app. Only the first $MAX_GEOFENCES_PER_APP alarms were registered."
                enabledAlarms.size >= WARNING_THRESHOLD ->
                    "Approaching Google Play Services geofence limit (${enabledAlarms.size}/$MAX_GEOFENCES_PER_APP active)."
                else -> null
            }

            // Group or register all geofences; if any alarm requests DWELL, include INITIAL_TRIGGER_DWELL
            val geofences = alarmsToRegister.map { alarm ->
                val transitionTypes = if (alarm.useDwellTransition) {
                    Geofence.GEOFENCE_TRANSITION_DWELL
                } else {
                    Geofence.GEOFENCE_TRANSITION_ENTER
                }
                Geofence.Builder()
                    .setRequestId(alarm.id)
                    .setCircularRegion(
                        alarm.latitude,
                        alarm.longitude,
                        alarm.radiusMeters.coerceAtLeast(LocationAlarmEntity.MIN_RADIUS_METERS)
                    )
                    .setExpirationDuration(Geofence.NEVER_EXPIRE)
                    .setTransitionTypes(transitionTypes)
                    .apply {
                        if (alarm.useDwellTransition) {
                            setLoiteringDelay(alarm.loiteringDelaySeconds.coerceAtLeast(10) * 1000)
                        }
                    }
                    .build()
            }

            val hasDwell = alarmsToRegister.any { it.useDwellTransition }
            val hasEnter = alarmsToRegister.any { !it.useDwellTransition }
            val initialTrigger = when {
                hasEnter && hasDwell ->
                    GeofencingRequest.INITIAL_TRIGGER_ENTER or GeofencingRequest.INITIAL_TRIGGER_DWELL
                hasDwell -> GeofencingRequest.INITIAL_TRIGGER_DWELL
                else -> GeofencingRequest.INITIAL_TRIGGER_ENTER
            }

            val request = GeofencingRequest.Builder()
                .setInitialTrigger(initialTrigger)
                .addGeofences(geofences)
                .build()

            val registrationError = awaitAddGeofences(request)
            if (registrationError == null) {
                val registeredIds = alarmsToRegister.map { it.id }.toSet()
                _monitoringState.value = GeofenceMonitoringState.MonitoringActive(
                    registeredIds = registeredIds,
                    lastSyncedAt = System.currentTimeMillis(),
                    limitWarning = limitWarning
                )
                return@withLock GeofenceSyncResult(
                    success = true,
                    message = limitWarning ?: "${registeredIds.size} geofence(s) actively monitored by Play Services.",
                    registeredCount = registeredIds.size
                )
            } else {
                val (type, humanMsg) = mapGeofenceException(registrationError)
                _monitoringState.value = GeofenceMonitoringState.RegistrationError(
                    message = humanMsg,
                    errorType = type
                )
                return@withLock GeofenceSyncResult(false, humanMsg)
            }
        }

    suspend fun removeGeofenceById(requestId: String) {
        awaitRemoveGeofenceIds(listOf(requestId))
        val current = _monitoringState.value
        if (current is GeofenceMonitoringState.MonitoringActive) {
            val remaining = current.registeredIds - requestId
            _monitoringState.value = if (remaining.isEmpty()) {
                GeofenceMonitoringState.Idle
            } else {
                current.copy(registeredIds = remaining, lastSyncedAt = System.currentTimeMillis())
            }
        }
    }

    fun reportGeofenceBroadcastError(errorCode: Int) {
        val message = when (errorCode) {
            GeofenceStatusCodes.GEOFENCE_NOT_AVAILABLE ->
                "Geofence service became unavailable (GPS/Network Location disabled). Re-enable Location & Wi-Fi scanning."
            GeofenceStatusCodes.GEOFENCE_TOO_MANY_GEOFENCES ->
                "Too many geofences registered (limit $MAX_GEOFENCES_PER_APP)."
            GeofenceStatusCodes.GEOFENCE_INSUFFICIENT_LOCATION_PERMISSION ->
                "Location permission revoked; geofencing stopped."
            else ->
                "Geofence monitoring error (code $errorCode)."
        }
        _monitoringState.value = GeofenceMonitoringState.RegistrationError(
            message = message,
            errorType = GeofenceErrorType.REGISTRATION_FAILED
        )
    }

    @SuppressLint("MissingPermission")
    private suspend fun awaitAddGeofences(request: GeofencingRequest): Exception? =
        suspendCancellableCoroutine { cont ->
            try {
                geofencingClient.addGeofences(request, geofencePendingIntent)
                    .addOnSuccessListener {
                        if (cont.isActive) cont.resume(null)
                    }
                    .addOnFailureListener { ex ->
                        if (cont.isActive) cont.resume(ex)
                    }
            } catch (ex: SecurityException) {
                if (cont.isActive) cont.resume(ex)
            } catch (ex: Exception) {
                if (cont.isActive) cont.resume(ex)
            }
        }

    private suspend fun awaitRemoveAllGeofences() {
        suspendCancellableCoroutine<Unit> { cont ->
            try {
                geofencingClient.removeGeofences(geofencePendingIntent)
                    .addOnCompleteListener {
                        if (cont.isActive) cont.resume(Unit)
                    }
            } catch (_: Exception) {
                if (cont.isActive) cont.resume(Unit)
            }
        }
    }

    private suspend fun awaitRemoveGeofenceIds(ids: List<String>) {
        if (ids.isEmpty()) return
        suspendCancellableCoroutine<Unit> { cont ->
            try {
                geofencingClient.removeGeofences(ids)
                    .addOnCompleteListener {
                        if (cont.isActive) cont.resume(Unit)
                    }
            } catch (_: Exception) {
                if (cont.isActive) cont.resume(Unit)
            }
        }
    }

    private fun mapGeofenceException(ex: Exception): Pair<GeofenceErrorType, String> {
        if (ex is SecurityException) {
            return GeofenceErrorType.BACKGROUND_LOCATION_DENIED to
                "Missing required location permissions. Grant \"Allow all the time\" in Settings."
        }
        if (ex is ApiException) {
            return when (ex.statusCode) {
                GeofenceStatusCodes.GEOFENCE_NOT_AVAILABLE ->
                    GeofenceErrorType.GPS_DISABLED to
                        "Geofence service unavailable. Enable Device Location & Wi-Fi/Network scanning."
                GeofenceStatusCodes.GEOFENCE_TOO_MANY_GEOFENCES ->
                    GeofenceErrorType.GEOFENCE_LIMIT_REACHED to
                        "Maximum $MAX_GEOFENCES_PER_APP geofences limit reached."
                GeofenceStatusCodes.GEOFENCE_INSUFFICIENT_LOCATION_PERMISSION ->
                    GeofenceErrorType.BACKGROUND_LOCATION_DENIED to
                        "Insufficient location permission for background geofencing."
                GeofenceStatusCodes.GEOFENCE_REQUEST_TOO_FREQUENT ->
                    GeofenceErrorType.REGISTRATION_FAILED to
                        "Geofence requests are temporarily rate-limited by Google Play Services. Retry shortly."
                else ->
                    GeofenceErrorType.REGISTRATION_FAILED to
                        "Geofence registration failed (Play Services code ${ex.statusCode})."
            }
        }
        return GeofenceErrorType.REGISTRATION_FAILED to
            (ex.message ?: "Failed to register geofence with Google Play Services.")
    }
}
