package com.tasp.keyboard.shortcuts

import android.content.Context

/**
 * Keyboard Shortcuts - power-user keyboard shortcuts for common actions.
 *
 * Ctrl/Cmd + key combinations for copy, paste, select all, undo, redo,
 * find, and more — accessible from any text field via the keyboard.
 */
class KeyboardShortcutsManager(private val context: Context) {

    private var shortcutsEnabled = true

    private val shortcuts = mapOf(
        "Ctrl+C" to "Copy selected text",
        "Ctrl+V" to "Paste from clipboard",
        "Ctrl+X" to "Cut selected text",
        "Ctrl+A" to "Select all text",
        "Ctrl+Z" to "Undo last action",
        "Ctrl+Y" to "Redo last action",
        "Ctrl+F" to "Find in text",
        "Ctrl+B" to "Bold selection",
        "Ctrl+I" to "Italic selection",
        "Ctrl+U" to "Underline selection"
    )

    fun isShortcutsEnabled(): Boolean = shortcutsEnabled
    fun setShortcutsEnabled(enabled: Boolean) { shortcutsEnabled = enabled }

    fun getShortcuts(): Map<String, String> = shortcuts

    /**
     * Handle a keyboard shortcut.
     */
    fun handleShortcut(combo: String): String? {
        return shortcuts[combo]
    }

    companion object {
        @Volatile
        private var instance: KeyboardShortcutsManager? = null

        fun getInstance(context: Context): KeyboardShortcutsManager {
            return instance ?: synchronized(this) {
                instance ?: KeyboardShortcutsManager(context).also { instance = it }
            }
        }
    }
}
