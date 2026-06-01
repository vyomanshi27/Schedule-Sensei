package com.example.schedulesensei.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.schedulesensei.util.TtsHelper
import com.example.schedulesensei.util.NotificationHelper
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class AlarmReceiver : BroadcastReceiver() {
    
    @Inject lateinit var ttsHelper: TtsHelper

    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra("EVENT_TITLE") ?: "your schedule"
        val time = intent.getStringExtra("EVENT_TIME") ?: ""
        
        // 1. Ring and Show Notification
        NotificationHelper.showAlarmNotification(context, title, time)
        
        // 2. Voice Announcement
        val speechText = "Reminder. At $time, you have to go for $title."
        ttsHelper.speak(speechText)
    }
}
