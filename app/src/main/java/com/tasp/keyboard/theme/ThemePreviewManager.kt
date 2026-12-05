package com.tasp.keyboard.theme

import android.content.Context

/**
 * Theme Previewer - preview and visualize keyboard themes before applying.
 *
 * Shows a live preview of how the keyboard will look with each theme,
 * including key colors, text colors, popup styles, and accent colors.
 */
data class ThemePreview(
    val themeId: String,
    val name: String,
    val primaryColor: Int,
    val secondaryColor: Int,
    val textColor: Int,
    val accentColor: Int,
    val backgroundResId: Int?,
    val keyShape: KeyShape,
    val keyTextSize: Float,
    val popupTextSize: Float,
    val isPreview: Boolean = true
)

enum class KeyShape {
    ROUNDED, SQUARE, PILLS, CIRCLES, SQUIRCLE
}

class ThemePreviewManager(private val context: Context) {

    private var previewEnabled = true
    private var currentPreviewThemeId: String? = null

    private val builtInThemes = listOf(
        ThemePreview(
            themeId = "electric_indigo",
            name = "Electric Indigo",
            primaryColor = 0xFF6D5DFC.toInt(),
            secondaryColor = 0xFF5A48E8.toInt(),
            textColor = 0xFFFFFFFF.toInt(),
            accentColor = 0xFFFFD54F.toInt(),
            backgroundResId = null,
            keyShape = KeyShape.SQUIRCLE,
            keyTextSize = 18f,
            popupTextSize = 22f
        ),
        ThemePreview(
            themeId = "midnight_black",
            name = "Midnight Black",
            primaryColor = 0xFF1A1A1A.toInt(),
            secondaryColor = 0xFF2A2A2A.toInt(),
            textColor = 0xFFFFFFFF.toInt(),
            accentColor = 0xFF00FF88.toInt(),
            backgroundResId = null,
            keyShape = KeyShape.SQUARE,
            keyTextSize = 18f,
            popupTextSize = 22f
        ),
        ThemePreview(
            themeId = "sunset_orange",
            name = "Sunset Orange",
            primaryColor = 0xFFFF6B00.toInt(),
            secondaryColor = 0xFFE85100.toInt(),
            textColor = 0xFFFFFFFF.toInt(),
            accentColor = 0xFFFFFF00.toInt(),
            backgroundResId = null,
            keyShape = KeyShape.PILLS,
            keyTextSize = 18f,
            popupTextSize = 22f
        ),
        ThemePreview(
            themeId = "ocean_blue",
            name = "Ocean Blue",
            primaryColor = 0xFF007AFF.toInt(),
            secondaryColor = 0xFF005ECB.toInt(),
            textColor = 0xFFFFFFFF.toInt(),
            accentColor = 0xFF64FFDA.toInt(),
            backgroundResId = null,
            keyShape = KeyShape.ROUNDED,
            keyTextSize = 18f,
            popupTextSize = 22f
        ),
        ThemePreview(
            themeId = "forest_green",
            name = "Forest Green",
            primaryColor = 0xFF00C853.toInt(),
            secondaryColor = 0xFF00A840.toInt(),
            textColor = 0xFFFFFFFF.toInt(),
            accentColor = 0xFFFFEB3B.toInt(),
            backgroundResId = null,
            keyShape = KeyShape.CIRCLES,
            keyTextSize = 18f,
            popupTextSize = 22f
        ),
        ThemePreview(
            themeId = "rose_gold",
            name = "Rose Gold",
            primaryColor = 0xFFFFB74D.toInt(),
            secondaryColor = 0xFFFFA726.toInt(),
            textColor = 0xFF37474F.toInt(),
            accentColor = 0xFFFF4081.toInt(),
            backgroundResId = null,
            keyShape = KeyShape.SQUIRCLE,
            keyTextSize = 18f,
            popupTextSize = 22f
        ),
        ThemePreview(
            themeId = "lavender_dream",
            name = "Lavender Dream",
            primaryColor = 0xFFB388FF.toInt(),
            secondaryColor = 0xFF8E24AA.toInt(),
            textColor = 0xFFFFFFFF.toInt(),
            accentColor = 0xFF64FFDA.toInt(),
            backgroundResId = null,
            keyShape = KeyShape.ROUNDED,
            keyTextSize = 18f,
            popupTextSize = 22f
        ),
        ThemePreview(
            themeId = "cyber_punk",
            name = "Cyber Punk",
            primaryColor = 0xFF00FFFF.toInt(),
            secondaryColor = 0xFF7B00FF.toInt(),
            textColor = 0xFF000000.toInt(),
            accentColor = 0xFFFF00FF.toInt(),
            backgroundResId = null,
            keyShape = KeyShape.SQUARE,
            keyTextSize = 18f,
            popupTextSize = 22f
        )
    )

    fun isPreviewEnabled(): Boolean = previewEnabled
    fun setPreviewEnabled(enabled: Boolean) { previewEnabled = enabled }

    fun getCurrentPreviewThemeId(): String? = currentPreviewThemeId
    fun setCurrentPreviewThemeId(themeId: String?) { currentPreviewThemeId = themeId }

    /**
     * Get all built-in themes.
     */
    fun getBuiltInThemes(): List<ThemePreview> = builtInThemes

    /**
     * Get a theme by ID.
     */
    fun getTheme(themeId: String): ThemePreview? =
        builtInThemes.find { it.themeId == themeId }

    /**
     * Get themes filtered by key shape.
     */
    fun getThemesByKeyShape(shape: KeyShape): List<ThemePreview> =
        builtInThemes.filter { it.keyShape == shape }

    /**
     * Preview a theme (set as current preview without applying).
     */
    fun previewTheme(themeId: String) {
        currentPreviewThemeId = themeId
    }

    /**
     * Apply a theme (make it the active theme).
     */
    fun applyTheme(themeId: String): ThemePreview? {
        val theme = getTheme(themeId)
        if (theme != null) {
            currentPreviewThemeId = themeId
        }
        return theme
    }

    companion object {
        @Volatile
        private var instance: ThemePreviewManager? = null

        fun getInstance(context: Context): ThemePreviewManager {
            return instance ?: synchronized(this) {
                instance ?: ThemePreviewManager(context).also { instance = it }
            }
        }
    }
}
