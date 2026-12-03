package com.example

import android.app.Application
import com.example.alarm.AlarmNotifier
import com.example.alarm.AlarmPlaybackController
import com.example.alarm.AlarmSoundCatalog
import com.example.data.local.SettingsDataStore
import com.example.data.local.WhereAlarmDatabase
import com.example.data.repository.AlarmRepository
import com.example.geofence.GeofenceCoordinator
import com.example.location.LocationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
    val database: WhereAlarmDatabase by lazy { WhereAlarmDatabase.getInstance(application) }
    val settingsDataStore: SettingsDataStore by lazy { SettingsDataStore(application) }
    val repository: AlarmRepository by lazy {
        AlarmRepository(
            alarmDao = database.locationAlarmDao(),
            historyDao = database.alarmHistoryDao()
        )
    }
    val soundCatalog: AlarmSoundCatalog by lazy { AlarmSoundCatalog(application) }
    val alarmPlaybackController: AlarmPlaybackController by lazy {
        AlarmPlaybackController(application, soundCatalog)
    }
    val alarmNotifier: AlarmNotifier by lazy { AlarmNotifier(application) }
    val geofenceCoordinator: GeofenceCoordinator by lazy {
        GeofenceCoordinator(application, repository)
    }
    val locationHelper: LocationHelper by lazy { LocationHelper(application) }
}

class WhereAlarmApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.alarmNotifier.ensureNotificationChannel()

        // Re-sync persisted enabled geofences upon app process recreation
        appScope.launch {
            container.geofenceCoordinator.resyncFromDatabase()
        }
    }
}
