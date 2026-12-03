package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.alarm.AlarmActivity
import com.example.alarm.AlarmNotifier
import com.example.ui.navigation.WhereAlarmRoute
import com.example.ui.screens.AlarmHistoryScreen
import com.example.ui.screens.CreateAlarmScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DiagnosticsScreen
import com.example.ui.screens.MapLocationPickerScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PermissionSetupScreen
import com.example.ui.screens.SavedAlarmsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.AlarmOrange
import com.example.ui.theme.AlarmOrangeContainer
import com.example.ui.theme.NavyCanvas
import com.example.ui.theme.NavySurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.WhereAlarmTheme
import com.example.ui.viewmodel.AlarmEditorViewModel
import com.example.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WhereAlarmTheme {
                WhereAlarmAppRoot()
            }
        }
    }
}

private data class TopLevelTab(
    val route: WhereAlarmRoute,
    val label: String,
    val icon: ImageVector
)

@Composable
fun WhereAlarmAppRoot(
    mainViewModel: MainViewModel = viewModel(),
    editorViewModel: AlarmEditorViewModel = viewModel()
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val preferences by mainViewModel.preferences.collectAsStateWithLifecycle()
    val alarms by mainViewModel.allAlarms.collectAsStateWithLifecycle()
    val allHistory by mainViewModel.allHistory.collectAsStateWithLifecycle()
    val recentHistory by mainViewModel.recentHistory.collectAsStateWithLifecycle()
    val monitoringState by mainViewModel.monitoringState.collectAsStateWithLifecycle()
    val systemSnapshot by mainViewModel.systemSnapshot.collectAsStateWithLifecycle()
    val gpsReading by mainViewModel.gpsReading.collectAsStateWithLifecycle()
    val gpsError by mainViewModel.gpsError.collectAsStateWithLifecycle()
    val isFetchingGps by mainViewModel.isFetchingGps.collectAsStateWithLifecycle()
    val nextDestination by mainViewModel.nextDestination.collectAsStateWithLifecycle()
    val activeRingingAlarm by mainViewModel.activeRingingAlarm.collectAsStateWithLifecycle()
    val availableSounds by mainViewModel.availableSounds.collectAsStateWithLifecycle()
    val statusMessage by mainViewModel.statusMessage.collectAsStateWithLifecycle()

    val editorState by editorViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            mainViewModel.clearMessage()
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val topLevelTabs = remember {
        listOf(
            TopLevelTab(WhereAlarmRoute.Dashboard, "Home", Icons.Filled.Dashboard),
            TopLevelTab(WhereAlarmRoute.SavedAlarms, "Alarms", Icons.Filled.NotificationsActive),
            TopLevelTab(WhereAlarmRoute.History, "History", Icons.Filled.History),
            TopLevelTab(WhereAlarmRoute.Settings, "Settings", Icons.Filled.Settings)
        )
    }

    val showBottomBar = topLevelTabs.any { tab ->
        currentDestination?.hasRoute(tab.route::class) == true
    }

    val openActiveAlarmScreen: () -> Unit = {
        val active = activeRingingAlarm
        if (active != null) {
            val intent = Intent(context, AlarmActivity::class.java).apply {
                putExtra(AlarmNotifier.EXTRA_ALARM_ID, active.alarmId)
                putExtra(AlarmNotifier.EXTRA_HISTORY_ID, active.historyId)
                putExtra(AlarmNotifier.EXTRA_ALARM_NAME, active.alarmName)
                putExtra(AlarmNotifier.EXTRA_ALARM_ADDRESS, active.address)
                putExtra(AlarmNotifier.EXTRA_SOUND_KEY, active.soundKey)
                putExtra(AlarmNotifier.EXTRA_VIBRATE, active.vibrateEnabled)
                putExtra(AlarmNotifier.EXTRA_IS_SIMULATED, active.isSimulated)
                putExtra(AlarmNotifier.EXTRA_SNOOZE_MINUTES, active.snoozeMinutes)
            }
            context.startActivity(intent)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = NavyCanvas,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = NavySurface,
                    contentColor = Color.White
                ) {
                    topLevelTabs.forEach { tab ->
                        val selected = currentDestination?.hasRoute(tab.route::class) == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(WhereAlarmRoute.Dashboard) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(imageVector = tab.icon, contentDescription = tab.label)
                            },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = AlarmOrange,
                                selectedTextColor = AlarmOrange,
                                indicatorColor = AlarmOrangeContainer,
                                unselectedIconColor = TextMuted,
                                unselectedTextColor = TextMuted
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = WhereAlarmRoute.Splash,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable<WhereAlarmRoute.Splash> {
                SplashScreen(
                    onboardingCompleted = preferences.onboardingCompleted,
                    hasRequiredPermissions = systemSnapshot.hasRequiredGeofencePermissions,
                    onNavigateToOnboarding = {
                        navController.navigate(WhereAlarmRoute.Onboarding) {
                            popUpTo<WhereAlarmRoute.Splash> { inclusive = true }
                        }
                    },
                    onNavigateToPermissions = {
                        navController.navigate(WhereAlarmRoute.Permissions) {
                            popUpTo<WhereAlarmRoute.Splash> { inclusive = true }
                        }
                    },
                    onNavigateToDashboard = {
                        navController.navigate(WhereAlarmRoute.Dashboard) {
                            popUpTo<WhereAlarmRoute.Splash> { inclusive = true }
                        }
                    }
                )
            }

            composable<WhereAlarmRoute.Onboarding> {
                OnboardingScreen(
                    onContinue = {
                        mainViewModel.completeOnboarding()
                        navController.navigate(WhereAlarmRoute.Permissions) {
                            popUpTo<WhereAlarmRoute.Onboarding> { inclusive = true }
                        }
                    }
                )
            }

            composable<WhereAlarmRoute.Permissions> {
                val canGoBack = navController.previousBackStackEntry != null
                PermissionSetupScreen(
                    snapshot = systemSnapshot,
                    canNavigateBack = canGoBack,
                    onRefreshSnapshot = { mainViewModel.refreshSystemSnapshot() },
                    onResyncGeofences = { mainViewModel.resyncGeofences() },
                    onBack = { navController.popBackStack() },
                    onContinueToDashboard = {
                        navController.navigate(WhereAlarmRoute.Dashboard) {
                            popUpTo(navController.graph.findStartDestination().id) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable<WhereAlarmRoute.Dashboard> {
                LaunchedEffect(Unit) {
                    mainViewModel.refreshSystemSnapshot(fetchLocationToo = true)
                }
                DashboardScreen(
                    alarms = alarms,
                    recentHistory = recentHistory,
                    preferences = preferences,
                    monitoringState = monitoringState,
                    systemSnapshot = systemSnapshot,
                    gpsReading = gpsReading,
                    nextDestination = nextDestination,
                    activeRingingAlarm = activeRingingAlarm,
                    soundNameProvider = { mainViewModel.getSoundDisplayName(it) },
                    onCreateAlarmClick = {
                        editorViewModel.resetForNew()
                        navController.navigate(WhereAlarmRoute.CreateAlarm(null))
                    },
                    onEditAlarmClick = { id ->
                        editorViewModel.initialize(id)
                        navController.navigate(WhereAlarmRoute.CreateAlarm(id))
                    },
                    onToggleAlarm = { alarm, enabled ->
                        mainViewModel.toggleAlarmEnabled(alarm, enabled)
                    },
                    onTestAlarm = { alarm ->
                        mainViewModel.triggerTestAlarm(alarm)
                    },
                    onOpenPermissions = { navController.navigate(WhereAlarmRoute.Permissions) },
                    onOpenSavedAlarms = { navController.navigate(WhereAlarmRoute.SavedAlarms) },
                    onOpenHistory = { navController.navigate(WhereAlarmRoute.History) },
                    onOpenSettings = { navController.navigate(WhereAlarmRoute.Settings) },
                    onOpenDiagnostics = { navController.navigate(WhereAlarmRoute.Diagnostics) },
                    onOpenActiveAlarm = openActiveAlarmScreen,
                    onRefreshGpsAndSync = {
                        mainViewModel.refreshSystemSnapshot(fetchLocationToo = true)
                        mainViewModel.resyncGeofences()
                    }
                )
            }

            composable<WhereAlarmRoute.CreateAlarm> { backStackEntry ->
                val route = backStackEntry.toRoute<WhereAlarmRoute.CreateAlarm>()
                LaunchedEffect(route.alarmId) {
                    editorViewModel.initialize(route.alarmId)
                }
                CreateAlarmScreen(
                    uiState = editorState,
                    isEditing = route.alarmId != null,
                    onBack = { navController.popBackStack() },
                    onOpenMapPicker = { navController.navigate(WhereAlarmRoute.MapPicker) },
                    onNameChange = editorViewModel::updateName,
                    onAddressChange = editorViewModel::updateAddress,
                    onSearchQueryChange = editorViewModel::updateSearchQuery,
                    onSearchSubmit = editorViewModel::searchPlaces,
                    onSelectSearchResult = editorViewModel::selectPlace,
                    onUseCurrentGps = editorViewModel::useCurrentGpsLocation,
                    onManualCoordsChange = editorViewModel::updateManualCoordinates,
                    onApplyManualCoords = editorViewModel::applyManualCoordinatesWithReverseGeocode,
                    onRadiusChange = editorViewModel::updateRadius,
                    onSoundSelect = editorViewModel::updateSound,
                    onPreviewSound = editorViewModel::previewSelectedSound,
                    onStopPreview = editorViewModel::stopSoundPreview,
                    onVibrationChange = editorViewModel::updateVibration,
                    onRepeatChange = editorViewModel::updateRepeat,
                    onDwellChange = editorViewModel::updateDwellTransition,
                    onLoiteringDelayChange = editorViewModel::updateLoiteringDelay,
                    onEnabledChange = editorViewModel::updateEnabled,
                    onSaveClick = {
                        editorViewModel.saveAlarm { syncResult ->
                            mainViewModel.refreshSystemSnapshot(fetchLocationToo = false)
                            mainViewModel.postStatusMessage(syncResult.message)
                            navController.popBackStack()
                        }
                    }
                )
            }

            composable<WhereAlarmRoute.MapPicker> {
                MapLocationPickerScreen(
                    uiState = editorState,
                    hasLocationPermission = systemSnapshot.hasFineLocation || systemSnapshot.hasCoarseLocation,
                    onBack = { navController.popBackStack() },
                    onSearchQueryChange = editorViewModel::updateSearchQuery,
                    onSearchSubmit = editorViewModel::searchPlaces,
                    onSelectSearchResult = editorViewModel::selectPlace,
                    onSelectMapPoint = editorViewModel::selectMapPoint,
                    onRadiusChange = editorViewModel::updateRadius,
                    onUseCurrentGps = editorViewModel::useCurrentGpsLocation,
                    onConfirmLocation = { navController.popBackStack() }
                )
            }

            composable<WhereAlarmRoute.SavedAlarms> {
                SavedAlarmsScreen(
                    alarms = alarms,
                    soundNameProvider = { mainViewModel.getSoundDisplayName(it) },
                    historyForAlarmProvider = { id -> mainViewModel.observeHistoryForAlarm(id) },
                    onCreateAlarm = {
                        editorViewModel.resetForNew()
                        navController.navigate(WhereAlarmRoute.CreateAlarm(null))
                    },
                    onEditAlarm = { id ->
                        editorViewModel.initialize(id)
                        navController.navigate(WhereAlarmRoute.CreateAlarm(id))
                    },
                    onToggleAlarm = mainViewModel::toggleAlarmEnabled,
                    onDeleteAlarm = mainViewModel::deleteAlarm,
                    onTestAlarm = { mainViewModel.triggerTestAlarm(it) }
                )
            }

            composable<WhereAlarmRoute.History> {
                AlarmHistoryScreen(
                    history = allHistory,
                    onClearHistory = mainViewModel::clearHistory
                )
            }

            composable<WhereAlarmRoute.Settings> {
                LaunchedEffect(Unit) {
                    mainViewModel.refreshSystemSnapshot(fetchLocationToo = false)
                }
                SettingsScreen(
                    preferences = preferences,
                    availableSounds = availableSounds,
                    systemSnapshot = systemSnapshot,
                    onSelectDefaultSound = mainViewModel::updateDefaultSound,
                    onPreviewSound = mainViewModel::previewSound,
                    onVibrationChange = mainViewModel::updateDefaultVibration,
                    onSnoozeDurationChange = mainViewModel::updateSnoozeDuration,
                    onDefaultRadiusChange = mainViewModel::updateDefaultRadius,
                    onTestAlarmClick = { mainViewModel.triggerTestAlarm(null) },
                    onOpenPermissions = { navController.navigate(WhereAlarmRoute.Permissions) },
                    onOpenDiagnostics = { navController.navigate(WhereAlarmRoute.Diagnostics) }
                )
            }

            composable<WhereAlarmRoute.Diagnostics> {
                LaunchedEffect(Unit) {
                    mainViewModel.refreshSystemSnapshot(fetchLocationToo = true)
                }
                DiagnosticsScreen(
                    alarms = alarms,
                    preferences = preferences,
                    monitoringState = monitoringState,
                    systemSnapshot = systemSnapshot,
                    gpsReading = gpsReading,
                    gpsError = gpsError,
                    isFetchingGps = isFetchingGps,
                    onBack = { navController.popBackStack() },
                    onRefreshGps = mainViewModel::refreshGpsFix,
                    onResyncGeofences = mainViewModel::resyncGeofences,
                    onToggleDeveloperTesting = mainViewModel::setDeveloperTestingMode,
                    onTestAudioOnly = { mainViewModel.previewSound(preferences.defaultSoundKey) },
                    onTestNotificationOnly = mainViewModel::sendTestNotificationOnly,
                    onSimulateGeofenceArrival = mainViewModel::simulateGeofenceEntry
                )
            }
        }
    }
}
