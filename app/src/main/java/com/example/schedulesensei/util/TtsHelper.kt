package com.example.schedulesensei.util

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.*

class TtsHelper(context: Context) {
    private var tts: TextToSpeech? = null
    private var isReady = false
    private val queue = mutableListOf<String>()

    init {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.getDefault()
                isReady = true
                // Speak any queued messages
                queue.forEach { speak(it) }
                queue.clear()
            }
        }
    }

    fun speak(text: String) {
        if (isReady) {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, null)
        } else {
            queue.add(text)
        }
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
    }
}