package com.example.schedulesensei.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "events")
data class ScheduleEvent(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val startTime: Long,
    val endTime: Long? = null,
    val location: String? = null,
    val originalText: String,
    val source: String,
    val confidence: Float,
    val status: EventStatus = EventStatus.PENDING,
    val calendarEventId: Long? = null,
    val timezoneWarning: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    
    // Improvement 2, 3, 4, 5
    val isRecurring: Boolean = false,
    val rRule: String? = null,
    val isAlternate: Boolean = false,
    val alternateGroupId: String? = null,
    val timezone: String? = null,
    val systemNote: String? = null, // Stores conflict or timezone warnings
    val durationMillis: Long? = null
)

enum class EventStatus {
    PENDING, CONFIRMED, DISMISSED
}

@Entity(tableName = "event_logs")
data class ParsedEventLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val originalMessage: String,
    val source: String,
    val parsedTitle: String,
    val parsedDate: String,
    val parsedTime: String,
    val parsedLocation: String?,
    val confidenceScore: Float,
    val wasAutoAdded: Boolean,
    val wasUserAdded: Boolean,
    val wasDismissed: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)
