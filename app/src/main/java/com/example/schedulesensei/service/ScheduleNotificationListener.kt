package com.example.schedulesensei.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.schedulesensei.data.local.AppDatabase
import com.example.schedulesensei.data.model.EventStatus
import com.example.schedulesensei.data.model.ScheduleEvent
import com.example.schedulesensei.data.repository.EventRepository
import com.example.schedulesensei.nlp.NlpExtractor
import com.example.schedulesensei.util.AlarmHelper
import com.example.schedulesensei.util.CalendarHelper
import com.example.schedulesensei.util.NotificationHelper
import com.example.schedulesensei.util.TtsHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class ScheduleNotificationListener : NotificationListenerService() {

    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.IO + serviceJob)
    
    private lateinit var repository: EventRepository
    private lateinit var nlpExtractor: NlpExtractor
    private lateinit var calendarHelper: CalendarHelper
    private lateinit var alarmHelper: AlarmHelper
    private lateinit var ttsHelper: TtsHelper

    override fun onCreate() {
        super.onCreate()
        val database = AppDatabase.getDatabase(this)
        repository = EventRepository(database.eventDao())
        nlpExtractor = NlpExtractor(this)
        calendarHelper = CalendarHelper(this)
        alarmHelper = AlarmHelper(this)
        ttsHelper = TtsHelper(this)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val packageName = sbn.packageName
        if (packageName != "com.whatsapp" && packageName != "com.google.android.gm" && packageName != "com.google.android.apps.messaging") {
            return
        }

        val extras = sbn.notification.extras
        val title = extras.getString(Notification.EXTRA_TITLE) ?: ""
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: ""
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString() ?: ""
        
        val fullContent = "$title $text $bigText"
        processText(fullContent, packageName)
    }

    private fun processText(text: String, sourcePkg: String) {
        serviceScope.launch {
            val extracted = nlpExtractor.extractEventInfo(text) ?: return@launch
            
            val event = ScheduleEvent(
                title = extracted.title,
                startTime = extracted.startTime,
                endTime = extracted.endTime,
                location = extracted.location,
                originalText = text,
                source = when(sourcePkg) {
                    "com.whatsapp" -> "WhatsApp"
                    "com.google.android.gm" -> "Gmail"
                    else -> "Messaging"
                },
                confidence = extracted.confidence,
                status = if (extracted.confidence >= 0.7f) EventStatus.CONFIRMED else EventStatus.PENDING
            )

            val id = repository.insert(event)
            val savedEvent = event.copy(id = id)
            
            // 1. Immediate Voice Discovery notification
            ttsHelper.speak("Schedule detected: ${savedEvent.title} at 9 PM")

            // 2. Schedule the actual Alarm for 9:00 PM (Ringing + Voice)
            alarmHelper.scheduleVoiceAlarm(savedEvent)

            if (savedEvent.status == EventStatus.CONFIRMED) {
                val calId = calendarHelper.addEventToCalendar(savedEvent)
                repository.update(savedEvent.copy(calendarEventId = calId))
                NotificationHelper.showAutoAddedNotification(this@ScheduleNotificationListener, savedEvent)
            } else {
                NotificationHelper.showPendingReviewNotification(this@ScheduleNotificationListener, savedEvent)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceJob.cancel()
        ttsHelper.shutdown()
    }
}