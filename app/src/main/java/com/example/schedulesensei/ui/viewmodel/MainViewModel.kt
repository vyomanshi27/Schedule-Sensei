package com.example.schedulesensei.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.schedulesensei.data.model.ScheduleEvent
import com.example.schedulesensei.data.repository.EventRepository
import com.example.schedulesensei.data.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val eventRepository: EventRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    val autoAddEvents = eventRepository.autoAddEvents
    val showUndoSnackbar = settingsRepository.showUndoSnackbar.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(), true
    )

    fun undoAutoAdd(event: ScheduleEvent) {
        viewModelScope.launch {
            event.calendarEventId?.let { 
                eventRepository.removeEventFromCalendar(it)
                eventRepository.updateEvent(event.copy(calendarEventId = null, status = com.example.schedulesensei.data.model.EventStatus.PENDING))
            }
        }
    }
}
