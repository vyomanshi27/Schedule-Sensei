package com.example.schedulesensei.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.schedulesensei.data.model.EventStatus
import com.example.schedulesensei.data.model.ScheduleEvent
import com.example.schedulesensei.data.repository.EventRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ScheduleViewModel @Inject constructor(
    private val repository: EventRepository
) : ViewModel() {

    private val _selectedDate = MutableStateFlow(System.currentTimeMillis())
    val selectedDate: StateFlow<Long> = _selectedDate.asStateFlow()

    // Combined stream of local events (Confirmed + Pending) and System events
    val calendarEvents: StateFlow<List<ScheduleEvent>> = combine(
        repository.allEvents,
        flow { 
            // Emit system events. In a real app, you might want to refresh this periodically
            emit(repository.getSystemCalendarEvents()) 
        }
    ) { localEvents, systemEvents ->
        (localEvents.filter { it.status != EventStatus.DISMISSED } + systemEvents)
            .sortedBy { it.startTime }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun selectDate(millis: Long) {
        _selectedDate.value = millis
    }

    fun deleteEvent(event: ScheduleEvent) {
        viewModelScope.launch {
            if (event.source != "Google Calendar") {
                event.calendarEventId?.let { repository.removeEventFromCalendar(it) }
                repository.deleteEvent(event)
            }
        }
    }
}
