package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.AppPreferences
import com.example.data.local.LocationAlarmEntity
import com.example.geofence.GeofenceMonitoringState
import com.example.location.GpsReading
import com.example.location.PermissionAndSystemSnapshot
import com.example.location.PermissionHelper
import com.example.ui.components.StatusPill
import com.example.ui.components.formatRadius
import com.example.ui.theme.AlarmOrange
import com.example.ui.theme.AlarmOrangeBright
import com.example.ui.theme.AlarmOrangeContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralError
import com.example.ui.theme.CoralErrorContainer
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.MintEmeraldContainer
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyCanvas
import com.example.ui.theme.NavyElevated
import com.example.ui.theme.NavySurface
import com.example.ui.theme.TextMuted
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiagnosticsScreen(
    alarms: List<LocationAlarmEntity>,
    preferences: AppPreferences,
    monitoringState: GeofenceMonitoringState,
    systemSnapshot: PermissionAndSystemSnapshot,
    gpsReading: GpsReading?,
    gpsError: String?,
    isFetchingGps: Boolean,
    onBack: () -> Unit,
    onRefreshGps: () -> Unit,
    onResyncGeofences: () -> Unit,
    onToggleDeveloperTesting: (Boolean) -> Unit,
    onTestAudioOnly: () -> Unit,
    onTestNotificationOnly: () -> Unit,
    onSimulateGeofenceArrival: (LocationAlarmEntity) -> Unit
) {
    val context = LocalContext.current

    Scaffold(
        containerColor = NavyCanvas,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("App Diagnostics & Testing") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = NavyCanvas,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Live GPS Telemetry
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = NavySurface,
                        border = BorderStroke(1.dp, NavyBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "LIVE GPS TELEMETRY",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AlarmOrangeBright
                                )
                                IconButton(
                                    onClick = onRefreshGps,
                                    modifier = Modifier.testTag("diag_refresh_gps_btn")
                                ) {
                                    if (isFetchingGps) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.width(18.dp).height(18.dp),
                                            strokeWidth = 2.dp,
                                            color = AlarmOrange
                                        )
                                    } else {
                                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh GPS", tint = Color.White)
                                    }
                                }
                            }

                            if (gpsReading != null) {
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "LAT: %.6f\nLNG: %.6f\nACCURACY: ±%.1f m\nPROVIDER: %s",
                                        gpsReading.latitude,
                                        gpsReading.longitude,
                                        gpsReading.accuracyMeters,
                                        gpsReading.provider
                                    ),
                                    style = MonoMetricStyle,
                                    color = Color.White
                                )
                            } else {
                                Text(
                                    text = gpsError ?: "No GPS fix acquired yet. Tap refresh to query FusedLocationProviderClient.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (gpsError != null) CoralError else TextMuted
                                )
                            }
                        }
                    }
                }

                // System & Play Services Status
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = NavySurface,
                        border = BorderStroke(1.dp, NavyBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "SYSTEM & PERMISSIONS CHECKLIST",
                                style = MaterialTheme.typography.labelSmall,
                                color = AlarmOrangeBright
                            )
                            DiagnosticRow("Google Play Services", systemSnapshot.isPlayServicesAvailable, systemSnapshot.playServicesStatusMessage)
                            DiagnosticRow("Device GPS / Location", systemSnapshot.isLocationEnabled, if (systemSnapshot.isLocationEnabled) "Enabled" else "Off")
                            DiagnosticRow("Fine Location", systemSnapshot.hasFineLocation, if (systemSnapshot.hasFineLocation) "Granted" else "Denied")
                            DiagnosticRow("Background Location", systemSnapshot.hasBackgroundLocation, if (systemSnapshot.hasBackgroundLocation) "Allow all the time" else "Denied")
                            DiagnosticRow("Notifications", systemSnapshot.hasNotificationPermission, if (systemSnapshot.hasNotificationPermission) "Granted" else "Denied")
                            DiagnosticRow("Full-Screen Alarm Intent", systemSnapshot.canUseFullScreenIntent, if (systemSnapshot.canUseFullScreenIntent) "Allowed" else "Fallback Only")
                            DiagnosticRow("Battery Optimization", systemSnapshot.isIgnoringBatteryOptimizations, if (systemSnapshot.isIgnoringBatteryOptimizations) "Unrestricted" else "Optimized")

                            if (!systemSnapshot.isLocationEnabled) {
                                OutlinedButton(
                                    onClick = { context.startActivity(PermissionHelper.openLocationSettingsIntent()) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Enable Device Location", color = Color.White)
                                }
                            }
                        }
                    }
                }

                // Registered Geofence Status
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = NavySurface,
                        border = BorderStroke(1.dp, NavyBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "GEOFENCING CLIENT STATUS",
                                style = MaterialTheme.typography.labelSmall,
                                color = AlarmOrangeBright
                            )
                            when (monitoringState) {
                                is GeofenceMonitoringState.MonitoringActive -> {
                                    StatusPill(
                                        label = "REGISTERED (${monitoringState.registeredIds.size})",
                                        color = MintEmerald,
                                        containerColor = MintEmeraldContainer
                                    )
                                    monitoringState.registeredIds.forEach { id ->
                                        val match = alarms.firstOrNull { it.id == id }
                                        Text(
                                            text = "• ${match?.name ?: id} (${formatRadius(match?.radiusMeters ?: 0f)})",
                                            style = MonoMetricStyle,
                                            color = Color.White
                                        )
                                    }
                                }
                                is GeofenceMonitoringState.RegistrationError -> {
                                    StatusPill("ERROR: ${monitoringState.errorType.name}", CoralError, CoralErrorContainer)
                                    Text(
                                        text = monitoringState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CoralError
                                    )
                                }
                                GeofenceMonitoringState.Idle -> {
                                    StatusPill("IDLE (0 REGISTERED)", TextMuted, NavyElevated)
                                }
                            }
                            OutlinedButton(
                                onClick = onResyncGeofences,
                                modifier = Modifier.fillMaxWidth().testTag("diag_resync_geofences_btn")
                            ) {
                                Icon(Icons.Filled.GpsFixed, contentDescription = null, tint = AlarmOrangeBright)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Re-sync Geofences with Play Services", color = Color.White)
                            }
                        }
                    }
                }

                // Isolated Developer Testing Mode
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = NavySurface,
                        border = BorderStroke(1.dp, if (preferences.developerTestingMode) AmberWarning else NavyBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Filled.BugReport, contentDescription = null, tint = AmberWarning)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text("Developer Testing Mode", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                        Text(
                                            text = "Isolated simulation tools — never active in normal GPS monitoring",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextMuted
                                        )
                                    }
                                }
                                Switch(
                                    checked = preferences.developerTestingMode,
                                    onCheckedChange = onToggleDeveloperTesting,
                                    modifier = Modifier.testTag("dev_testing_mode_switch"),
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = AmberWarning
                                    )
                                )
                            }

                            if (preferences.developerTestingMode) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = AlarmOrangeContainer
                                ) {
                                    Text(
                                        text = "SIMULATION ISOLATION ACTIVE: Simulated arrivals are tagged [SIMULATED] in notifications, AlarmActivity, and History.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AmberWarning,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = onTestAudioOnly,
                                        modifier = Modifier.weight(1f).testTag("dev_test_audio_btn")
                                    ) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = AlarmOrangeBright)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Test Audio", color = Color.White)
                                    }
                                    OutlinedButton(
                                        onClick = onTestNotificationOnly,
                                        modifier = Modifier.weight(1f).testTag("dev_test_notif_btn")
                                    ) {
                                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = AlarmOrangeBright)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Test Notif", color = Color.White)
                                    }
                                }

                                if (alarms.isNotEmpty()) {
                                    Text(
                                        text = "Simulate Geofence Entry:",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White
                                    )
                                    alarms.forEach { alarm ->
                                        Button(
                                            onClick = { onSimulateGeofenceArrival(alarm) },
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = NavyElevated,
                                                contentColor = AmberWarning
                                            ),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Text("Simulate Arrival: ${alarm.name}")
                                        }
                                    }
                                } else {
                                    Text(
                                        text = "Create an alarm first to simulate its geofence entry.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagnosticRow(label: String, ok: Boolean, detail: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = Color.White)
        StatusPill(
            label = detail,
            color = if (ok) MintEmerald else CoralError,
            containerColor = if (ok) MintEmeraldContainer else CoralErrorContainer
        )
    }
}
