package com.example.schedulesensei.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "events")
data class ScheduleEvent(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val startTime: Long, // Epoch millis
    val endTime: Long? = null,
    val location: String? = null,
    val originalText: String,
    val source: String, // "SMS", "WhatsApp", "Gmail", "Manual"
    val confidence: Float,
    val status: EventStatus = EventStatus.PENDING,
    val calendarEventId: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

enum class EventStatus {
    PENDING,
    CONFIRMED,
    DISMISSED
}