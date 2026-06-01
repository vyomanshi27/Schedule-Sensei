package com.example.schedulesensei.nlp

import android.content.Context
import com.example.schedulesensei.data.model.ScheduleEvent
import com.example.schedulesensei.data.repository.SettingsRepository
import com.google.mlkit.nl.entityextraction.*
import com.joestelmach.natty.Parser
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NlpExtractor @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository
) {
    private val entityExtractor: EntityExtractor
    private val nattyParser = Parser()

    private val ignoreKeywords = listOf(
        "paid", "received", "credited", "debited", "transaction", "otp", "code",
        "balance", "bank", "payment", "recharge", "invoice", "receipt", "account", "amt", "rs."
    )

    private val scheduleKeywords = listOf(
        "sign", "meeting", "class", "reminder", "appointment", "session", "lecture",
        "interview", "call", "event", "deadline", "due", "night sign"
    )

    private val timezoneMap = mapOf(
        "IST" to "Asia/Kolkata", "EST" to "America/New_York", "PST" to "America/Los_Angeles",
        "CST" to "America/Chicago", "UTC" to "UTC", "GMT" to "GMT", "BST" to "Europe/London"
    )

    init {
        val options = EntityExtractorOptions.Builder(EntityExtractorOptions.ENGLISH).build()
        entityExtractor = EntityExtraction.getClient(options)
    }

    suspend fun extractEvents(text: String, source: String): List<ScheduleEvent> {
        // STEP 1: Filter out transactions
        if (ignoreKeywords.any { text.contains(it, ignoreCase = true) }) return emptyList()

        // STEP 2: Multi-date handling (Split on "or")
        if (text.contains(" or ", ignoreCase = true)) {
            // FIX: Using RegexOption.IGNORE_CASE instead of Pattern.CASE_INSENSITIVE
            val parts = text.split(Regex("\\s+or\\s+", RegexOption.IGNORE_CASE))
            if (parts.size >= 2) {
                val groupId = UUID.randomUUID().toString()
                return parts.mapNotNull { part ->
                    processSingleText(part, text, source, isAlternate = true, groupId = groupId)
                }
            }
        }
        return listOfNotNull(processSingleText(text, text, source))
    }

    private suspend fun processSingleText(
        text: String,
        originalFullText: String,
        source: String,
        isAlternate: Boolean = false,
        groupId: String? = null
    ): ScheduleEvent? {
        var startTime: Long? = null
        var endTime: Long? = null
        var isRecurring = false
        var rRule: String? = null
        var detectedTz: String? = null
        var systemNote: String? = null
        var confidence = 0.4f

        // 1. NATTY INTEGRATION
        val groups = try { nattyParser.parse(text) } catch (e: Exception) { null }
        if (groups != null && groups.isNotEmpty()) {
            val dates = groups[0].dates
            if (dates != null && dates.isNotEmpty()) {
                startTime = dates[0].time
                confidence += 0.3f
                if (dates.size > 1) endTime = dates[1].time
            }
            // 2. RECURRING EVENTS
            if (groups[0].isRecurring) {
                isRecurring = true
                rRule = generateRRule(text)
                confidence += 0.2f
            }
        }

        // ML Kit Fallback
        try {
            entityExtractor.downloadModelIfNeeded().await()
            val mlKitResult = entityExtractor.annotate(EntityExtractionParams.Builder(text).build()).await()
            if (startTime == null) {
                mlKitResult.forEach { annotation ->
                    annotation.entities.forEach { if (it is DateTimeEntity && startTime == null) startTime = it.timestampMillis }
                }
            }
        } catch (e: Exception) {}

        if (startTime == null) return null

        // 4. TIMEZONE DETECTION
        timezoneMap.forEach { (abbr, tzId) ->
            if (originalFullText.contains(abbr, ignoreCase = true)) {
                detectedTz = tzId
                if (TimeZone.getDefault().id != tzId) {
                    systemNote = "⚠️ Timezone detected: $abbr — please verify"
                }
            }
        }

        // 5. EVENT DURATION - Using standard Kotlin Regex
        val durationRegex = Regex("for (\\d+) (hour|minute)s?", RegexOption.IGNORE_CASE)
        durationRegex.find(text)?.let { match ->
            val amount = match.groupValues[1].toLong()
            val unit = match.groupValues[2].lowercase()
            val durationMillis = if (unit == "hour") amount * 3600000 else amount * 60000
            endTime = startTime!! + durationMillis
        }

        // Default duration from DataStore
        if (endTime == null) {
            val defaultMin = try { settingsRepository.defaultDurationMin.first() } catch (e: Exception) { 60 }
            endTime = startTime!! + (defaultMin * 60000L)
        }

        // Boost confidence for schedule keywords
        if (scheduleKeywords.any { text.contains(it, ignoreCase = true) }) {
            confidence += 0.4f
        }

        return ScheduleEvent(
            title = cleanTitle(text),
            startTime = startTime!!,
            endTime = endTime,
            originalText = originalFullText,
            source = source,
            confidence = confidence.coerceIn(0f, 1f),
            isRecurring = isRecurring,
            rRule = rRule,
            isAlternate = isAlternate,
            alternateGroupId = groupId,
            timezone = detectedTz,
            systemNote = systemNote
        )
    }

    private fun generateRRule(text: String): String? {
        val lower = text.lowercase()
        return when {
            lower.contains("every monday") -> "RRULE:FREQ=WEEKLY;BYDAY=MO"
            lower.contains("every tuesday") -> "RRULE:FREQ=WEEKLY;BYDAY=TU"
            lower.contains("every wednesday") -> "RRULE:FREQ=WEEKLY;BYDAY=WE"
            lower.contains("every thursday") -> "RRULE:FREQ=WEEKLY;BYDAY=TH"
            lower.contains("every friday") -> "RRULE:FREQ=WEEKLY;BYDAY=FR"
            lower.contains("every weekday") -> "RRULE:FREQ=WEEKLY;BYDAY=MO,TU,WE,TH,FR"
            lower.contains("daily") -> "RRULE:FREQ=DAILY"
            else -> "RRULE:FREQ=WEEKLY"
        }
    }

    private fun cleanTitle(text: String): String {
        val noise = Regex("(?i)at|on|for|tomorrow|next|monday|tuesday|wednesday|thursday|friday|saturday|sunday|\\d{1,2}(?::\\d{2})?\\s*(AM|PM)?")
        return text.replace(noise, "").replace(Regex("\\s+"), " ").trim().ifEmpty { "Activity" }
    }
}
