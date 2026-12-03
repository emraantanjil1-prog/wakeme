package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.AlarmHistoryEntity
import com.example.data.local.LocationAlarmEntity
import com.example.geofence.GeofenceCoordinator
import com.example.ui.components.StatusPill
import com.example.ui.components.formatRadius
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.AlarmOrange
import com.example.ui.theme.AlarmOrangeBright
import com.example.ui.theme.AlarmOrangeContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralError
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.MintEmeraldContainer
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyCanvas
import com.example.ui.theme.NavyElevated
import com.example.ui.theme.NavySurface
import com.example.ui.theme.TextMuted
import kotlinx.coroutines.flow.Flow
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedAlarmsScreen(
    alarms: List<LocationAlarmEntity>,
    soundNameProvider: (String) -> String,
    historyForAlarmProvider: (String) -> Flow<List<AlarmHistoryEntity>>,
    onCreateAlarm: () -> Unit,
    onEditAlarm: (String) -> Unit,
    onToggleAlarm: (LocationAlarmEntity, Boolean) -> Unit,
    onDeleteAlarm: (LocationAlarmEntity) -> Unit,
    onTestAlarm: (LocationAlarmEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingDelete by remember { mutableStateOf<LocationAlarmEntity?>(null) }
    var historyAlarm by remember { mutableStateOf<LocationAlarmEntity?>(null) }

    val enabledCount = alarms.count { it.isEnabled }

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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Saved Alarms",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Text(
                            text = "$enabledCount of ${GeofenceCoordinator.MAX_GEOFENCES_PER_APP} Play Services geofences armed",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                }
            }

            if (enabledCount >= GeofenceCoordinator.WARNING_THRESHOLD) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = AlarmOrangeContainer,
                        border = BorderStroke(1.dp, AmberWarning)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = AmberWarning)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = if (enabledCount > GeofenceCoordinator.MAX_GEOFENCES_PER_APP) {
                                    "Per-app limit reached (${GeofenceCoordinator.MAX_GEOFENCES_PER_APP} geofences max). Disable older alarms so new ones register."
                                } else {
                                    "Approaching Google Play Services limit ($enabledCount/${GeofenceCoordinator.MAX_GEOFENCES_PER_APP} armed geofences)."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            if (alarms.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = NavySurface,
                        border = BorderStroke(1.dp, NavyBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = AlarmOrangeBright,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "No location alarms yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Add places like University (500m), Home (250m), or Bus stop (100m).",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = onCreateAlarm,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AlarmOrange,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Create First Alarm")
                            }
                        }
                    }
                }
            } else {
                items(alarms, key = { it.id }) { alarm ->
                    SavedAlarmItemCard(
                        alarm = alarm,
                        soundTitle = soundNameProvider(alarm.soundKey),
                        onToggle = { onToggleAlarm(alarm, it) },
                        onEdit = { onEditAlarm(alarm.id) },
                        onDelete = { pendingDelete = alarm },
                        onTest = { onTestAlarm(alarm) },
                        onShowHistory = { historyAlarm = alarm }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }

        FloatingActionButton(
            onClick = onCreateAlarm,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("saved_alarms_add_fab"),
            containerColor = AlarmOrange,
            contentColor = Color.White
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Add location alarm")
        }
    }

    pendingDelete?.let { alarmToDelete ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = NavySurface,
            title = { Text("Delete \"${alarmToDelete.name}\"?", color = Color.White) },
            text = {
                Text(
                    "This will permanently remove the alarm and unregister its geofence.",
                    color = TextMuted
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteAlarm(alarmToDelete)
                        pendingDelete = null
                    }
                ) {
                    Text("Delete", color = CoralError, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel", color = TextMuted)
                }
            }
        )
    }

    historyAlarm?.let { selected ->
        val entries by historyForAlarmProvider(selected.id)
            .collectAsStateWithLifecycle(initialValue = emptyList())
        ModalBottomSheet(
            onDismissRequest = { historyAlarm = null },
            containerColor = NavySurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Trigger History — ${selected.name}",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                if (entries.isEmpty()) {
                    Text(
                        text = "This alarm has not triggered yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    entries.take(10).forEach { entry ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = NavyElevated
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = entry.eventType,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (entry.isSimulated) AmberWarning else MintEmerald
                                    )
                                    Text(
                                        text = formatTimestamp(entry.triggeredAt),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted
                                    )
                                }
                                if (entry.isSimulated) {
                                    StatusPill("SIMULATED", AmberWarning, AlarmOrangeContainer)
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun SavedAlarmItemCard(
    alarm: LocationAlarmEntity,
    soundTitle: String,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onTest: () -> Unit,
    onShowHistory: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = NavySurface,
        border = BorderStroke(1.dp, if (alarm.isEnabled) AlarmOrange.copy(alpha = 0.55f) else NavyBorder)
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
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Switch(
                    checked = alarm.isEnabled,
                    onCheckedChange = onToggle,
                    modifier = Modifier.testTag("saved_alarm_switch_${alarm.id}"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = AlarmOrange
                    )
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    label = if (alarm.isEnabled) "ARMED" else if (alarm.hasTriggered) "TRIGGERED" else "PAUSED",
                    color = if (alarm.isEnabled) MintEmerald else TextMuted,
                    containerColor = if (alarm.isEnabled) MintEmeraldContainer else NavyElevated
                )
                if (alarm.repeatEnabled) {
                    StatusPill("REPEAT", AlarmOrangeBright, NavyElevated)
                }
                if (alarm.useDwellTransition) {
                    StatusPill("DWELL ${alarm.loiteringDelaySeconds}s", TextMuted, NavyElevated)
                }
            }

            Text(
                text = String.format(
                    Locale.US,
                    "%.5f, %.5f • %s",
                    alarm.latitude,
                    alarm.longitude,
                    soundTitle.substringBefore(" (")
                ),
                style = MonoMetricStyle,
                color = TextMuted
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedButton(
                        onClick = onTest,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, NavyBorder),
                        modifier = Modifier.height(40.dp)
                    ) {
                        Icon(
                            Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = AlarmOrangeBright,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Test", color = Color.White, style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onShowHistory,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, NavyBorder),
                        modifier = Modifier.height(40.dp)
                    ) {
                        Icon(
                            Icons.Filled.History,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("History", color = Color.White, style = MaterialTheme.typography.labelMedium)
                    }
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit alarm", tint = Color.White)
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete alarm", tint = CoralError)
                    }
                }
            }
        }
    }
}
