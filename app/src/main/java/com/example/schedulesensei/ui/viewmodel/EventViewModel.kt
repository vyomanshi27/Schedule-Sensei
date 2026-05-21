package com.example.schedulesensei.ui.viewmodel

import android.app.Application
import androidx.lifecycle.*
import com.example.schedulesensei.data.local.AppDatabase
import com.example.schedulesensei.data.model.EventStatus
import com.example.schedulesensei.data.model.ScheduleEvent
import com.example.schedulesensei.data.repository.EventRepository
import com.example.schedulesensei.util.CalendarHelper
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class EventViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: EventRepository
    private val calendarHelper: CalendarHelper

    val pendingEvents: StateFlow<List<ScheduleEvent>>
    val allEvents: StateFlow<List<ScheduleEvent>>

    init {
        val eventDao = AppDatabase.getDatabase(application).eventDao()
        repository = EventRepository(eventDao)
        calendarHelper = CalendarHelper(application)

        pendingEvents = repository.pendingEvents.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        allEvents = repository.allEvents.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    fun confirmEvent(event: ScheduleEvent) {
        viewModelScope.launch {
            val calId = calendarHelper.addEventToCalendar(event)
            repository.update(event.copy(status = EventStatus.CONFIRMED, calendarEventId = calId))
        }
    }

    fun dismissEvent(event: ScheduleEvent) {
        viewModelScope.launch {
            repository.update(event.copy(status = EventStatus.DISMISSED))
        }
    }

    fun updateEvent(event: ScheduleEvent) {
        viewModelScope.launch {
            repository.update(event)
        }
    }

    fun deleteEvent(event: ScheduleEvent) {
        viewModelScope.launch {
            repository.delete(event)
        }
    }
}