package com.example.schedulesensei.data.repository

import com.example.schedulesensei.data.local.EventDao
import com.example.schedulesensei.data.model.EventStatus
import com.example.schedulesensei.data.model.ScheduleEvent
import kotlinx.coroutines.flow.Flow

class EventRepository(private val eventDao: EventDao) {
    val allEvents: Flow<List<ScheduleEvent>> = eventDao.getAllEvents()
    val pendingEvents: Flow<List<ScheduleEvent>> = eventDao.getEventsByStatus(EventStatus.PENDING)

    suspend fun insert(event: ScheduleEvent): Long {
        return eventDao.insertEvent(event)
    }

    suspend fun update(event: ScheduleEvent) {
        eventDao.updateEvent(event)
    }

    suspend fun delete(event: ScheduleEvent) {
        eventDao.deleteEvent(event)
    }

    suspend fun cleanup(threshold: Long) {
        eventDao.deleteOldConfirmedEvents(threshold)
    }
}