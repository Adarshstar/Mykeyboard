package com.tasp.keyboard.shortcuts

import android.content.Context

/**
 * Keyboard Macros - record and playback sequences of keystrokes.
 *
 * Record common text patterns (signatures, code blocks, email templates)
 * and replay them with a single shortcut or trigger word.
 */
data class KeyboardMacro(
    val id: String,
    val name: String,
    val trigger: String, // word that triggers the macro
    val expansion: String, // text to insert
    val createdAt: Long,
    val useCount: Int = 0
)

class KeyboardMacroManager(private val context: Context) {

    private val macros = mutableListOf<KeyboardMacro>()

    private val defaultMacros = listOf(
        KeyboardMacro("sig_personal", "Personal Signature", "sig", "Best,\n{name}", System.currentTimeMillis()),
        KeyboardMacro("addr_home", "Home Address", "addr", "{street}, {city}, {state} {zip}", System.currentTimeMillis()),
        KeyboardMacro("time_now", "Current Time", "time", "{time}", System.currentTimeMillis()),
        KeyboardMacro("date_today", "Today's Date", "date", "{date}", System.currentTimeMillis()),
        KeyboardMacro("omw", "On My Way", "omw", "On my way!", System.currentTimeMillis()),
        KeyboardMacro("brb", "Be Right Back", "brb", "Be right back.", System.currentTimeMillis()),
        KeyboardMacro("tyvm", "Thank You Very Much", "tyvm", "Thank you very much!", System.currentTimeMillis()),
        KeyboardMacro("np", "No Problem", "np", "No problem at all.", System.currentTimeMillis())
    )

    init {
        macros.addAll(defaultMacros)
    }

    /**
     * Get all macros.
     */
    fun getAllMacros(): List<KeyboardMacro> = macros.toList()

    /**
     * Get macro by trigger word.
     */
    fun getMacroByTrigger(trigger: String): KeyboardMacro? {
        val index = macros.indexOfFirst { it.trigger == trigger }
        if (index >= 0) {
            val macro = macros[index]
            macros[index] = macro.copy(useCount = macro.useCount + 1)
            return macro
        }
        return null
    }

    /**
     * Add a custom macro.
     */
    fun addMacro(macro: KeyboardMacro) {
        macros.removeAll { it.id == macro.id }
        macros.add(macro)
    }

    /**
     * Remove a macro.
     */
    fun removeMacro(id: String) {
        macros.removeAll { it.id == id }
    }

    /**
     * Check if a word is a macro trigger.
     */
    fun isTrigger(word: String): Boolean = macros.any { it.trigger == word.lowercase() }

    /**
     * Get macros sorted by use count (most used first).
     */
    fun getMostUsedMacros(limit: Int = 10): List<KeyboardMacro> {
        return macros.sortedByDescending { it.useCount }.take(limit)
    }

    companion object {
        @Volatile
        private var instance: KeyboardMacroManager? = null

        fun getInstance(context: Context): KeyboardMacroManager {
            return instance ?: synchronized(this) {
                instance ?: KeyboardMacroManager(context).also { instance = it }
            }
        }
    }
}
