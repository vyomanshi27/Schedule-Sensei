package com.example.schedulesensei.data.local

import androidx.room.*
import com.example.schedulesensei.data.model.EventStatus
import com.example.schedulesensei.data.model.ScheduleEvent
import com.example.schedulesensei.data.model.ParsedEventLog
import kotlinx.coroutines.flow.Flow

@Dao
interface EventDao {
    // Existing queries for ScheduleEvent
    @Query("SELECT * FROM events ORDER BY startTime ASC")
    fun getAllEvents(): Flow<List<ScheduleEvent>>

    @Query("SELECT * FROM events WHERE status = :status ORDER BY createdAt DESC")
    fun getEventsByStatus(status: EventStatus): Flow<List<ScheduleEvent>>

    @Query("SELECT * FROM events WHERE startTime >= :start AND startTime <= :end")
    fun getEventsInRange(start: Long, end: Long): Flow<List<ScheduleEvent>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: ScheduleEvent): Long

    @Update
    suspend fun updateEvent(event: ScheduleEvent)

    @Delete
    suspend fun deleteEvent(event: ScheduleEvent)

    @Query("DELETE FROM events WHERE status = 'CONFIRMED' AND startTime < :threshold")
    suspend fun deleteOldConfirmedEvents(threshold: Long)

    // Queries for ParsedEventLog
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEventLog(log: ParsedEventLog): Long

    @Query("SELECT * FROM event_logs ORDER BY timestamp DESC")
    fun getAllEventLogs(): Flow<List<ParsedEventLog>>

    @Query("DELETE FROM event_logs WHERE id = :id")
    suspend fun deleteEventLogById(id: Long)

    @Query("DELETE FROM event_logs")
    suspend fun deleteAllEventLogs()
}