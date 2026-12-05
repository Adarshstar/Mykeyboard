package com.tasp.keyboard.theme

import android.content.Context

/**
 * Color Picker - select and customize keyboard colors.
 *
 * Provides a color palette with presets, custom color input,
 * color harmony suggestions, and theme color extraction.
 */
data class ColorPalette(
    val name: String,
    val colors: List<Int>, // ARGB colors
    val isBuiltIn: Boolean = true
)

class ColorPickerManager(private val context: Context) {

    private var customColors = mutableMapOf<String, Int>() // name -> color

    private val builtInPalettes = listOf(
        ColorPalette(
            name = "Electric",
            colors = listOf(0xFF6D5DFC.toInt(), 0xFF5A48E8.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFD54F.toInt(), 0xFF00FF88.toInt())
        ),
        ColorPalette(
            name = "Sunset",
            colors = listOf(0xFFFF6B00.toInt(), 0xFFE85100.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFF00.toInt(), 0xFFD50000.toInt())
        ),
        ColorPalette(
            name = "Ocean",
            colors = listOf(0xFF007AFF.toInt(), 0xFF005ECB.toInt(), 0xFFFFFFFF.toInt(), 0xFF64FFDA.toInt(), 0xFF00BFA5.toInt())
        ),
        ColorPalette(
            name = "Forest",
            colors = listOf(0xFF00C853.toInt(), 0xFF00A840.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFEB3B.toInt(), 0xFF4CAF50.toInt())
        ),
        ColorPalette(
            name = "Rose Gold",
            colors = listOf(0xFFFFB74D.toInt(), 0xFFFFA726.toInt(), 0xFF37474F.toInt(), 0xFFFF4081.toInt(), 0xFFE040FB.toInt())
        ),
        ColorPalette(
            name = "Lavender",
            colors = listOf(0xFFB388FF.toInt(), 0xFF8E24AA.toInt(), 0xFFFFFFFF.toInt(), 0xFF64FFDA.toInt(), 0xFF9C27B0.toInt())
        ),
        ColorPalette(
            name = "Cyber Punk",
            colors = listOf(0xFF00FFFF.toInt(), 0xFF7B00FF.toInt(), 0xFF000000.toInt(), 0xFFFF00FF.toInt(), 0xFFFF0000.toInt())
        ),
        ColorPalette(
            name = "Midnight",
            colors = listOf(0xFF1A1A1A.toInt(), 0xFF2A2A2A.toInt(), 0xFFFFFFFF.toInt(), 0xFF00FF88.toInt(), 0xFF424242.toInt())
        )
    )

    /**
     * Get all built-in color palettes.
     */
    fun getBuiltInPalettes(): List<ColorPalette> = builtInPalettes

    /**
     * Get a color palette by name.
     */
    fun getPalette(name: String): ColorPalette? =
        builtInPalettes.find { it.name == name }

    /**
     * Save a custom color.
     */
    fun saveCustomColor(name: String, color: Int) {
        customColors[name] = color
    }

    /**
     * Get all custom colors.
     */
    fun getCustomColors(): Map<String, Int> = customColors.toMap()

    /**
     * Remove a custom color.
     */
    fun removeCustomColor(name: String) {
        customColors.remove(name)
    }

    /**
     * Generate complementary colors for a base color.
     */
    fun generateComplementaryColors(baseColor: Int): List<Int> {
        // Simple complementary color generation
        val r = (baseColor shr 16) and 0xFF
        val g = (baseColor shr 8) and 0xFF
        val b = baseColor and 0xFF

        return listOf(
            baseColor,
            0xFF000000.toInt() or ((255 - r) shl 16) or ((255 - g) shl 8) or (255 - b), // complement
            0xFF000000.toInt() or (r shl 16) or (((g + 128) % 256) shl 8) or (((b + 128) % 256)) // triadic
        )
    }

    companion object {
        @Volatile
        private var instance: ColorPickerManager? = null

        fun getInstance(context: Context): ColorPickerManager {
            return instance ?: synchronized(this) {
                instance ?: ColorPickerManager(context).also { instance = it }
            }
        }
    }
}
