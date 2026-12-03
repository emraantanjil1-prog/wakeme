package com.example.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.Locale
import kotlin.coroutines.resume

data class GpsReading(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val provider: String,
    val timestampMillis: Long
)

data class GeocodedPlace(
    val title: String,
    val addressLine: String,
    val latitude: Double,
    val longitude: Double
)

class LocationHelper(private val context: Context) {

    private val fusedClient = LocationServices.getFusedLocationProviderClient(context)

    fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentLocation(): Result<GpsReading> {
        val perms = PermissionHelper.snapshot(context)
        if (!perms.hasFineLocation && !perms.hasCoarseLocation) {
            return Result.failure(IllegalStateException("Location permission is not granted."))
        }
        if (!perms.isLocationEnabled) {
            return Result.failure(IllegalStateException("GPS / Device Location is turned off. Please enable Location in Settings."))
        }
        if (!perms.isPlayServicesAvailable) {
            return Result.failure(IllegalStateException("Google Play Services unavailable: ${perms.playServicesStatusMessage}"))
        }

        val current = awaitCurrentLocation()
        if (current != null) {
            return Result.success(current.toReading())
        }

        val last = awaitLastLocation()
        if (last != null) {
            return Result.success(last.toReading())
        }

        return Result.failure(
            IllegalStateException("Unable to acquire GPS fix right now. Step near a window or check GPS signal.")
        )
    }

    @SuppressLint("MissingPermission")
    private suspend fun awaitCurrentLocation(): Location? =
        suspendCancellableCoroutine { cont ->
            val cts = CancellationTokenSource()
            cont.invokeOnCancellation { cts.cancel() }
            try {
                fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
                    .addOnSuccessListener { loc ->
                        if (cont.isActive) cont.resume(loc)
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
            } catch (_: SecurityException) {
                if (cont.isActive) cont.resume(null)
            }
        }

    @SuppressLint("MissingPermission")
    private suspend fun awaitLastLocation(): Location? =
        suspendCancellableCoroutine { cont ->
            try {
                fusedClient.lastLocation
                    .addOnSuccessListener { loc ->
                        if (cont.isActive) cont.resume(loc)
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
            } catch (_: SecurityException) {
                if (cont.isActive) cont.resume(null)
            }
        }

    suspend fun searchPlaces(query: String): Result<List<GeocodedPlace>> {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return Result.success(emptyList())
        if (!Geocoder.isPresent()) {
            return Result.failure(IllegalStateException("Geocoder service is unavailable on this device. Use map tap or coordinates."))
        }
        if (!isNetworkAvailable()) {
            return Result.failure(IllegalStateException("Internet unavailable. Connect to search addresses or pick directly on the map / enter coordinates."))
        }

        return withContext(Dispatchers.IO) {
            try {
                val geocoder = Geocoder(context, Locale.getDefault())
                val addresses = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    suspendCancellableCoroutine { cont ->
                        geocoder.getFromLocationName(trimmed, 6) { list ->
                            if (cont.isActive) cont.resume(list)
                        }
                    }
                } else {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocationName(trimmed, 6) ?: emptyList()
                }
                val places = addresses.mapNotNull { it.toGeocodedPlace() }
                Result.success(places)
            } catch (io: IOException) {
                Result.failure(IllegalStateException("Address lookup failed (network timeout or unavailable). Use map tap or manual coordinates."))
            } catch (e: Exception) {
                Result.failure(IllegalStateException(e.message ?: "Unable to search address."))
            }
        }
    }

    suspend fun reverseGeocode(latitude: Double, longitude: Double): String {
        if (!Geocoder.isPresent() || !isNetworkAvailable()) {
            return String.format(Locale.US, "%.5f, %.5f", latitude, longitude)
        }
        return withContext(Dispatchers.IO) {
            try {
                val geocoder = Geocoder(context, Locale.getDefault())
                val addresses = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    suspendCancellableCoroutine { cont ->
                        geocoder.getFromLocation(latitude, longitude, 1) { list ->
                            if (cont.isActive) cont.resume(list)
                        }
                    }
                } else {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocation(latitude, longitude, 1) ?: emptyList()
                }
                addresses.firstOrNull()?.toReadableAddress()
                    ?: String.format(Locale.US, "%.5f, %.5f", latitude, longitude)
            } catch (_: Exception) {
                String.format(Locale.US, "%.5f, %.5f", latitude, longitude)
            }
        }
    }

    private fun Location.toReading(): GpsReading = GpsReading(
        latitude = latitude,
        longitude = longitude,
        accuracyMeters = accuracy,
        provider = provider ?: "fused",
        timestampMillis = time
    )

    private fun Address.toGeocodedPlace(): GeocodedPlace? {
        if (!hasLatitude() || !hasLongitude()) return null
        val fullAddress = toReadableAddress()
        val shortTitle = featureName?.takeIf { it.isNotBlank() && it != fullAddress }
            ?: locality
            ?: subAdminArea
            ?: fullAddress.substringBefore(",")
        return GeocodedPlace(
            title = shortTitle,
            addressLine = fullAddress,
            latitude = latitude,
            longitude = longitude
        )
    }

    private fun Address.toReadableAddress(): String {
        val line0 = getAddressLine(0)
        if (!line0.isNullOrBlank()) return line0
        return listOfNotNull(featureName, thoroughfare, subLocality, locality, adminArea, countryName)
            .distinct()
            .joinToString(", ")
            .ifBlank { String.format(Locale.US, "%.5f, %.5f", latitude, longitude) }
    }
}
