package com.example.schedulesensei.nlp

import android.content.Context
import com.google.mlkit.nl.entityextraction.*
import kotlinx.coroutines.tasks.await
import java.util.*
import java.util.regex.Pattern

class NlpExtractor(context: Context) {
    private val entityExtractor: EntityExtractor

    init {
        val options = EntityExtractorOptions.Builder(EntityExtractorOptions.ENGLISH).build()
        entityExtractor = EntityExtraction.getClient(options)
    }

    suspend fun extractEventInfo(text: String): ExtractedInfo? {
        return try {
            entityExtractor.downloadModelIfNeeded().await()
            val params = EntityExtractionParams.Builder(text).build()
            val result = entityExtractor.annotate(params).await()

            var title = ""
            var startTime: Long? = null
            var endTime: Long? = null
            var location: String? = null
            var confidence = 0.5f

            // 1. Try ML Kit first
            if (result.isNotEmpty()) {
                for (annotation in result) {
                    for (entity in annotation.entities) {
                        if (entity is DateTimeEntity && startTime == null) {
                            startTime = entity.timestampMillis
                            confidence += 0.2f
                        }
                    }
                }
            }

            // 2. SMART FALLBACK: Search for conversational time like "9 PM"
            if (startTime == null) {
                val timeRegex = Pattern.compile("(\\d{1,2}(?::\\d{2})?)\\s*(?i)(AM|PM|P\\.M|A\\.M)?")
                val matcher = timeRegex.matcher(text)
                if (matcher.find()) {
                    val timeStr = matcher.group(1)
                    val period = matcher.group(2) ?: "PM" // Default to PM for night sign context
                    startTime = estimateTime(timeStr, period)
                    confidence = 0.8f 
                }
            }

            // 3. CLEAN TITLE EXTRACTION
            if (startTime != null) {
                // Remove the time portion and conversational noise
                val noiseRegex = Regex("(?i)at|on|for|all|girls|come|(\\d{1,2}(?::\\d{2})?\\s*(AM|PM|P\\.M|A\\.M)?)")
                title = text.replace(noiseRegex, "").replace(Regex("\\s+"), " ").trim()
                
                if (title.isEmpty()) title = "your activity"

                return ExtractedInfo(
                    title = title,
                    startTime = startTime,
                    endTime = endTime,
                    location = location,
                    confidence = confidence.coerceIn(0f, 1f)
                )
            }
            null
        } catch (e: Exception) {
            null
        }
    }

    private fun estimateTime(timePart: String, period: String): Long {
        val calendar = Calendar.getInstance()
        val parts = timePart.split(":")
        var h = parts[0].toInt()
        val m = if (parts.size > 1) parts[1].toInt() else 0
        if (period.contains("P", true) && h < 12) h += 12
        if (period.contains("A", true) && h == 12) h = 0
        calendar.set(Calendar.HOUR_OF_DAY, h)
        calendar.set(Calendar.MINUTE, m)
        calendar.set(Calendar.SECOND, 0)
        if (calendar.timeInMillis < System.currentTimeMillis()) {
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }
        return calendar.timeInMillis
    }

    data class ExtractedInfo(val title: String, val startTime: Long, val endTime: Long?, val location: String?, val confidence: Float)
}