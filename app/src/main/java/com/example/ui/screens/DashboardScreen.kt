package com.example.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.alarm.ActiveRingingAlarm
import com.example.data.local.AlarmHistoryEntity
import com.example.data.local.AppPreferences
import com.example.data.local.LocationAlarmEntity
import com.example.geofence.GeofenceMonitoringState
import com.example.location.GpsReading
import com.example.location.PermissionAndSystemSnapshot
import com.example.location.PermissionHelper
import com.example.ui.components.ActiveRingingBanner
import com.example.ui.components.StatusPill
import com.example.ui.components.formatDistance
import com.example.ui.components.formatRadius
import com.example.ui.components.formatTimestamp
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
import com.example.ui.theme.TextSubtle
import com.example.ui.viewmodel.NextDestinationInfo

@Composable
fun DashboardScreen(
    alarms: List<LocationAlarmEntity>,
    recentHistory: List<AlarmHistoryEntity>,
    preferences: AppPreferences,
    monitoringState: GeofenceMonitoringState,
    systemSnapshot: PermissionAndSystemSnapshot,
    gpsReading: GpsReading?,
    nextDestination: NextDestinationInfo?,
    activeRingingAlarm: ActiveRingingAlarm?,
    soundNameProvider: (String) -> String,
    onCreateAlarmClick: () -> Unit,
    onEditAlarmClick: (String) -> Unit,
    onToggleAlarm: (LocationAlarmEntity, Boolean) -> Unit,
    onTestAlarm: (LocationAlarmEntity?) -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenSavedAlarms: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenActiveAlarm: () -> Unit,
    onRefreshGpsAndSync: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activeAlarms = alarms.filter { it.isEnabled }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NavyCanvas),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.brand_header),
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = stringResource(R.string.brand_tagline),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )
                    }
                    Row {
                        IconButton(
                            onClick = onOpenDiagnostics,
                            modifier = Modifier.testTag("dashboard_diagnostics_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Build,
                                contentDescription = "App Diagnostics",
                                tint = TextMuted
                            )
                        }
                        IconButton(
                            onClick = onOpenHistory,
                            modifier = Modifier.testTag("dashboard_history_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = "Alarm History",
                                tint = TextMuted
                            )
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("dashboard_settings_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = "Settings",
                                tint = TextMuted
                            )
                        }
                    }
                }
            }

            if (activeRingingAlarm != null) {
                item {
                    ActiveRingingBanner(
                        alarmName = activeRingingAlarm.alarmName,
                        onOpenAlarm = onOpenActiveAlarm
                    )
                }
            }

            // Permission / GPS Warning Banner if needed
            if (!systemSnapshot.hasRequiredGeofencePermissions || !systemSnapshot.isLocationEnabled || !systemSnapshot.hasNotificationPermission) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = CoralErrorContainer,
                        border = BorderStroke(1.dp, CoralError)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Warning, contentDescription = null, tint = CoralError)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = when {
                                        !systemSnapshot.isLocationEnabled -> "GPS / Location Services Disabled"
                                        !systemSnapshot.hasFineLocation -> "Location Permission Required"
                                        !systemSnapshot.hasBackgroundLocation -> "Background Location Needed"
                                        else -> "Notification Permission Needed"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = when {
                                    !systemSnapshot.isLocationEnabled ->
                                        "Turn on device Location so Google Play Services can trigger geofences."
                                    !systemSnapshot.hasBackgroundLocation ->
                                        "Reliable background arrival alerts require \"Allow all the time\" location access."
                                    else ->
                                        "Complete permission setup so alarms can ring and notify reliably."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        if (!systemSnapshot.isLocationEnabled) {
                                            context.startActivity(PermissionHelper.openLocationSettingsIntent())
                                        } else {
                                            onOpenPermissions()
                                        }
                                    },
                                    modifier = Modifier.testTag("dashboard_fix_permissions_btn")
                                ) {
                                    Text(
                                        text = if (!systemSnapshot.isLocationEnabled) "Enable GPS" else "Fix Permissions",
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Main Hero Status Card
            item {
                DashboardHeroCard(
                    activeCount = activeAlarms.size,
                    monitoringState = monitoringState,
                    systemSnapshot = systemSnapshot,
                    gpsReading = gpsReading,
                    nextDestination = nextDestination,
                    onRefreshClick = onRefreshGpsAndSync
                )
            }

            // Primary CTA Button
            item {
                Button(
                    onClick = onCreateAlarmClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .testTag("create_location_alarm_button"),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AlarmOrange,
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.AddLocationAlt,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.cta_create_alarm),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }

            // My Active Alarms section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "My active alarms",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    if (alarms.isNotEmpty()) {
                        Text(
                            text = "See all (${alarms.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = AlarmOrangeBright,
                            modifier = Modifier
                                .clickable(onClick = onOpenSavedAlarms)
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .testTag("dashboard_see_all_alarms")
                        )
                    }
                }
            }

            if (activeAlarms.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = NavySurface,
                        border = BorderStroke(1.dp, NavyBorder.copy(alpha = 0.6f))
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = AlarmOrangeBright,
                                modifier = Modifier.size(34.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "No armed location alarms",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (alarms.isEmpty()) {
                                    "Tap CREATE LOCATION ALARM to set a geofence around your stop."
                                } else {
                                    "You have ${alarms.size} saved alarm(s) paused. Enable one or create a new alarm."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                    }
                }
            } else {
                items(activeAlarms.take(4), key = { it.id }) { alarm ->
                    DashboardAlarmCard(
                        alarm = alarm,
                        onToggle = { enabled -> onToggleAlarm(alarm, enabled) },
                        onClick = { onEditAlarmClick(alarm.id) },
                        onTest = { onTestAlarm(alarm) }
                    )
                }
            }

            // Recent Triggered Alarms
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent triggered alarms",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    if (recentHistory.isNotEmpty()) {
                        Text(
                            text = "History",
                            style = MaterialTheme.typography.labelLarge,
                            color = AlarmOrangeBright,
                            modifier = Modifier
                                .clickable(onClick = onOpenHistory)
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            if (recentHistory.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = NavySurface
                    ) {
                        Text(
                            text = "No arrivals logged yet. Real GPS triggers and developer tests will appear here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(recentHistory.take(3), key = { it.id }) { entry ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = NavySurface,
                        border = BorderStroke(1.dp, NavyBorder.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = entry.alarmName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (entry.isSimulated) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        StatusPill(
                                            label = "SIMULATED",
                                            color = AmberWarning,
                                            containerColor = AlarmOrangeContainer
                                        )
                                    }
                                }
                                Text(
                                    text = "${entry.eventType} • ${formatTimestamp(entry.triggeredAt)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                            }
                            Text(
                                text = formatRadius(entry.radiusMeters),
                                style = MonoMetricStyle,
                                color = AlarmOrangeBright
                            )
                        }
                    }
                }
            }

            // Quick Settings Strip
            item {
                Text(
                    text = "Quick settings",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenSettings)
                        .testTag("dashboard_quick_settings_card"),
                    shape = RoundedCornerShape(20.dp),
                    color = NavySurface,
                    border = BorderStroke(1.dp, NavyBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            QuickSettingItem(
                                icon = Icons.Filled.GpsFixed,
                                label = "Default Radius",
                                value = formatRadius(preferences.defaultRadiusMeters)
                            )
                            QuickSettingItem(
                                icon = Icons.Filled.Notifications,
                                label = "Default Tone",
                                value = soundNameProvider(preferences.defaultSoundKey).substringBefore(" (")
                            )
                            QuickSettingItem(
                                icon = Icons.Filled.Vibration,
                                label = "Vibration",
                                value = if (preferences.defaultVibrationEnabled) "On" else "Off"
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Snooze: ${preferences.snoozeDurationMinutes} min • Tap to configure",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                            Text(
                                text = "Configure →",
                                style = MaterialTheme.typography.labelLarge,
                                color = AlarmOrangeBright
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun DashboardHeroCard(
    activeCount: Int,
    monitoringState: GeofenceMonitoringState,
    systemSnapshot: PermissionAndSystemSnapshot,
    gpsReading: GpsReading?,
    nextDestination: NextDestinationInfo?,
    onRefreshClick: () -> Unit
) {
    val (statusLabel, statusColor, statusBg) = when (monitoringState) {
        is GeofenceMonitoringState.MonitoringActive ->
            Triple("MONITORING ACTIVE", MintEmerald, MintEmeraldContainer)
        is GeofenceMonitoringState.RegistrationError ->
            Triple("MONITORING BLOCKED", CoralError, CoralErrorContainer)
        GeofenceMonitoringState.Idle ->
            Triple("IDLE • NO ARMED ALARMS", TextMuted, NavyElevated)
    }

    val gpsLabel = when {
        !systemSnapshot.isLocationEnabled -> "GPS Disabled"
        !systemSnapshot.hasFineLocation -> "Permission Off"
        gpsReading != null -> "GPS Ready (±${gpsReading.accuracyMeters.toInt()}m)"
        else -> "Standby"
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        shape = RoundedCornerShape(24.dp),
        color = NavySurface,
        border = BorderStroke(1.dp, NavyBorder)
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        listOf(NavySurface, NavyElevated.copy(alpha = 0.85f))
                    )
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    label = statusLabel,
                    color = statusColor,
                    containerColor = statusBg
                )
                IconButton(
                    onClick = onRefreshClick,
                    modifier = Modifier.testTag("hero_refresh_gps_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Refresh GPS and geofences",
                        tint = TextMuted
                    )
                }
            }

            if (monitoringState is GeofenceMonitoringState.RegistrationError) {
                Text(
                    text = monitoringState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = CoralError
                )
            } else if (monitoringState is GeofenceMonitoringState.MonitoringActive && monitoringState.limitWarning != null) {
                Text(
                    text = monitoringState.limitWarning,
                    style = MaterialTheme.typography.bodySmall,
                    color = AmberWarning
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricTile(
                    label = "GPS STATUS",
                    value = gpsLabel,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "ACTIVE ALARMS",
                    value = "$activeCount armed",
                    modifier = Modifier.weight(1f)
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = NavyCanvas.copy(alpha = 0.7f)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "NEXT DESTINATION",
                            style = MaterialTheme.typography.labelSmall,
                            color = AlarmOrangeBright
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        if (nextDestination != null) {
                            Text(
                                text = nextDestination.alarm.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${formatRadius(nextDestination.alarm.radiusMeters)} radius • ${formatDistance(nextDestination.distanceMeters)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        } else {
                            Text(
                                text = "No destination queued",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier.size(40.dp),
                        shape = CircleShape,
                        color = AlarmOrange.copy(alpha = 0.16f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = AlarmOrange
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = NavyCanvas.copy(alpha = 0.65f)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSubtle
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DashboardAlarmCard(
    alarm: LocationAlarmEntity,
    onToggle: (Boolean) -> Unit,
    onClick: () -> Unit,
    onTest: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("dashboard_alarm_card_${alarm.id}"),
        shape = RoundedCornerShape(20.dp),
        color = NavySurface,
        border = BorderStroke(1.dp, NavyBorder)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = alarm.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    StatusPill(
                        label = formatRadius(alarm.radiusMeters),
                        color = AlarmOrangeBright,
                        containerColor = AlarmOrangeContainer
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = alarm.address,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onTest) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Test alarm ${alarm.name}",
                        tint = TextMuted
                    )
                }
                Switch(
                    checked = alarm.isEnabled,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = AlarmOrange
                    )
                )
            }
        }
    }
}

@Composable
private fun QuickSettingItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = AlarmOrangeBright,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSubtle
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = Color.White
        )
    }
}
