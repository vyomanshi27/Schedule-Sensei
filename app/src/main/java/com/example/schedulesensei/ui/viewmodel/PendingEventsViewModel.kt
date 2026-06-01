package com.example.schedulesensei.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.schedulesensei.data.model.EventStatus
import com.example.schedulesensei.data.model.ParsedEventLog
import com.example.schedulesensei.data.model.ScheduleEvent
import com.example.schedulesensei.data.repository.EventRepository
import com.example.schedulesensei.data.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PendingEventsViewModel @Inject constructor(
    private val repository: EventRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private var lastAddedEvent: ScheduleEvent? = null

    val pendingEvents: StateFlow<List<ScheduleEvent>> = repository.pendingEvents.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun addEvent(event: ScheduleEvent) {
        viewModelScope.launch {
            val calendarId = repository.addEventToCalendar(event)
            val updatedEvent = event.copy(status = EventStatus.CONFIRMED, calendarEventId = calendarId)
            repository.updateEvent(updatedEvent)
            lastAddedEvent = updatedEvent
            
            repository.insertLog(ParsedEventLog(
                originalMessage = event.originalText,
                source = event.source,
                parsedTitle = event.title,
                parsedDate = "", // Format as needed
                parsedTime = "", 
                parsedLocation = event.location,
                confidenceScore = event.confidence,
                wasAutoAdded = false,
                wasUserAdded = true,
                wasDismissed = false
            ))
        }
    }

    fun undoLastAdd() {
        viewModelScope.launch {
            lastAddedEvent?.let { event ->
                event.calendarEventId?.let { repository.removeEventFromCalendar(it) }
                repository.updateEvent(event.copy(status = EventStatus.PENDING, calendarEventId = null))
                lastAddedEvent = null
            }
        }
    }

    fun dismissEvent(event: ScheduleEvent) {
        viewModelScope.launch {
            repository.updateEvent(event.copy(status = EventStatus.DISMISSED))
            
            repository.insertLog(ParsedEventLog(
                originalMessage = event.originalText,
                source = event.source,
                parsedTitle = event.title,
                parsedDate = "",
                parsedTime = "",
                parsedLocation = event.location,
                confidenceScore = event.confidence,
                wasAutoAdded = false,
                wasUserAdded = false,
                wasDismissed = true
            ))
        }
    }

    fun updateEvent(event: ScheduleEvent) {
        viewModelScope.launch {
            repository.updateEvent(event)
        }
    }
}
