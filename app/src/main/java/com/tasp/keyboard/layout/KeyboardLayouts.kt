package com.tasp.keyboard.layout

object KeyboardLayouts {

    // Phone/calculator-style grid: top-to-bottom 7-8-9 / 4-5-6 / 1-2-3 / .-0
    private val NUMBER_PAD_ROWS = listOf("789", "456", "123", ".0")

    fun rowsFor(
        mode: KeyboardMode,
        language: Language = Languages.ENGLISH,
        showNumberRow: Boolean = false
    ): List<String> {
        val base = when (mode) {
            KeyboardMode.LETTERS -> language.letterRows
            KeyboardMode.SHIFTED -> language.shiftedLetterRows
                ?: language.letterRows.map { it.uppercase() }
            KeyboardMode.SYMBOLS_1 -> listOf("1234567890", "@#\$_&-+()", "*\"':;!?")
            KeyboardMode.SYMBOLS_2 -> listOf("~`|•√π÷×", "£¢€¥^°={}", "\\©®™[]/")
            KeyboardMode.NUMBER_PAD -> NUMBER_PAD_ROWS
        }
        return if (showNumberRow && (mode == KeyboardMode.LETTERS || mode == KeyboardMode.SHIFTED)) {
            listOf("1234567890") + base
        } else {
            base
        }
    }

    fun modeKeyLabel(mode: KeyboardMode): String = when (mode) {
        KeyboardMode.LETTERS, KeyboardMode.SHIFTED -> "?123"
        KeyboardMode.SYMBOLS_1 -> "2/2"
        KeyboardMode.SYMBOLS_2 -> "123"
        KeyboardMode.NUMBER_PAD -> "ABC"
    }

    fun nextMode(mode: KeyboardMode): KeyboardMode = when (mode) {
        KeyboardMode.LETTERS, KeyboardMode.SHIFTED -> KeyboardMode.SYMBOLS_1
        KeyboardMode.SYMBOLS_1 -> KeyboardMode.SYMBOLS_2
        KeyboardMode.SYMBOLS_2 -> KeyboardMode.NUMBER_PAD
        KeyboardMode.NUMBER_PAD -> KeyboardMode.LETTERS
    }
}
