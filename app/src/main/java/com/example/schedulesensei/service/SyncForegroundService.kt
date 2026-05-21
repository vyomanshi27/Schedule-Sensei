package com.example.schedulesensei.service

import android.app.Notification
import android.app.Service
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.schedulesensei.ScheduleSenseiApp
import com.example.schedulesensei.R

class SyncForegroundService : Service() {

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification = createNotification()
        startForeground(NOTIFICATION_ID, notification)
        
        // In a real app, you might start a periodic scan of SMS/notifications here
        // to catch anything missed while the service was down.
        
        return START_STICKY
    }

    private fun createNotification(): Notification {
        return NotificationCompat.Builder(this, ScheduleSenseiApp.CHANNEL_SERVICE)
            .setContentTitle("Schedule Sensei is Active")
            .setContentText("Monitoring for schedule updates")
            .setSmallIcon(android.R.drawable.ic_menu_today)
            .setOngoing(true)
            .build()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val NOTIFICATION_ID = 101
    }
}