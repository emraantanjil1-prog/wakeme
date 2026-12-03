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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.location.GeocodedPlace
import com.example.ui.components.formatRadius
import com.example.ui.theme.AlarmOrange
import com.example.ui.theme.AlarmOrangeBright
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyCanvas
import com.example.ui.theme.NavyElevated
import com.example.ui.theme.NavySurface
import com.example.ui.theme.TextMuted
import com.example.ui.viewmodel.AlarmEditorUiState
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.Circle
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapLocationPickerScreen(
    uiState: AlarmEditorUiState,
    hasLocationPermission: Boolean,
    onBack: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchSubmit: () -> Unit,
    onSelectSearchResult: (GeocodedPlace) -> Unit,
    onSelectMapPoint: (Double, Double) -> Unit,
    onRadiusChange: (Float) -> Unit,
    onUseCurrentGps: () -> Unit,
    onConfirmLocation: () -> Unit
) {
    val mapsKeyConfigured = remember {
        BuildConfig.MAPS_API_KEY.isNotBlank() &&
            BuildConfig.MAPS_API_KEY != "YOUR_GOOGLE_MAPS_API_KEY"
    }

    val currentLatLng = remember(uiState.latitude, uiState.longitude) {
        if (uiState.latitude != null && uiState.longitude != null) {
            LatLng(uiState.latitude, uiState.longitude)
        } else {
            LatLng(23.7339, 90.3929)
        }
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(currentLatLng, 15f)
    }

    LaunchedEffect(uiState.latitude, uiState.longitude) {
        if (uiState.latitude != null && uiState.longitude != null) {
            cameraPositionState.animate(
                CameraUpdateFactory.newLatLng(LatLng(uiState.latitude, uiState.longitude))
            )
        }
    }

    Scaffold(
        containerColor = NavyCanvas,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("Pick Location on Map") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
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
                .padding(innerPadding)
        ) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                properties = MapProperties(
                    isMyLocationEnabled = hasLocationPermission
                ),
                uiSettings = MapUiSettings(
                    myLocationButtonEnabled = false,
                    zoomControlsEnabled = false
                ),
                onMapClick = { latLng ->
                    onSelectMapPoint(latLng.latitude, latLng.longitude)
                }
            ) {
                if (uiState.latitude != null && uiState.longitude != null) {
                    val pin = LatLng(uiState.latitude, uiState.longitude)
                    Marker(
                        state = MarkerState(position = pin),
                        title = uiState.name.ifBlank { "Selected Destination" },
                        snippet = formatRadius(uiState.radiusMeters)
                    )
                    Circle(
                        center = pin,
                        radius = uiState.radiusMeters.toDouble(),
                        fillColor = AlarmOrange.copy(alpha = 0.25f),
                        strokeColor = AlarmOrange,
                        strokeWidth = 5f
                    )
                }
            }

            // Top Search Overlay
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = NavySurface.copy(alpha = 0.95f),
                    border = BorderStroke(1.dp, NavyBorder)
                ) {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchQueryChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("map_picker_search_input"),
                        placeholder = { Text("Search address or place…") },
                        singleLine = true,
                        trailingIcon = {
                            if (uiState.isSearching) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = AlarmOrange
                                )
                            } else {
                                IconButton(onClick = onSearchSubmit) {
                                    Icon(
                                        imageVector = Icons.Filled.Search,
                                        contentDescription = "Search",
                                        tint = AlarmOrangeBright
                                    )
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSearchSubmit() }),
                        colors = editorTextFieldColors(),
                        shape = RoundedCornerShape(16.dp)
                    )
                }

                if (!mapsKeyConfigured) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = NavyCanvas.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = "Add MAPS_API_KEY in AI Studio Secrets for Google Map tiles. Tap anywhere to drop a pin by coordinates.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AmberWarning,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                if (uiState.searchResults.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = NavySurface.copy(alpha = 0.97f),
                        border = BorderStroke(1.dp, NavyBorder)
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            uiState.searchResults.take(4).forEach { place ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectSearchResult(place) }
                                        .padding(10.dp)
                                ) {
                                    Text(
                                        text = place.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White
                                    )
                                    Text(
                                        text = place.addressLine,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Selection Sheet
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.End
            ) {
                FloatingActionButton(
                    onClick = onUseCurrentGps,
                    containerColor = NavySurface,
                    contentColor = AlarmOrangeBright,
                    modifier = Modifier.testTag("map_picker_my_location_fab")
                ) {
                    if (uiState.isFetchingGps) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                            color = AlarmOrange
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.MyLocation,
                            contentDescription = "Center on current GPS location"
                        )
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = NavySurface.copy(alpha = 0.97f),
                    border = BorderStroke(1.dp, NavyBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (uiState.latitude != null && uiState.longitude != null) {
                            Text(
                                text = uiState.address.ifBlank { "Tap map to adjust pin" },
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "%.5f, %.5f • Radius: %s",
                                    uiState.latitude,
                                    uiState.longitude,
                                    formatRadius(uiState.radiusMeters)
                                ),
                                style = MonoMetricStyle,
                                color = AlarmOrangeBright
                            )
                        } else {
                            Text(
                                text = "Tap anywhere on the map to drop your alarm pin.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(100f, 250f, 500f, 1000f, 2000f).forEach { r ->
                                FilterChip(
                                    selected = uiState.radiusMeters == r,
                                    onClick = { onRadiusChange(r) },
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

                        Button(
                            onClick = onConfirmLocation,
                            enabled = uiState.latitude != null && uiState.longitude != null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("confirm_map_location_btn"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AlarmOrange,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "CONFIRM LOCATION",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }
    }
}
