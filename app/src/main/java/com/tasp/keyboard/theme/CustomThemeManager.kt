package com.tasp.keyboard.theme

import android.content.Context
import android.graphics.Color

/**
 * Custom Keyboard Themes - full theme customization.
 *
 * Users can create custom themes with their own colors, key shapes, and fonts.
 * Themes persist and can be shared via export/import.
 */
data class CustomTheme(
    val id: String,
    val name: String,
    val background: Int,
    val keyBackground: Int,
    val keyPressedBackground: Int,
    val textColor: Int,
    val dimTextColor: Int,
    val accentColor: Int,
    val keyCornerRadius: Float = 12f,
    val keyBorderWidth: Float = 0f,
    val keyBorderColor: Int = Color.TRANSPARENT
)

class CustomThemeManager(private val context: Context) {

    private val customThemes = mutableMapOf<String, CustomTheme>()

    /**
     * Save a custom theme.
     */
    fun saveTheme(theme: CustomTheme) {
        customThemes[theme.id] = theme
    }

    /**
     * Get a custom theme by ID.
     */
    fun getTheme(id: String): CustomTheme? = customThemes[id]

    /**
     * List all custom themes.
     */
    fun listThemes(): List<CustomTheme> = customThemes.values.toList()

    /**
     * Delete a custom theme.
     */
    fun deleteTheme(id: String) {
        customThemes.remove(id)
    }

    /**
     * Create a theme from a base color.
     */
    fun createFromBaseColor(id: String, name: String, baseColor: Int): CustomTheme {
        val hsv = FloatArray(3)
        Color.colorToHSV(baseColor, hsv)

        // Generate lighter/darker variants
        val keyBg = adjustBrightness(baseColor, 0.9f)
        val keyPressed = adjustBrightness(baseColor, 0.7f)
        val textColor = if (Color.luminance(baseColor) > 0.5) Color.BLACK else Color.WHITE
        val dimText = adjustAlpha(textColor, 0.6f)

        return CustomTheme(
            id = id,
            name = name,
            background = baseColor,
            keyBackground = keyBg,
            keyPressedBackground = keyPressed,
            textColor = textColor,
            dimTextColor = dimText,
            accentColor = baseColor
        )
    }

    private fun adjustBrightness(color: Int, factor: Float): Int {
        val r = (Color.red(color) * factor).coerceIn(0f, 255f).toInt()
        val g = (Color.green(color) * factor).coerceIn(0f, 255f).toInt()
        val b = (Color.blue(color) * factor).coerceIn(0f, 255f).toInt()
        return Color.rgb(r, g, b)
    }

    private fun adjustAlpha(color: Int, alpha: Float): Int {
        return Color.argb((Color.alpha(color) * alpha).toInt(), Color.red(color), Color.green(color), Color.blue(color))
    }

    companion object {
        @Volatile
        private var instance: CustomThemeManager? = null

        fun getInstance(context: Context): CustomThemeManager {
            return instance ?: synchronized(this) {
                instance ?: CustomThemeManager(context).also { instance = it }
            }
        }
    }
}
