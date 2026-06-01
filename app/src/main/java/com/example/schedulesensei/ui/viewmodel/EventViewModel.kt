package com.example.schedulesensei.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.schedulesensei.data.model.EventStatus
import com.example.schedulesensei.data.model.ScheduleEvent
import com.example.schedulesensei.data.repository.EventRepository
import com.example.schedulesensei.util.CalendarHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Modernized EventViewModel using Hilt and EventRepository.
 * This ViewModel serves as a unified entry point for events in the app.
 */
@HiltViewModel
class EventViewModel @Inject constructor(
    private val repository: EventRepository,
    private val calendarHelper: CalendarHelper
) : ViewModel() {

    val pendingEvents: StateFlow<List<ScheduleEvent>> = repository.pendingEvents.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val allEvents: StateFlow<List<ScheduleEvent>> = repository.allEvents.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun confirmEvent(event: ScheduleEvent) {
        viewModelScope.launch {
            val calId = repository.addEventToCalendar(event)
            repository.updateEvent(event.copy(status = EventStatus.CONFIRMED, calendarEventId = calId))
        }
    }

    fun dismissEvent(event: ScheduleEvent) {
        viewModelScope.launch {
            repository.updateEvent(event.copy(status = EventStatus.DISMISSED))
        }
    }

    fun updateEvent(event: ScheduleEvent) {
        viewModelScope.launch {
            repository.updateEvent(event)
        }
    }

    fun deleteEvent(event: ScheduleEvent) {
        viewModelScope.launch {
            event.calendarEventId?.let { repository.removeEventFromCalendar(it) }
            repository.deleteEvent(event)
        }
    }
}
