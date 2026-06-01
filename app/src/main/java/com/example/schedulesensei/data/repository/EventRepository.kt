package com.example.schedulesensei.data.repository

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.provider.CalendarContract
import com.example.schedulesensei.data.local.EventDao
import com.example.schedulesensei.data.model.EventStatus
import com.example.schedulesensei.data.model.ParsedEventLog
import com.example.schedulesensei.data.model.ScheduleEvent
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EventRepository @Inject constructor(
    private val eventDao: EventDao,
    @ApplicationContext private val context: Context
) {
    val allEvents: Flow<List<ScheduleEvent>> = eventDao.getAllEvents()
    val pendingEvents: Flow<List<ScheduleEvent>> = eventDao.getEventsByStatus(EventStatus.PENDING)
    val eventLogs: Flow<List<ParsedEventLog>> = eventDao.getAllEventLogs()

    private val _autoAddEvents = MutableSharedFlow<ScheduleEvent>()
    val autoAddEvents = _autoAddEvents.asSharedFlow()

    suspend fun insertEvent(event: ScheduleEvent) = eventDao.insertEvent(event)
    suspend fun updateEvent(event: ScheduleEvent) = eventDao.updateEvent(event)
    suspend fun deleteEvent(event: ScheduleEvent) = eventDao.deleteEvent(event)
    
    suspend fun insertLog(log: ParsedEventLog) = eventDao.insertEventLog(log)
    suspend fun clearHistory() = eventDao.deleteAllEventLogs()
    suspend fun deleteLog(id: Long) = eventDao.deleteEventLogById(id)

    suspend fun notifyAutoAdd(event: ScheduleEvent) = _autoAddEvents.emit(event)

    fun checkCalendarConflict(startTime: Long, endTime: Long): String? {
        val projection = arrayOf(CalendarContract.Instances.TITLE)
        val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(builder, startTime)
        ContentUris.appendId(builder, endTime)

        return try {
            context.contentResolver.query(builder.build(), projection, null, null, null)?.use {
                if (it.moveToFirst()) it.getString(0) else null
            }
        } catch (e: Exception) { null }
    }

    fun getSystemCalendarEvents(): List<ScheduleEvent> {
        val events = mutableListOf<ScheduleEvent>()
        val projection = arrayOf(
            CalendarContract.Events._ID,
            CalendarContract.Events.TITLE,
            CalendarContract.Events.DTSTART,
            CalendarContract.Events.DTEND,
            CalendarContract.Events.EVENT_LOCATION
        )
        
        val now = System.currentTimeMillis()
        val end = now + (30 * 24 * 60 * 60 * 1000L) // Next 30 days
        val selection = "${CalendarContract.Events.DTSTART} >= ? AND ${CalendarContract.Events.DTSTART} <= ?"
        val selectionArgs = arrayOf(now.toString(), end.toString())

        try {
            context.contentResolver.query(
                CalendarContract.Events.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                "${CalendarContract.Events.DTSTART} ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(CalendarContract.Events._ID)
                val titleIdx = cursor.getColumnIndex(CalendarContract.Events.TITLE)
                val startIdx = cursor.getColumnIndex(CalendarContract.Events.DTSTART)
                val endIdx = cursor.getColumnIndex(CalendarContract.Events.DTEND)
                val locIdx = cursor.getColumnIndex(CalendarContract.Events.EVENT_LOCATION)

                while (cursor.moveToNext()) {
                    events.add(ScheduleEvent(
                        id = cursor.getLong(idIdx),
                        title = cursor.getString(titleIdx) ?: "Untitled",
                        startTime = cursor.getLong(startIdx),
                        endTime = cursor.getLong(endIdx),
                        location = cursor.getString(locIdx),
                        originalText = "System Calendar",
                        source = "Google Calendar",
                        confidence = 1.0f,
                        status = EventStatus.CONFIRMED
                    ))
                }
            }
        } catch (e: SecurityException) { }
        return events
    }

    fun addEventToCalendar(event: ScheduleEvent): Long? {
        val values = ContentValues().apply {
            put(CalendarContract.Events.DTSTART, event.startTime)
            put(CalendarContract.Events.DTEND, event.endTime ?: (event.startTime + 3600000))
            put(CalendarContract.Events.TITLE, event.title)
            put(CalendarContract.Events.DESCRIPTION, "Added by Schedule Sensei\nSource: ${event.source}")
            put(CalendarContract.Events.EVENT_LOCATION, event.location ?: "")
            put(CalendarContract.Events.CALENDAR_ID, 1)
            put(CalendarContract.Events.EVENT_TIMEZONE, event.timezone ?: TimeZone.getDefault().id)
            if (event.isRecurring && event.rRule != null) {
                put(CalendarContract.Events.RRULE, event.rRule)
            }
        }
        return try {
            context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)?.lastPathSegment?.toLong()
        } catch (e: SecurityException) { null }
    }

    fun removeEventFromCalendar(calendarEventId: Long) {
        val deleteUri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, calendarEventId)
        context.contentResolver.delete(deleteUri, null, null)
    }
}
