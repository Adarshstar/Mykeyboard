package com.tasp.keyboard.accessibility

import android.content.Context

/**
 * Accessibility Enhancements - support for users with motor, visual, or cognitive impairments.
 *
 * Features:
 * - Larger key targets for motor impairments
 * - High contrast themes for visual impairments
 * - Audio feedback for key presses
 * - Scan mode for switch access
 * - Voice navigation hints
 */
class AccessibilityManager(private val context: Context) {

    private var largeKeysEnabled = false
    private var highContrastEnabled = false
    private var audioFeedbackEnabled = false
    private var scanModeEnabled = false
    private var voiceNavigationEnabled = false

    fun isLargeKeysEnabled(): Boolean = largeKeysEnabled
    fun setLargeKeysEnabled(enabled: Boolean) { largeKeysEnabled = enabled }

    fun isHighContrastEnabled(): Boolean = highContrastEnabled
    fun setHighContrastEnabled(enabled: Boolean) { highContrastEnabled = enabled }

    fun isAudioFeedbackEnabled(): Boolean = audioFeedbackEnabled
    fun setAudioFeedbackEnabled(enabled: Boolean) { audioFeedbackEnabled = enabled }

    fun isScanModeEnabled(): Boolean = scanModeEnabled
    fun setScanModeEnabled(enabled: Boolean) { scanModeEnabled = enabled }

    fun isVoiceNavigationEnabled(): Boolean = voiceNavigationEnabled
    fun setVoiceNavigationEnabled(enabled: Boolean) { voiceNavigationEnabled = enabled }

    /**
     * Get key size multiplier based on accessibility settings.
     */
    fun getKeySizeMultiplier(): Float {
        return if (largeKeysEnabled) 1.4f else 1.0f
    }

    /**
     * Get key spacing multiplier for better targeting.
     */
    fun getKeySpacingMultiplier(): Float {
        return if (largeKeysEnabled) 1.3f else 1.0f
    }

    /**
     * Get contrast level for text rendering.
     */
    fun getContrastLevel(): Float {
        return if (highContrastEnabled) 1.5f else 1.0f
    }

    companion object {
        @Volatile
        private var instance: AccessibilityManager? = null

        fun getInstance(context: Context): AccessibilityManager {
            return instance ?: synchronized(this) {
                instance ?: AccessibilityManager(context).also { instance = it }
            }
        }
    }
}
