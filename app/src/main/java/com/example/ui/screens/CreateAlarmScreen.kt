package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.ui.components.formatRadius
import com.example.ui.theme.AlarmOrange
import com.example.ui.theme.AlarmOrangeBright
import com.example.ui.theme.AlarmOrangeContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralError
import com.example.ui.theme.CoralErrorContainer
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyCanvas
import com.example.ui.theme.NavyElevated
import com.example.ui.theme.NavySurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSubtle
import com.example.ui.viewmodel.AlarmEditorUiState
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.Circle
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import java.util.Locale

private val RADIUS_PRESETS = listOf(100f, 250f, 500f, 1000f, 2000f)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateAlarmScreen(
    uiState: AlarmEditorUiState,
    isEditing: Boolean,
    onBack: () -> Unit,
    onOpenMapPicker: () -> Unit,
    onNameChange: (String) -> Unit,
    onAddressChange: (String) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchSubmit: () -> Unit,
    onSelectSearchResult: (com.example.location.GeocodedPlace) -> Unit,
    onUseCurrentGps: () -> Unit,
    onManualCoordsChange: (String, String) -> Unit,
    onApplyManualCoords: () -> Unit,
    onRadiusChange: (Float) -> Unit,
    onSoundSelect: (String) -> Unit,
    onPreviewSound: () -> Unit,
    onStopPreview: () -> Unit,
    onVibrationChange: (Boolean) -> Unit,
    onRepeatChange: (Boolean) -> Unit,
    onDwellChange: (Boolean) -> Unit,
    onLoiteringDelayChange: (Int) -> Unit,
    onEnabledChange: (Boolean) -> Unit,
    onSaveClick: () -> Unit
) {
    var showCustomRadius by remember { mutableStateOf(false) }
    var showManualCoords by remember { mutableStateOf(false) }
    var soundMenuExpanded by remember { mutableStateOf(false) }
    var isPreviewing by remember { mutableStateOf(false) }

    val mapsKeyConfigured = remember {
        BuildConfig.MAPS_API_KEY.isNotBlank() &&
            BuildConfig.MAPS_API_KEY != "YOUR_GOOGLE_MAPS_API_KEY"
    }

    val selectedLatLng = remember(uiState.latitude, uiState.longitude) {
        if (uiState.latitude != null && uiState.longitude != null) {
            LatLng(uiState.latitude, uiState.longitude)
        } else {
            null
        }
    }

    val previewCameraState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(
            selectedLatLng ?: LatLng(23.7339, 90.3929),
            15f
        )
    }

    LaunchedEffect(selectedLatLng) {
        if (selectedLatLng != null) {
            val zoom = when {
                uiState.radiusMeters <= 150f -> 16.5f
                uiState.radiusMeters <= 500f -> 15f
                uiState.radiusMeters <= 1200f -> 14f
                else -> 12.8f
            }
            previewCameraState.animate(
                CameraUpdateFactory.newLatLngZoom(selectedLatLng, zoom)
            )
        }
    }

    Scaffold(
        containerColor = NavyCanvas,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(if (isEditing) "Edit Location Alarm" else "Create Location Alarm") },
                navigationIcon = {
                    IconButton(onClick = {
                        onStopPreview()
                        onBack()
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (uiState.errorMessage != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = CoralErrorContainer,
                        border = BorderStroke(1.dp, CoralError)
                    ) {
                        Text(
                            text = uiState.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = CoralError,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                // Section 1: Location Selection (Search, Map Picker, Current GPS, Manual Coords)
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
                            text = "1. SELECT DESTINATION",
                            style = MaterialTheme.typography.labelSmall,
                            color = AlarmOrangeBright
                        )

                        // A. Search place by name or address
                        OutlinedTextField(
                            value = uiState.searchQuery,
                            onValueChange = onSearchQueryChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("place_search_input"),
                            label = { Text("Search place or address") },
                            placeholder = { Text("e.g., Dhaka University, Central Station") },
                            singleLine = true,
                            trailingIcon = {
                                if (uiState.isSearching) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = AlarmOrange
                                    )
                                } else {
                                    IconButton(
                                        onClick = onSearchSubmit,
                                        modifier = Modifier.testTag("place_search_submit_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Search,
                                            contentDescription = "Search place",
                                            tint = AlarmOrangeBright
                                        )
                                    }
                                }
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { onSearchSubmit() }),
                            colors = editorTextFieldColors(),
                            shape = RoundedCornerShape(14.dp)
                        )

                        if (uiState.searchResults.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                uiState.searchResults.forEach { place ->
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onSelectSearchResult(place) },
                                        shape = RoundedCornerShape(12.dp),
                                        color = NavyElevated
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(
                                                text = place.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = Color.White
                                            )
                                            Text(
                                                text = place.addressLine,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextMuted,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // B & C. Open Map Picker / Use Current GPS
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onOpenMapPicker,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("open_map_picker_btn"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AlarmOrange,
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Pick on Map")
                            }

                            OutlinedButton(
                                onClick = onUseCurrentGps,
                                enabled = !uiState.isFetchingGps,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("use_current_gps_btn"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, NavyBorder)
                            ) {
                                if (uiState.isFetchingGps) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = AlarmOrange
                                    )
                                } else {
                                    Icon(
                                        Icons.Filled.MyLocation,
                                        contentDescription = null,
                                        tint = AlarmOrangeBright,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Current GPS", color = Color.White)
                            }
                        }

                        // D. Manual Lat/Lng fallback toggle
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showManualCoords = !showManualCoords }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Manual Latitude / Longitude (Fallback)",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextMuted
                            )
                            Text(
                                text = if (showManualCoords) "Hide" else "Enter",
                                style = MaterialTheme.typography.labelLarge,
                                color = AlarmOrangeBright
                            )
                        }

                        if (showManualCoords) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = uiState.manualLatText,
                                    onValueChange = { onManualCoordsChange(it, uiState.manualLngText) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("manual_lat_input"),
                                    label = { Text("Latitude") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    colors = editorTextFieldColors(),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                OutlinedTextField(
                                    value = uiState.manualLngText,
                                    onValueChange = { onManualCoordsChange(uiState.manualLatText, it) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("manual_lng_input"),
                                    label = { Text("Longitude") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    colors = editorTextFieldColors(),
                                    shape = RoundedCornerShape(12.dp)
                                )
                            }
                            OutlinedButton(
                                onClick = onApplyManualCoords,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Apply Coordinates", color = Color.White)
                            }
                        }

                        // Embedded Circular Geofence Map Preview
                        if (selectedLatLng != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(190.dp)
                                    .clip(RoundedCornerShape(16.dp))
                            ) {
                                GoogleMap(
                                    modifier = Modifier.fillMaxSize(),
                                    cameraPositionState = previewCameraState,
                                    uiSettings = MapUiSettings(
                                        zoomControlsEnabled = false,
                                        scrollGesturesEnabled = false,
                                        zoomGesturesEnabled = false,
                                        mapToolbarEnabled = false
                                    ),
                                    onMapClick = { onOpenMapPicker() }
                                ) {
                                    Marker(
                                        state = MarkerState(position = selectedLatLng),
                                        title = uiState.name.ifBlank { "Destination" }
                                    )
                                    Circle(
                                        center = selectedLatLng,
                                        radius = uiState.radiusMeters.toDouble(),
                                        fillColor = AlarmOrange.copy(alpha = 0.24f),
                                        strokeColor = AlarmOrange,
                                        strokeWidth = 4f
                                    )
                                }
                                if (!mapsKeyConfigured) {
                                    Surface(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(8.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        color = NavyCanvas.copy(alpha = 0.9f)
                                    ) {
                                        Text(
                                            text = "Configure MAPS_API_KEY in Secrets for live map tiles",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = AmberWarning,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "PIN: %.5f, %.5f  •  RADIUS: %s",
                                    selectedLatLng.latitude,
                                    selectedLatLng.longitude,
                                    formatRadius(uiState.radiusMeters)
                                ),
                                style = MonoMetricStyle,
                                color = AlarmOrangeBright
                            )
                        }
                    }
                }

                // Section 2: Alarm Name & Address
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
                            text = "2. ALARM DETAILS",
                            style = MaterialTheme.typography.labelSmall,
                            color = AlarmOrangeBright
                        )
                        OutlinedTextField(
                            value = uiState.name,
                            onValueChange = onNameChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("alarm_name_input"),
                            label = { Text("Alarm name") },
                            placeholder = { Text("e.g., Dhaka University, Home, Bus Stop") },
                            singleLine = true,
                            colors = editorTextFieldColors(),
                            shape = RoundedCornerShape(14.dp)
                        )
                        OutlinedTextField(
                            value = uiState.address,
                            onValueChange = onAddressChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("alarm_address_input"),
                            label = { Text("Destination address") },
                            placeholder = { Text("Auto-filled or custom note") },
                            maxLines = 2,
                            colors = editorTextFieldColors(),
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                }

                // Section 3: Geofence Radius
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
                                text = "3. ALARM RADIUS",
                                style = MaterialTheme.typography.labelSmall,
                                color = AlarmOrangeBright
                            )
                            Text(
                                text = formatRadius(uiState.radiusMeters),
                                style = MonoMetricStyle,
                                color = Color.White
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RADIUS_PRESETS.forEach { preset ->
                                val selected = !showCustomRadius && uiState.radiusMeters == preset
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        showCustomRadius = false
                                        onRadiusChange(preset)
                                    },
                                    label = { Text(formatRadius(preset)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AlarmOrange,
                                        selectedLabelColor = Color.White,
                                        containerColor = NavyElevated,
                                        labelColor = TextMuted
                                    )
                                )
                            }
                            FilterChip(
                                selected = showCustomRadius || uiState.radiusMeters !in RADIUS_PRESETS,
                                onClick = { showCustomRadius = !showCustomRadius },
                                label = { Text("Custom") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AlarmOrange,
                                    selectedLabelColor = Color.White,
                                    containerColor = NavyElevated,
                                    labelColor = TextMuted
                                )
                            )
                        }

                        if (showCustomRadius || uiState.radiusMeters !in RADIUS_PRESETS) {
                            Slider(
                                value = uiState.radiusMeters.coerceIn(100f, 5000f),
                                onValueChange = { onRadiusChange((it / 50f).toInt() * 50f) },
                                valueRange = 100f..5000f,
                                colors = SliderDefaults.colors(
                                    thumbColor = AlarmOrange,
                                    activeTrackColor = AlarmOrange,
                                    inactiveTrackColor = NavyElevated
                                )
                            )
                        }

                        Text(
                            text = "Minimum 100 m recommended by Google Play Services for reliable Wi-Fi/GPS arrival detection.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSubtle
                        )
                    }
                }

                // Section 4: Audio, Vibration & Geofence Behavior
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
                            text = "4. ALERT & TRIGGER PREFERENCES",
                            style = MaterialTheme.typography.labelSmall,
                            color = AlarmOrangeBright
                        )

                        // Sound picker + preview
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                val currentTitle = uiState.availableSounds
                                    .firstOrNull { it.key == uiState.soundKey }?.title
                                    ?: "Radar Pulse (Bundled)"
                                OutlinedButton(
                                    onClick = { soundMenuExpanded = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("alarm_sound_picker_btn"),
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
                                    Icon(
                                        imageVector = Icons.Filled.ExpandMore,
                                        contentDescription = "Choose sound",
                                        tint = TextMuted
                                    )
                                }
                                DropdownMenu(
                                    expanded = soundMenuExpanded,
                                    onDismissRequest = { soundMenuExpanded = false },
                                    modifier = Modifier.background(NavyElevated)
                                ) {
                                    uiState.availableSounds.forEach { option ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = option.title,
                                                    color = if (option.key == uiState.soundKey) AlarmOrangeBright else Color.White
                                                )
                                            },
                                            onClick = {
                                                onSoundSelect(option.key)
                                                soundMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            IconButton(
                                onClick = {
                                    if (isPreviewing) {
                                        onStopPreview()
                                        isPreviewing = false
                                    } else {
                                        onPreviewSound()
                                        isPreviewing = true
                                    }
                                },
                                modifier = Modifier
                                    .size(50.dp)
                                    .background(NavyElevated, RoundedCornerShape(14.dp))
                                    .testTag("preview_alarm_sound_btn")
                            ) {
                                Icon(
                                    imageVector = if (isPreviewing) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                    contentDescription = "Preview alarm sound",
                                    tint = AlarmOrangeBright
                                )
                            }
                        }

                        PreferenceSwitchRow(
                            title = "Vibrate on arrival",
                            subtitle = "Loops strong alarm vibration pattern with audio",
                            checked = uiState.vibrateEnabled,
                            onCheckedChange = onVibrationChange
                        )

                        PreferenceSwitchRow(
                            title = "Repeat alarm",
                            subtitle = if (uiState.repeatEnabled) {
                                "Stays armed for future trips (10 min cooldown after trigger)"
                            } else {
                                "One-time alarm — disarms automatically after ringing"
                            },
                            checked = uiState.repeatEnabled,
                            onCheckedChange = onRepeatChange
                        )

                        PreferenceSwitchRow(
                            title = "Use DWELL trigger (optional)",
                            subtitle = "Wait inside zone before ringing to avoid brief pass-bys (default is immediate ENTER)",
                            checked = uiState.useDwellTransition,
                            onCheckedChange = onDwellChange
                        )

                        if (uiState.useDwellTransition) {
                            Column {
                                Text(
                                    text = "Loitering delay: ${uiState.loiteringDelaySeconds} seconds",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AlarmOrangeBright
                                )
                                Slider(
                                    value = uiState.loiteringDelaySeconds.toFloat(),
                                    onValueChange = { onLoiteringDelayChange(it.toInt()) },
                                    valueRange = 15f..300f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = AlarmOrange,
                                        activeTrackColor = AlarmOrange
                                    )
                                )
                            }
                        }

                        PreferenceSwitchRow(
                            title = "Arm alarm immediately",
                            subtitle = "Register geofence with Google Play Services on save",
                            checked = uiState.isEnabled,
                            onCheckedChange = onEnabledChange
                        )
                    }
                }

                Button(
                    onClick = {
                        onStopPreview()
                        onSaveClick()
                    },
                    enabled = !uiState.isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .testTag("save_location_alarm_btn"),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AlarmOrange,
                        contentColor = Color.White
                    )
                ) {
                    if (uiState.isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                    } else {
                        Icon(Icons.Filled.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isEditing) "UPDATE LOCATION ALARM" else "SAVE & ARM ALARM",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun PreferenceSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = Color.White)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = TextMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = AlarmOrange
            )
        )
    }
}

@Composable
fun editorTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedBorderColor = AlarmOrange,
    unfocusedBorderColor = NavyBorder,
    focusedLabelColor = AlarmOrangeBright,
    unfocusedLabelColor = TextMuted,
    cursorColor = AlarmOrange,
    focusedContainerColor = NavyElevated.copy(alpha = 0.45f),
    unfocusedContainerColor = NavyElevated.copy(alpha = 0.25f)
)
