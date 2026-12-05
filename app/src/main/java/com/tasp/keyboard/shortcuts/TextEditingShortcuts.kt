package com.tasp.keyboard.shortcuts

import android.content.Context

/**
 * Text Selection & Editing Shortcuts - keyboard-based text manipulation.
 *
 * Provides keyboard shortcuts for selecting, copying, cutting, pasting,
 * and navigating text without touching the screen.
 */
class TextEditingShortcuts(private val context: Context) {

    private var selectionStart = 0
    private var selectionEnd = 0

    /**
     * Select all text in the current field.
     */
    fun selectAll(): Pair<Int, Int> {
        return selectionStart to selectionEnd
    }

    /**
     * Select word at cursor position.
     */
    fun selectWord(text: String, cursorPos: Int): Pair<Int, Int> {
        val start = text.lastIndexOf(" ", cursorPos) + 1
        val end = text.indexOf(" ", cursorPos)
        val endPos = if (end < 0) text.length else end
        return start to endPos.coerceAtMost(text.length)
    }

    /**
     * Select line at cursor position.
     */
    fun selectLine(text: String, cursorPos: Int): Pair<Int, Int> {
        val start = text.lastIndexOf("\n", cursorPos) + 1
        val end = text.indexOf("\n", cursorPos)
        val endPos = if (end < 0) text.length else end
        return start to endPos.coerceAtMost(text.length)
    }

    /**
     * Move cursor left by word.
     */
    fun moveCursorLeftWord(text: String, cursorPos: Int): Int {
        var pos = cursorPos - 1
        while (pos > 0 && text[pos - 1] == ' ') pos--
        while (pos > 0 && text[pos - 1] != ' ') pos--
        return pos.coerceAtLeast(0)
    }

    /**
     * Move cursor right by word.
     */
    fun moveCursorRightWord(text: String, cursorPos: Int): Int {
        var pos = cursorPos
        while (pos < text.length && text[pos] == ' ') pos++
        while (pos < text.length && text[pos] != ' ') pos++
        return pos.coerceAtMost(text.length)
    }

    /**
     * Delete selected text or word at cursor.
     */
    fun deleteSelection(text: String, start: Int, end: Int): String {
        if (start == end) {
            // Delete word at cursor
            val wordEnd = text.indexOf(" ", end)
            val endPos = if (wordEnd < 0) text.length else wordEnd
            return text.substring(0, end) + text.substring(endPos.coerceAtMost(text.length))
        }
        return text.substring(0, start) + text.substring(end.coerceAtMost(text.length))
    }

    /**
     * Capitalize selected text.
     */
    fun capitalize(text: String, start: Int, end: Int): String {
        if (start == end) return text
        val selected = text.substring(start, end.coerceAtMost(text.length)).replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        return text.substring(0, start) + selected + text.substring(end.coerceAtMost(text.length))
    }

    /**
     * Lowercase selected text.
     */
    fun lowercase(text: String, start: Int, end: Int): String {
        if (start == end) return text
        val selected = text.substring(start, end.coerceAtMost(text.length)).lowercase()
        return text.substring(0, start) + selected + text.substring(end.coerceAtMost(text.length))
    }

    companion object {
        @Volatile
        private var instance: TextEditingShortcuts? = null

        fun getInstance(context: Context): TextEditingShortcuts {
            return instance ?: synchronized(this) {
                instance ?: TextEditingShortcuts(context).also { instance = it }
            }
        }
    }
}
