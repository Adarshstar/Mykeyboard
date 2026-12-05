package com.tasp.keyboard.shortcuts

import android.content.Context

/**
 * Quick Number Row & Symbol Menus - persistent number row and fast symbol access.
 *
 * Adds a dedicated number row above the keyboard and categorized symbol menus
 * for faster numeric and symbol entry without mode switching.
 */
class NumberRowManager(private val context: Context) {

    private var numberRowEnabled = false
    private var symbolsMenuEnabled = true

    private val symbolCategories = mapOf(
        "Common" to listOf(".", ",", "?", "!", "@", "#", "$", "%", "&", "*"),
        "Math" to listOf("+", "-", "×", "÷", "=", "<", ">", "(", ")", "±"),
        "Currency" to listOf("$", "€", "£", "¥", "₹", "¢", "¤", "₿"),
        "Brackets" to listOf("(", ")", "[", "]", "{", "}", "<", ">", "|", "\\"),
        "Punctuation" to listOf(":", ";", "'", "\"", "...", "—", "–", "•", "…", "¿"),
        "Arrows" to listOf("→", "←", "↑", "↓", "↔", "↕", "⇒", "⇐", "↗", "↘"),
        "Greek" to listOf("α", "β", "γ", "δ", "ε", "θ", "λ", "π", "σ", "ω"),
        "Math Symbols" to listOf("∞", "∑", "∆", "∏", "√", "∫", "≈", "≠", "≤", "≥")
    )

    fun isNumberRowEnabled(): Boolean = numberRowEnabled

    fun setNumberRowEnabled(enabled: Boolean) {
        numberRowEnabled = enabled
    }

    fun isSymbolsMenuEnabled(): Boolean = symbolsMenuEnabled

    fun setSymbolsMenuEnabled(enabled: Boolean) {
        symbolsMenuEnabled = enabled
    }

    fun getSymbolCategories(): Map<String, List<String>> = symbolCategories

    fun getSymbolsForCategory(category: String): List<String> = symbolCategories[category] ?: emptyList()

    companion object {
        @Volatile
        private var instance: NumberRowManager? = null

        fun getInstance(context: Context): NumberRowManager {
            return instance ?: synchronized(this) {
                instance ?: NumberRowManager(context).also { instance = it }
            }
        }
    }
}
