package com.example.schedulesensei.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.example.schedulesensei.data.model.EventStatus
import com.example.schedulesensei.data.repository.EventRepository
import com.example.schedulesensei.nlp.NlpExtractor
import com.example.schedulesensei.util.NotificationHelper
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class SmsReceiver : BroadcastReceiver() {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    @Inject lateinit var repository: EventRepository
    @Inject lateinit var nlpExtractor: NlpExtractor

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Telephony.Sms.Intents.SMS_RECEIVED_ACTION) {
            val pendingResult = goAsync()
            val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
            val appContext = context.applicationContext

            scope.launch {
                try {
                    for (sms in messages) {
                        val body = sms.displayMessageBody
                        val sender = sms.displayOriginatingAddress ?: "Unknown"
                        
                        val events = nlpExtractor.extractEvents(body, "SMS ($sender)")
                        events.forEach { event ->
                            val id = repository.insertEvent(event.copy(status = EventStatus.PENDING))
                            NotificationHelper.showPendingReviewNotification(
                                context = appContext,
                                event = event.copy(id = id)
                            )
                        }
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
