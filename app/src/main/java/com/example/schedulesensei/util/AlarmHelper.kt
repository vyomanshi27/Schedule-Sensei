package com.example.schedulesensei.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.schedulesensei.data.model.ScheduleEvent
import com.example.schedulesensei.receiver.AlarmReceiver
import java.text.SimpleDateFormat
import java.util.*

class AlarmHelper(private val context: Context) {

    fun scheduleVoiceAlarm(event: ScheduleEvent) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra("EVENT_TITLE", event.title)
            val timeStr = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(event.startTime))
            putExtra("EVENT_TIME", timeStr)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            event.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Schedule the alarm at the event start time
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                event.startTime,
                pendingIntent
            )
        } else {
            alarmManager.setExact(
                AlarmManager.RTC_WAKEUP,
                event.startTime,
                pendingIntent
            )
        }
    }
}