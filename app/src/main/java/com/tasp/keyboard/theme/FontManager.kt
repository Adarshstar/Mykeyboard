package com.tasp.keyboard.theme

import android.content.Context

/**
 * Font Manager - custom fonts and text styling for the keyboard.
 *
 * Lets users choose font families, weights, sizes, and styles for
 * key labels, suggestions, popups, and the suggestion strip.
 */
data class FontConfig(
    val fontFamily: String = "system",
    val fontWeight: FontWeight = FontWeight.REGULAR,
    val keyTextSize: Float = 18f,     // sp
    val suggestionTextSize: Float = 16f, // sp
    val popupTextSize: Float = 20f,   // sp
    val isBold: Boolean = false,
    val isItalic: Boolean = false
)

enum class FontWeight {
    THIN, LIGHT, REGULAR, MEDIUM, BOLD, BLACK
}

enum class FontStyle {
    NORMAL, ITALIC, OBLIQUE
}

class FontManager(private val context: Context) {

    private var fontConfig = FontConfig()
    private var customFonts = mutableMapOf<String, String>() // name -> font path/resId

    private val availableFontFamilies = listOf(
        "system", "sans-serif", "serif", "monospace",
        "roboto", "open-sans", "lato", "montserrat",
        "poppins", "inter", "nunito", "quicksand"
    )

    fun getFontConfig(): FontConfig = fontConfig
    fun setFontConfig(config: FontConfig) { fontConfig = config }

    /**
     * Get all available font families.
     */
    fun getAvailableFontFamilies(): List<String> = availableFontFamilies

    /**
     * Set font family.
     */
    fun setFontFamily(family: String) {
        fontConfig = fontConfig.copy(fontFamily = family)
    }

    /**
     * Set font weight.
     */
    fun setFontWeight(weight: FontWeight) {
        fontConfig = fontConfig.copy(fontWeight = weight)
    }

    /**
     * Set key text size.
     */
    fun setKeyTextSize(size: Float) {
        fontConfig = fontConfig.copy(keyTextSize = size)
    }

    /**
     * Set suggestion text size.
     */
    fun setSuggestionTextSize(size: Float) {
        fontConfig = fontConfig.copy(suggestionTextSize = size)
    }

    /**
     * Set popup text size.
     */
    fun setPopupTextSize(size: Float) {
        fontConfig = fontConfig.copy(popupTextSize = size)
    }

    /**
     * Toggle bold.
     */
    fun setBold(bold: Boolean) {
        fontConfig = fontConfig.copy(isBold = bold)
    }

    /**
     * Toggle italic.
     */
    fun setItalic(italic: Boolean) {
        fontConfig = fontConfig.copy(isItalic = italic)
    }

    /**
     * Save a custom font.
     */
    fun saveCustomFont(name: String, fontPath: String) {
        customFonts[name] = fontPath
    }

    /**
     * Get all custom fonts.
     */
    fun getCustomFonts(): Map<String, String> = customFonts.toMap()

    /**
     * Reset to default font config.
     */
    fun resetToDefault() {
        fontConfig = FontConfig()
    }

    companion object {
        @Volatile
        private var instance: FontManager? = null

        fun getInstance(context: Context): FontManager {
            return instance ?: synchronized(this) {
                instance ?: FontManager(context).also { instance = it }
            }
        }
    }
}
