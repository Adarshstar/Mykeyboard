package com.tasp.keyboard.gestures

import android.content.Context
import com.tasp.keyboard.theme.TaspPreferences

/**
 * Gesture Visualizer - visualize and customize keyboard gestures.
 *
 * Shows users what gestures are available, how to perform them,
 * and lets them customize gesture sensitivity and actions.
 */
data class GestureConfig(
    val name: String,
    val description: String,
    val gestureType: GestureType,
    val sensitivity: Float = 0.5f, // 0.0 to 1.0
    val isEnabled: Boolean = true,
    val action: String = ""
)

enum class GestureType {
    SWIPE_LEFT, SWIPE_RIGHT, SWIPE_UP, SWIPE_DOWN,
    PINCH_IN, PINCH_OUT, TAP_TWICE, TAP_THREE_TIMES,
    LONG_PRESS, CIRCLE_CLOCKWISE, CIRCLE_COUNTERCLOCKWISE
}

class GestureVisualizerManager(private val context: Context) {

    private var gesturesEnabled = TaspPreferences.isGesturesMasterEnabled(context)
    private var gestureConfigs = mutableMapOf<GestureType, GestureConfig>()

    init {
        registerDefaultGestures()
        // Overlay persisted enable flags
        for (type in GestureType.values()) {
            val cfg = gestureConfigs[type] ?: continue
            val enabled = TaspPreferences.isGestureTypeEnabled(context, type.name)
            gestureConfigs[type] = cfg.copy(isEnabled = enabled)
        }
    }

    private fun registerDefaultGestures() {
        gestureConfigs[GestureType.SWIPE_LEFT] = GestureConfig(
            name = "Swipe Left",
            description = "Delete previous word",
            gestureType = GestureType.SWIPE_LEFT,
            sensitivity = 0.5f,
            isEnabled = true,
            action = "DELETE_WORD"
        )
        gestureConfigs[GestureType.SWIPE_RIGHT] = GestureConfig(
            name = "Swipe Right",
            description = "Insert space",
            gestureType = GestureType.SWIPE_RIGHT,
            sensitivity = 0.5f,
            isEnabled = true,
            action = "INSERT_SPACE"
        )
        gestureConfigs[GestureType.SWIPE_UP] = GestureConfig(
            name = "Swipe Up",
            description = "Capitalize next letter",
            gestureType = GestureType.SWIPE_UP,
            sensitivity = 0.5f,
            isEnabled = true,
            action = "CAPITALIZE"
        )
        gestureConfigs[GestureType.SWIPE_DOWN] = GestureConfig(
            name = "Swipe Down",
            description = "Hide keyboard",
            gestureType = GestureType.SWIPE_DOWN,
            sensitivity = 0.5f,
            isEnabled = true,
            action = "HIDE_KEYBOARD"
        )
        gestureConfigs[GestureType.TAP_TWICE] = GestureConfig(
            name = "Double Tap",
            description = "Insert period",
            gestureType = GestureType.TAP_TWICE,
            sensitivity = 0.5f,
            isEnabled = true,
            action = "INSERT_PERIOD"
        )
        gestureConfigs[GestureType.LONG_PRESS] = GestureConfig(
            name = "Long Press",
            description = "Show accent popup",
            gestureType = GestureType.LONG_PRESS,
            sensitivity = 0.5f,
            isEnabled = true,
            action = "SHOW_ACCENT_POPUP"
        )
        gestureConfigs[GestureType.PINCH_IN] = GestureConfig(
            name = "Pinch In",
            description = "Switch to symbols",
            gestureType = GestureType.PINCH_IN,
            sensitivity = 0.5f,
            isEnabled = true,
            action = "SWITCH_SYMBOLS"
        )
        gestureConfigs[GestureType.PINCH_OUT] = GestureConfig(
            name = "Pinch Out",
            description = "Switch to letters",
            gestureType = GestureType.PINCH_OUT,
            sensitivity = 0.5f,
            isEnabled = true,
            action = "SWITCH_LETTERS"
        )
    }

    fun isGesturesEnabled(): Boolean = gesturesEnabled
    fun setGesturesEnabled(enabled: Boolean) {
        gesturesEnabled = enabled
        TaspPreferences.setGesturesMasterEnabled(context, enabled)
    }

    /**
     * Get all gesture configs.
     */
    fun getAllGestures(): List<GestureConfig> = gestureConfigs.values.toList()

    /**
     * Get gesture config by type.
     */
    fun getGesture(type: GestureType): GestureConfig? = gestureConfigs[type]

    /**
     * Update a gesture config.
     */
    fun updateGesture(type: GestureType, config: GestureConfig) {
        gestureConfigs[type] = config
    }

    /**
     * Enable/disable a specific gesture.
     */
    fun setGestureEnabled(type: GestureType, enabled: Boolean) {
        val config = gestureConfigs[type] ?: return
        gestureConfigs[type] = config.copy(isEnabled = enabled)
        TaspPreferences.setGestureTypeEnabled(context, type.name, enabled)
    }

    /**
     * Set gesture sensitivity.
     */
    fun setGestureSensitivity(type: GestureType, sensitivity: Float) {
        val config = gestureConfigs[type] ?: return
        gestureConfigs[type] = config.copy(sensitivity = sensitivity.coerceIn(0.0f, 1.0f))
    }

    /**
     * Get enabled gestures only.
     */
    fun getEnabledGestures(): List<GestureConfig> =
        gestureConfigs.values.filter { it.isEnabled }.toList()

    /**
     * Reset all gestures to default.
     */
    fun resetToDefaults() {
        gestureConfigs.clear()
        registerDefaultGestures()
    }

    companion object {
        @Volatile
        private var instance: GestureVisualizerManager? = null

        fun getInstance(context: Context): GestureVisualizerManager {
            return instance ?: synchronized(this) {
                instance ?: GestureVisualizerManager(context).also { instance = it }
            }
        }
    }
}
