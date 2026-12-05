package com.tasp.keyboard.voice

import android.content.Context

/**
 * Advanced Voice Commands - full voice control of the keyboard.
 *
 * Control the keyboard entirely by voice: switch modes, insert text,
 * navigate fields, open settings, and more — all without touching the screen.
 */
class VoiceCommandManager(private val context: Context) {

    private var voiceCommandsEnabled = false
    private var wakeWord = "Hey TASP"

    private val commands = mapOf(
        "switch to symbols" to "MODE_SYMBOLS",
        "switch to letters" to "MODE_LETTERS",
        "switch to numbers" to "MODE_NUMBERS",
        "switch to emoji" to "MODE_EMOJI",
        "open clipboard" to "OPEN_CLIPBOARD",
        "open phrases" to "OPEN_PHRASES",
        "open settings" to "OPEN_SETTINGS",
        "delete word" to "DELETE_WORD",
        "select all" to "SELECT_ALL",
        "copy" to "COPY",
        "paste" to "PASTE",
        "undo" to "UNDO",
        "redo" to "REDO",
        "new line" to "NEW_LINE",
        "capitalize" to "CAPITALIZE",
        "all caps" to "ALL_CAPS",
        "lowercase" to "LOWERCASE",
        "enable haptics" to "ENABLE_HAPTICS",
        "disable haptics" to "DISABLE_HAPTICS",
        "dark mode" to "TOGGLE_DARK_MODE",
        "light mode" to "TOGGLE_LIGHT_MODE"
    )

    fun isVoiceCommandsEnabled(): Boolean = voiceCommandsEnabled
    fun setVoiceCommandsEnabled(enabled: Boolean) { voiceCommandsEnabled = enabled }

    fun getWakeWord(): String = wakeWord
    fun setWakeWord(word: String) { wakeWord = word }

    /**
     * Process a voice command and return the action to take.
     */
    fun processCommand(spokenText: String): String? {
        if (!voiceCommandsEnabled) return null

        val cleaned = spokenText.lowercase().trim()
        return commands[cleaned]
    }

    /**
     * Get all available voice commands for user reference.
     */
    fun getAvailableCommands(): Map<String, String> = commands

    companion object {
        @Volatile
        private var instance: VoiceCommandManager? = null

        fun getInstance(context: Context): VoiceCommandManager {
            return instance ?: synchronized(this) {
                instance ?: VoiceCommandManager(context).also { instance = it }
            }
        }
    }
}
