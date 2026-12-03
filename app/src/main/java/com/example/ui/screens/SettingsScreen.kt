package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.alarm.AlarmSoundOption
import com.example.data.local.AppPreferences
import com.example.location.PermissionAndSystemSnapshot
import com.example.location.PermissionHelper
import com.example.ui.components.InfoNoteCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatRadius
import com.example.ui.theme.AlarmOrange
import com.example.ui.theme.AlarmOrangeBright
import com.example.ui.theme.AlarmOrangeContainer
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.MintEmeraldContainer
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyCanvas
import com.example.ui.theme.NavyElevated
import com.example.ui.theme.NavySurface
import com.example.ui.theme.TextMuted

@Composable
fun SettingsScreen(
    preferences: AppPreferences,
    availableSounds: List<AlarmSoundOption>,
    systemSnapshot: PermissionAndSystemSnapshot,
    onSelectDefaultSound: (String) -> Unit,
    onPreviewSound: (String) -> Unit,
    onVibrationChange: (Boolean) -> Unit,
    onSnoozeDurationChange: (Int) -> Unit,
    onDefaultRadiusChange: (Float) -> Unit,
    onTestAlarmClick: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var soundMenuExpanded by remember { mutableStateOf(false) }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
            }

            // Alarm Audio & Vibration
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = NavySurface,
                    border = BorderStroke(1.dp, NavyBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "ALARM AUDIO & DEFAULTS",
                            style = MaterialTheme.typography.labelSmall,
                            color = AlarmOrangeBright
                        )

                        Text(
                            text = "Default Alarm Sound",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                val currentTitle = availableSounds
                                    .firstOrNull { it.key == preferences.defaultSoundKey }?.title
                                    ?: "Radar Pulse (Bundled)"
                                OutlinedButton(
                                    onClick = { soundMenuExpanded = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("settings_sound_picker"),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, NavyBorder)
                                ) {
                                    Text(
                                        text = currentTitle,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(Icons.Filled.ExpandMore, contentDescription = null, tint = TextMuted)
                                }
                                DropdownMenu(
                                    expanded = soundMenuExpanded,
                                    onDismissRequest = { soundMenuExpanded = false },
                                    modifier = Modifier.background(NavyElevated)
                                ) {
                                    availableSounds.forEach { option ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = option.title,
                                                    color = if (option.key == preferences.defaultSoundKey) AlarmOrangeBright else Color.White
                                                )
                                            },
                                            onClick = {
                                                onSelectDefaultSound(option.key)
                                                soundMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = { onPreviewSound(preferences.defaultSoundKey) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(NavyElevated, RoundedCornerShape(14.dp))
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = "Preview sound", tint = AlarmOrangeBright)
                            }
                        }

                        // Alarm Volume Guidance
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = NavyElevated
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.VolumeUp, contentDescription = null, tint = AlarmOrangeBright)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "Alarm Volume Guidance",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "Where Alarm uses Android's dedicated Alarm audio stream so it rings even when media is muted. Ensure your system Alarm Volume is turned up.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextMuted
                                        )
                                    }
                                }
                                TextButton(onClick = {
                                    context.startActivity(
                                        Intent(Settings.ACTION_SOUND_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }) {
                                    Text("Sound", color = AlarmOrangeBright)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Default Vibration", style = MaterialTheme.typography.titleSmall, color = Color.White)
                                Text("Vibrate strongly on arrival", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                            }
                            Switch(
                                checked = preferences.defaultVibrationEnabled,
                                onCheckedChange = onVibrationChange,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = AlarmOrange
                                )
                            )
                        }

                        Text("Snooze Duration", style = MaterialTheme.typography.titleSmall, color = Color.White)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(1, 2, 5, 10, 15).forEach { mins ->
                                FilterChip(
                                    selected = preferences.snoozeDurationMinutes == mins,
                                    onClick = { onSnoozeDurationChange(mins) },
                                    label = { Text("$mins min") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AlarmOrange,
                                        selectedLabelColor = Color.White,
                                        containerColor = NavyElevated,
                                        labelColor = TextMuted
                                    )
                                )
                            }
                        }

                        Text("Default Radius", style = MaterialTheme.typography.titleSmall, color = Color.White)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(100f, 250f, 500f, 1000f, 2000f).forEach { r ->
                                FilterChip(
                                    selected = preferences.defaultRadiusMeters == r,
                                    onClick = { onDefaultRadiusChange(r) },
                                    label = { Text(formatRadius(r)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AlarmOrange,
                                        selectedLabelColor = Color.White,
                                        containerColor = NavyElevated,
                                        labelColor = TextMuted
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Permissions & System Guidance
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = NavySurface,
                    border = BorderStroke(1.dp, NavyBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "SYSTEM & RELIABILITY",
                            style = MaterialTheme.typography.labelSmall,
                            color = AlarmOrangeBright
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Background Location", style = MaterialTheme.typography.titleSmall, color = Color.White)
                                Text(
                                    text = if (systemSnapshot.hasBackgroundLocation) "Allow all the time enabled" else "Limited — tap to enable",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                            }
                            StatusPill(
                                label = if (systemSnapshot.hasBackgroundLocation) "OK" else "FIX",
                                color = if (systemSnapshot.hasBackgroundLocation) MintEmerald else AlarmOrangeBright,
                                containerColor = if (systemSnapshot.hasBackgroundLocation) MintEmeraldContainer else AlarmOrangeContainer
                            )
                        }

                        OutlinedButton(
                            onClick = onOpenPermissions,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, NavyBorder)
                        ) {
                            Text("Review Location & Alarm Permissions", color = Color.White)
                        }

                        OutlinedButton(
                            onClick = { context.startActivity(PermissionHelper.openNotificationSettingsIntent(context)) },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, NavyBorder)
                        ) {
                            Icon(Icons.Filled.Notifications, contentDescription = null, tint = AlarmOrangeBright)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Notification Channel Settings", color = Color.White)
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = NavyElevated
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.BatteryChargingFull, contentDescription = null, tint = AlarmOrangeBright)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (systemSnapshot.isIgnoringBatteryOptimizations) {
                                            "Battery Optimization: Unrestricted"
                                        } else {
                                            "Battery Optimization Guidance"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "On Xiaomi, Samsung, Oppo, or Vivo devices, aggressive battery savers can delay background geofences. Set Where Alarm to Unrestricted if arrivals feel delayed.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                TextButton(onClick = {
                                    context.startActivity(PermissionHelper.openBatteryOptimizationSettingsIntent())
                                }) {
                                    Text("Open Battery Optimization Settings", color = AlarmOrangeBright)
                                }
                            }
                        }
                    }
                }
            }

            // Test & Diagnostics
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onTestAlarmClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("settings_test_alarm_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AlarmOrange,
                            contentColor = Color.White
                        )
                    ) {
                        Text("Test Alarm")
                    }
                    OutlinedButton(
                        onClick = onOpenDiagnostics,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("settings_open_diagnostics_btn"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, NavyBorder)
                    ) {
                        Icon(Icons.Filled.Build, contentDescription = null, tint = AlarmOrangeBright)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Diagnostics", color = Color.White)
                    }
                }
            }

            item {
                InfoNoteCard(
                    title = "About WHERE ALARM (v${BuildConfig.VERSION_NAME})",
                    body = stringResource(R.string.geofence_latency_notice)
                )
            }
        }
    }
}
