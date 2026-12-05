package com.tasp.keyboard.layout

import android.content.Context

/**
 * Handedness — preferred hand for one-handed keyboard layouts.
 * Single source of truth (consolidated from removed Handedness.kt).
 */
enum class Handedness {
    NONE, LEFT, RIGHT, SPLIT;

    fun next(): Handedness = when (this) {
        NONE -> LEFT
        LEFT -> RIGHT
        RIGHT -> SPLIT
        SPLIT -> NONE
    }
}

/**
 * Layout Customizer - customize keyboard layout dimensions, key sizes, and spacing.
 *
 * Users can adjust key height, width, gap between keys, corner radius,
 * and overall keyboard height to match their typing style and hand size.
 */
data class LayoutConfig(
    val keyHeight: Float = 52f,        // dp
    val keyWidth: Float = 52f,         // dp
    val keyGap: Float = 4f,            // dp
    val cornerRadius: Float = 8f,      // dp
    val keyboardHeight: Float = 280f,  // dp
    val numberRowHeight: Float = 40f,  // dp
    val spaceBarWidth: Float = 200f,   // dp
    val functionKeyWidth: Float = 60f, // dp
    val isOneHandedMode: Boolean = false,
    val handedness: Handedness = Handedness.RIGHT
)

// Handedness enum defined here (single source of truth)

class KeyboardLayoutCustomizer(private val context: Context) {

    private var layoutConfig = LayoutConfig()
    private var customLayouts = mutableMapOf<String, LayoutConfig>()

    private val presetLayouts = mapOf(
        "compact" to LayoutConfig(
            keyHeight = 48f, keyWidth = 48f, keyGap = 3f,
            cornerRadius = 6f, keyboardHeight = 260f
        ),
        "comfortable" to LayoutConfig(
            keyHeight = 56f, keyWidth = 56f, keyGap = 5f,
            cornerRadius = 10f, keyboardHeight = 300f
        ),
        "spacious" to LayoutConfig(
            keyHeight = 62f, keyWidth = 62f, keyGap = 8f,
            cornerRadius = 12f, keyboardHeight = 340f
        ),
        "one_handed_right" to LayoutConfig(
            keyHeight = 52f, keyWidth = 52f, keyGap = 4f,
            cornerRadius = 8f, keyboardHeight = 280f,
            isOneHandedMode = true, handedness = Handedness.RIGHT
        ),
        "one_handed_left" to LayoutConfig(
            keyHeight = 52f, keyWidth = 52f, keyGap = 4f,
            cornerRadius = 8f, keyboardHeight = 280f,
            isOneHandedMode = true, handedness = Handedness.LEFT
        )
    )

    fun getLayoutConfig(): LayoutConfig = layoutConfig
    fun setLayoutConfig(config: LayoutConfig) { layoutConfig = config }

    /**
     * Get all preset layouts.
     */
    fun getPresetLayouts(): Map<String, LayoutConfig> = presetLayouts

    /**
     * Apply a preset layout.
     */
    fun applyPresetLayout(presetName: String) {
        presetLayouts[presetName]?.let { layoutConfig = it }
    }

    /**
     * Save a custom layout.
     */
    fun saveCustomLayout(name: String, config: LayoutConfig) {
        customLayouts[name] = config
    }

    /**
     * Get all custom layouts.
     */
    fun getCustomLayouts(): Map<String, LayoutConfig> = customLayouts.toMap()

    /**
     * Delete a custom layout.
     */
    fun deleteCustomLayout(name: String) {
        customLayouts.remove(name)
    }

    /**
     * Reset to default layout.
     */
    fun resetToDefault() {
        layoutConfig = LayoutConfig()
    }

    companion object {
        @Volatile
        private var instance: KeyboardLayoutCustomizer? = null

        fun getInstance(context: Context): KeyboardLayoutCustomizer {
            return instance ?: synchronized(this) {
                instance ?: KeyboardLayoutCustomizer(context).also { instance = it }
            }
        }
    }
}
