package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AlarmHistoryEntity
import com.example.data.local.LocationAlarmEntity
import com.example.data.local.WhereAlarmDatabase
import com.example.data.repository.AlarmRepository
import com.example.ui.components.formatRadius
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

    @Test
    fun `app name matches Where Alarm`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Where Alarm", context.getString(R.string.app_name))
    }

    @Test
    fun `radius formatting handles meters and kilometers`() {
        assertEquals("100 m", formatRadius(100f))
        assertEquals("500 m", formatRadius(500f))
        assertEquals("1 km", formatRadius(1000f))
        assertEquals("2 km", formatRadius(2000f))
    }

    @Test
    fun `room repository persists alarm enforces min radius and marks one-time trigger`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, WhereAlarmDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = AlarmRepository(db.locationAlarmDao(), db.alarmHistoryDao())

            val alarm = LocationAlarmEntity(
                id = "dhaka-univ-1",
                name = "Dhaka University",
                address = "Shahbag, Dhaka",
                latitude = 23.7339,
                longitude = 90.3929,
                radiusMeters = 40f, // below 100m minimum -> coerced to 100m
                repeatEnabled = false,
                isEnabled = true
            )
            repo.saveAlarm(alarm)

            val loaded = repo.getAlarmById("dhaka-univ-1")!!
            assertEquals(LocationAlarmEntity.MIN_RADIUS_METERS, loaded.radiusMeters)
            assertTrue(loaded.isEnabled)
            assertFalse(loaded.hasTriggered)

            // Simulate arrival trigger on one-time alarm -> marks triggered and disables
            repo.markAlarmTriggered("dhaka-univ-1", 123456L)
            val afterTrigger = repo.getAlarmById("dhaka-univ-1")!!
            assertTrue(afterTrigger.hasTriggered)
            assertFalse(afterTrigger.isEnabled)

            repo.recordHistory(
                AlarmHistoryEntity(
                    alarmId = afterTrigger.id,
                    alarmName = afterTrigger.name,
                    address = afterTrigger.address,
                    latitude = afterTrigger.latitude,
                    longitude = afterTrigger.longitude,
                    radiusMeters = afterTrigger.radiusMeters,
                    isSimulated = false
                )
            )
            val history = repo.allHistory.first()
            assertEquals(1, history.size)
            assertFalse(history.first().isSimulated)
        } finally {
            db.close()
        }
    }
}
