package com.example.schedulesensei.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.example.schedulesensei.data.local.AppDatabase
import com.example.schedulesensei.data.model.EventStatus
import com.example.schedulesensei.data.model.ScheduleEvent
import com.example.schedulesensei.data.repository.EventRepository
import com.example.schedulesensei.nlp.NlpExtractor
import com.example.schedulesensei.util.CalendarHelper
import com.example.schedulesensei.util.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SmsReceiver : BroadcastReceiver() {

    private val receiverJob = SupervisorJob()
    private val receiverScope = CoroutineScope(Dispatchers.IO + receiverJob)

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Telephony.Sms.Intents.SMS_RECEIVED_ACTION) {
            val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
            for (sms in messages) {
                val body = sms.displayMessageBody
                val sender = sms.displayOriginatingAddress
                processSms(context, body, sender)
            }
        }
    }

    private fun processSms(context: Context, body: String, sender: String) {
        val database = AppDatabase.getDatabase(context)
        val repository = EventRepository(database.eventDao())
        val nlpExtractor = NlpExtractor(context)
        val calendarHelper = CalendarHelper(context)

        receiverScope.launch {
            val extracted = nlpExtractor.extractEventInfo(body) ?: return@launch
            
            val event = ScheduleEvent(
                title = extracted.title,
                startTime = extracted.startTime,
                endTime = extracted.endTime,
                location = extracted.location,
                originalText = body,
                source = "SMS ($sender)",
                confidence = extracted.confidence,
                status = if (extracted.confidence >= 0.8f) EventStatus.CONFIRMED else EventStatus.PENDING
            )

            val id = repository.insert(event)
            
            if (event.status == EventStatus.CONFIRMED) {
                val calId = calendarHelper.addEventToCalendar(event)
                repository.update(event.copy(id = id, calendarEventId = calId))
                NotificationHelper.showAutoAddedNotification(context, event)
            } else {
                NotificationHelper.showPendingReviewNotification(context, event)
            }
        }
    }
}