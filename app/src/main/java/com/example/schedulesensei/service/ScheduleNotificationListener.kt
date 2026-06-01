package com.example.schedulesensei.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.schedulesensei.data.model.EventStatus
import com.example.schedulesensei.data.model.ParsedEventLog
import com.example.schedulesensei.data.model.ScheduleEvent
import com.example.schedulesensei.data.repository.EventRepository
import com.example.schedulesensei.data.repository.SettingsRepository
import com.example.schedulesensei.nlp.NlpExtractor
import com.example.schedulesensei.util.NotificationHelper
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import javax.inject.Inject

@AndroidEntryPoint
class ScheduleNotificationListener : NotificationListenerService() {

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    
    @Inject lateinit var repository: EventRepository
    @Inject lateinit var nlpExtractor: NlpExtractor
    @Inject lateinit var settings: SettingsRepository

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val packageName = sbn.packageName
        if (packageName !in listOf("com.whatsapp", "com.google.android.gm", "com.google.android.apps.messaging")) return

        val extras = sbn.notification.extras
        val title = extras.getString(Notification.EXTRA_TITLE) ?: ""
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: ""
        val content = "$title $text"

        serviceScope.launch {
            val threshold = settings.confidenceThreshold.first()
            val extractedEvents = nlpExtractor.extractEvents(content, getSourceName(packageName))
            
            extractedEvents.forEach { event ->
                // Improvement 6: Conflict Detection
                val conflictTitle = repository.checkCalendarConflict(
                    event.startTime, 
                    event.endTime ?: (event.startTime + 3600000)
                )
                
                val finalEvent = if (conflictTitle != null) {
                    // Downgrade to pending if conflict found
                    event.copy(
                        status = EventStatus.PENDING,
                        timezoneWarning = "⚠️ Conflict with existing event: $conflictTitle"
                    )
                } else if (event.confidence >= threshold) {
                    event.copy(status = EventStatus.CONFIRMED)
                } else {
                    event.copy(status = EventStatus.PENDING)
                }

                val id = repository.insertEvent(finalEvent)
                val savedEvent = finalEvent.copy(id = id)

                if (savedEvent.status == EventStatus.CONFIRMED) {
                    val calId = repository.addEventToCalendar(savedEvent)
                    val fullySavedEvent = savedEvent.copy(calendarEventId = calId)
                    repository.updateEvent(fullySavedEvent)
                    repository.insertLog(createLog(fullySavedEvent, auto = true))
                    
                    // Improvement 7: Trigger Undo Snackbar in UI
                    repository.notifyAutoAdd(fullySavedEvent)
                    
                    NotificationHelper.showAutoAddedNotification(this@ScheduleNotificationListener, fullySavedEvent)
                } else {
                    repository.insertLog(createLog(savedEvent, auto = false))
                    NotificationHelper.showPendingReviewNotification(this@ScheduleNotificationListener, savedEvent)
                }
            }
        }
    }

    private fun getSourceName(pkg: String) = when(pkg) {
        "com.whatsapp" -> "WhatsApp"
        "com.google.android.gm" -> "Gmail"
        else -> "SMS"
    }

    private fun createLog(event: ScheduleEvent, auto: Boolean) = ParsedEventLog(
        originalMessage = event.originalText,
        source = event.source,
        parsedTitle = event.title,
        parsedDate = "", 
        parsedTime = "", 
        parsedLocation = event.location,
        confidenceScore = event.confidence,
        wasAutoAdded = auto,
        wasUserAdded = !auto && event.status == EventStatus.CONFIRMED,
        wasDismissed = event.status == EventStatus.DISMISSED
    )

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}
