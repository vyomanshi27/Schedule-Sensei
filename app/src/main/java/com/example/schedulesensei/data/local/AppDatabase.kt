package com.example.schedulesensei.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.schedulesensei.data.model.ScheduleEvent
import com.example.schedulesensei.data.model.ParsedEventLog

@Database(entities = [ScheduleEvent::class, ParsedEventLog::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun eventDao(): EventDao
}