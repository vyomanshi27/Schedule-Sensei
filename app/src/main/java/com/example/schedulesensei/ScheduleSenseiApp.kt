package com.example.schedulesensei

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.work.Configuration
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.schedulesensei.worker.CleanupWorker
import java.util.concurrent.TimeUnit

class ScheduleSenseiApp : Application(), Configuration.Provider {

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        scheduleCleanup()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)

            // High priority channel for reminders (will ring)
            val reminderChannel = NotificationChannel(
                CHANNEL_REMINDERS,
                "Schedule Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Used for schedule detection alerts"
                enableLights(true)
                enableVibration(true)
                // Set default ringing sound
                setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                        .build()
                )
            }

            val autoAddChannel = NotificationChannel(
                CHANNEL_AUTO_ADD,
                "Auto-added Events",
                NotificationManager.IMPORTANCE_DEFAULT
            )

            val serviceChannel = NotificationChannel(
                CHANNEL_SERVICE,
                "Foreground Service Channel",
                NotificationManager.IMPORTANCE_LOW
            )

            manager.createNotificationChannel(reminderChannel)
            manager.createNotificationChannel(autoAddChannel)
            manager.createNotificationChannel(serviceChannel)
        }
    }

    private fun scheduleCleanup() {
        val cleanupRequest = PeriodicWorkRequestBuilder<CleanupWorker>(1, TimeUnit.DAYS).build()
        WorkManager.getInstance(this).enqueue(cleanupRequest)
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setMinimumLoggingLevel(android.util.Log.INFO).build()

    companion object {
        const val CHANNEL_SERVICE = "service_channel"
        const val CHANNEL_REMINDERS = "reminder_channel"
        const val CHANNEL_AUTO_ADD = "auto_add_channel"
    }
}