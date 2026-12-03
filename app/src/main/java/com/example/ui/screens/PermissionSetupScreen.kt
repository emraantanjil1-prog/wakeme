package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.location.PermissionAndSystemSnapshot
import com.example.location.PermissionHelper
import com.example.ui.components.StatusPill
import com.example.ui.theme.AlarmOrange
import com.example.ui.theme.AlarmOrangeBright
import com.example.ui.theme.AlarmOrangeContainer
import com.example.ui.theme.CoralError
import com.example.ui.theme.CoralErrorContainer
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.MintEmeraldContainer
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyCanvas
import com.example.ui.theme.NavyElevated
import com.example.ui.theme.NavySurface
import com.example.ui.theme.TextMuted

/**
 * Staged, Google-Play-compliant permission wizard.
 * Requests foreground location first, then background location ("Allow all the time"),
 * then notifications / full-screen alarm intent—never requesting every permission at once.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionSetupScreen(
    snapshot: PermissionAndSystemSnapshot,
    canNavigateBack: Boolean,
    onRefreshSnapshot: () -> Unit,
    onResyncGeofences: () -> Unit,
    onBack: () -> Unit,
    onContinueToDashboard: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Refresh permissions automatically when returning from Android Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onRefreshSnapshot()
                onResyncGeofences()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val foregroundLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        onRefreshSnapshot()
    }

    val backgroundLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        onRefreshSnapshot()
        onResyncGeofences()
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        onRefreshSnapshot()
    }

    Scaffold(
        containerColor = NavyCanvas,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("Permission Setup") },
                navigationIcon = {
                    if (canNavigateBack) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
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
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Grant permissions step by step so Where Alarm can detect your stop while your phone is locked.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted
                )

                // Step 1: Foreground Location (Coarse + Fine)
                PermissionStepCard(
                    stepNumber = "STEP 1",
                    title = "Precise Location Access",
                    icon = Icons.Filled.GpsFixed,
                    isGranted = snapshot.hasFineLocation,
                    rationale = "Required to pick destinations on the map, measure distance, and establish accurate geofence circles (100 m minimum).",
                    actionLabel = if (snapshot.hasFineLocation) "Granted" else "Allow Location",
                    testTag = "grant_foreground_location_btn",
                    onAction = {
                        foregroundLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                )

                // Step 2: Background Location (Android 10+)
                val bgRationale = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    "Android requires \"Allow all the time\" so Google Play Services can wake your arrival alarm when the screen is off or you switch apps. Without it, reliable background alerts are unavailable."
                } else {
                    "Needed on Android 10+ so geofence transitions continue firing when the app is in the background."
                }
                PermissionStepCard(
                    stepNumber = "STEP 2",
                    title = "Background Location (\"Allow all the time\")",
                    icon = Icons.Filled.Security,
                    isGranted = snapshot.hasBackgroundLocation,
                    isEnabled = snapshot.hasFineLocation,
                    rationale = if (!snapshot.hasFineLocation) {
                        "Complete Step 1 first, then enable background monitoring."
                    } else if (!snapshot.hasBackgroundLocation) {
                        bgRationale
                    } else {
                        "Background geofencing is authorized. Play Services can trigger arrivals while locked."
                    },
                    actionLabel = when {
                        snapshot.hasBackgroundLocation -> "Granted"
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> "Open App Location Settings"
                        else -> "Allow Background Location"
                    },
                    testTag = "grant_background_location_btn",
                    warningBanner = if (snapshot.hasFineLocation && !snapshot.hasBackgroundLocation) {
                        "Background location is currently denied—reliable background alerts are unavailable. Tap below and choose Location → \"Allow all the time\"."
                    } else null,
                    onAction = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            context.startActivity(PermissionHelper.openAppSettingsIntent(context))
                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            backgroundLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                        }
                    }
                )

                // Step 3: Notifications (Android 13+)
                PermissionStepCard(
                    stepNumber = "STEP 3",
                    title = "Alarm Notifications",
                    icon = Icons.Filled.Notifications,
                    isGranted = snapshot.hasNotificationPermission,
                    rationale = "Required on Android 13+ to post high-priority arrival alerts with STOP and SNOOZE controls.",
                    actionLabel = if (snapshot.hasNotificationPermission) "Granted" else "Allow Notifications",
                    testTag = "grant_notifications_btn",
                    onAction = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            context.startActivity(PermissionHelper.openNotificationSettingsIntent(context))
                        }
                    }
                )

                // Step 4: Full-screen Alarm Intent (Android 14+)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    PermissionStepCard(
                        stepNumber = "STEP 4 (ANDROID 14+)",
                        title = "Full-Screen Alarm Display",
                        icon = Icons.Filled.Notifications,
                        isGranted = snapshot.canUseFullScreenIntent,
                        rationale = "Allows \"YOU HAVE ARRIVED!\" to appear automatically over your lock screen. If disabled, the app falls back to a loud notification with an Open button.",
                        actionLabel = if (snapshot.canUseFullScreenIntent) "Allowed" else "Allow Full-Screen Alarms",
                        testTag = "grant_fullscreen_intent_btn",
                        onAction = {
                            context.startActivity(PermissionHelper.openFullScreenIntentSettings(context))
                        }
                    )
                }

                // GPS status check card
                if (!snapshot.isLocationEnabled) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = CoralErrorContainer,
                        border = androidx.compose.foundation.BorderStroke(1.dp, CoralError)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Warning, contentDescription = null, tint = CoralError)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Device Location / GPS is Off",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Turn on Device Location so Google Play Services can monitor geofences.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = { context.startActivity(PermissionHelper.openLocationSettingsIntent()) }
                            ) {
                                Text("Open Location Settings", color = Color.White)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = onContinueToDashboard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("permissions_continue_dashboard_btn"),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (snapshot.hasRequiredGeofencePermissions) AlarmOrange else NavyElevated,
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = if (snapshot.hasRequiredGeofencePermissions) {
                            "Continue to Dashboard"
                        } else {
                            "Continue Anyway (Limited Mode)"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun PermissionStepCard(
    stepNumber: String,
    title: String,
    icon: ImageVector,
    isGranted: Boolean,
    rationale: String,
    actionLabel: String,
    testTag: String,
    isEnabled: Boolean = true,
    warningBanner: String? = null,
    onAction: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = NavySurface,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isGranted) MintEmerald.copy(alpha = 0.5f) else NavyBorder
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isGranted) Icons.Filled.CheckCircle else icon,
                        contentDescription = null,
                        tint = if (isGranted) MintEmerald else AlarmOrangeBright,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stepNumber,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isGranted) MintEmerald else AlarmOrangeBright
                    )
                }
                StatusPill(
                    label = if (isGranted) "GRANTED" else "REQUIRED",
                    color = if (isGranted) MintEmerald else AlarmOrangeBright,
                    containerColor = if (isGranted) MintEmeraldContainer else AlarmOrangeContainer
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = rationale,
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )

            if (warningBanner != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CoralErrorContainer
                ) {
                    Text(
                        text = warningBanner,
                        style = MaterialTheme.typography.bodySmall,
                        color = CoralError,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (!isGranted) {
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onAction,
                    enabled = isEnabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag(testTag),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AlarmOrange,
                        contentColor = Color.White
                    )
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}
