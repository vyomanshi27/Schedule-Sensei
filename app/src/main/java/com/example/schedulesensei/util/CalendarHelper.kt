package com.example.schedulesensei.util

import android.content.ContentValues
import android.content.Context
import android.provider.CalendarContract
import com.example.schedulesensei.data.model.ScheduleEvent
import java.util.*

class CalendarHelper(private val context: Context) {

    fun addEventToCalendar(event: ScheduleEvent): Long? {
        val cr = context.contentResolver
        val values = ContentValues().apply {
            put(CalendarContract.Events.DTSTART, event.startTime)
            put(CalendarContract.Events.DTEND, event.endTime ?: (event.startTime + 3600000)) // Default 1 hour
            put(CalendarContract.Events.TITLE, event.title)
            put(CalendarContract.Events.DESCRIPTION, "Added by Schedule Sensei\nSource: ${event.source}\nOriginal: ${event.originalText}")
            put(CalendarContract.Events.EVENT_LOCATION, event.location ?: "")
            put(CalendarContract.Events.CALENDAR_ID, getPrimaryCalendarId() ?: 1)
            put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
        }

        return try {
            val uri = cr.insert(CalendarContract.Events.CONTENT_URI, values)
            val eventId = uri?.lastPathSegment?.toLong()
            
            if (eventId != null) {
                // Add a 15-minute reminder
                val reminderValues = ContentValues().apply {
                    put(CalendarContract.Reminders.MINUTES, 15)
                    put(CalendarContract.Reminders.EVENT_ID, eventId)
                    put(CalendarContract.Reminders.METHOD, CalendarContract.Reminders.METHOD_ALERT)
                }
                cr.insert(CalendarContract.Reminders.CONTENT_URI, reminderValues)
            }
            eventId
        } catch (e: SecurityException) {
            e.printStackTrace()
            null
        }
    }

    private fun getPrimaryCalendarId(): Long? {
        val projection = arrayOf(CalendarContract.Calendars._ID)
        val selection = "${CalendarContract.Calendars.IS_PRIMARY} = 1"
        val cursor = context.contentResolver.query(
            CalendarContract.Calendars.CONTENT_URI,
            projection,
            selection,
            null,
            null
        )
        return cursor?.use {
            if (it.moveToFirst()) it.getLong(0) else null
        }
    }
}