package com.example.schedulesensei.util

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.schedulesensei.ScheduleSenseiApp
import com.example.schedulesensei.data.model.ScheduleEvent
import com.example.schedulesensei.ui.MainActivity
import java.text.SimpleDateFormat
import java.util.*

object NotificationHelper {

    fun showAutoAddedNotification(context: Context, event: ScheduleEvent) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(context, event.id.toInt(), intent, PendingIntent.FLAG_IMMUTABLE)

        val timeStr = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()).format(Date(event.startTime))
        
        val notification = NotificationCompat.Builder(context, ScheduleSenseiApp.CHANNEL_AUTO_ADD)
            .setSmallIcon(android.R.drawable.ic_menu_my_calendar)
            .setContentTitle("Event Added to Calendar")
            .setContentText("${event.title} at $timeStr")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(event.id.toInt(), notification)
    }

    fun showPendingReviewNotification(context: Context, event: ScheduleEvent) {
        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra("SCREEN", "PENDING")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(context, event.id.toInt() + 1000, intent, PendingIntent.FLAG_IMMUTABLE)

        val notification = NotificationCompat.Builder(context, ScheduleSenseiApp.CHANNEL_REMINDERS)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Review New Schedule Item")
            .setContentText("Detected: ${event.title}. Tap to confirm.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(event.id.toInt() + 1000, notification)
    }

    fun showAlarmNotification(context: Context, title: String, time: String) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(context, 9999, intent, PendingIntent.FLAG_IMMUTABLE)

        val notification = NotificationCompat.Builder(context, ScheduleSenseiApp.CHANNEL_REMINDERS)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Schedule Starting Now!")
            .setContentText("$title at $time")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setFullScreenIntent(pendingIntent, true)
            .setAutoCancel(true)
            .build()

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(9999, notification)
    }
}
