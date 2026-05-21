package com.example.schedulesensei.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.schedulesensei.data.local.AppDatabase
import com.example.schedulesensei.data.repository.EventRepository

class CleanupWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            val database = AppDatabase.getDatabase(applicationContext)
            val repository = EventRepository(database.eventDao())
            
            // Delete confirmed events older than 30 days
            val threshold = System.currentTimeMillis() - (30L * 24 * 60 * 60 * 1000)
            repository.cleanup(threshold)
            
            Result.success()
        } catch (e: Exception) {
            Result.failure()
        }
    }
}