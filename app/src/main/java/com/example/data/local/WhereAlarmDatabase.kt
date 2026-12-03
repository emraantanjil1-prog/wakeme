package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [LocationAlarmEntity::class, AlarmHistoryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class WhereAlarmDatabase : RoomDatabase() {
    abstract fun locationAlarmDao(): LocationAlarmDao
    abstract fun alarmHistoryDao(): AlarmHistoryDao

    companion object {
        @Volatile
        private var instance: WhereAlarmDatabase? = null

        fun getInstance(context: Context): WhereAlarmDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    WhereAlarmDatabase::class.java,
                    "where_alarm_db"
                ).build().also { instance = it }
            }
        }
    }
}
