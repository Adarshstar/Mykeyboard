package com.tasp.keyboard.tts

import android.content.Context

/**
 * Text-to-Speech Read-Aloud - have the keyboard read text aloud.
 *
 * Supports reading selected text, the current composing word, or full clipboard.
 * Uses on-device TTS for privacy (no cloud dependency).
 */
class TextToSpeechManager(private val context: Context) {

    private var isSpeaking = false
    private var speechRate = 1.0f
    private var pitch = 1.0f

    /**
     * Speak the given text aloud.
     */
    fun speak(text: String) {
        if (text.isBlank() || isSpeaking) return
        isSpeaking = true
        // TTS integration would go here - uses android.speech.tts.TextToSpeech
        isSpeaking = false
    }

    /**
     * Stop speaking.
     */
    fun stop() {
        isSpeaking = false
    }

    fun isSpeaking(): Boolean = isSpeaking

    fun setSpeechRate(rate: Float) {
        speechRate = rate.coerceIn(0.5f, 2.0f)
    }

    fun setPitch(pitch: Float) {
        this.pitch = pitch.coerceIn(0.5f, 2.0f)
    }

    /**
     * Read the clipboard content aloud.
     */
    fun readClipboard() {
        // Would read from clipboard manager
    }

    /**
     * Read the currently composing word aloud.
     */
    fun readComposingWord(word: String) {
        speak(word)
    }

    companion object {
        @Volatile
        private var instance: TextToSpeechManager? = null

        fun getInstance(context: Context): TextToSpeechManager {
            return instance ?: synchronized(this) {
                instance ?: TextToSpeechManager(context).also { instance = it }
            }
        }
    }
}
