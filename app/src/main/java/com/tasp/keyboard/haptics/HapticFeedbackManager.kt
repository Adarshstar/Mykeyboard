package com.tasp.keyboard.haptics

import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator

/**
 * Advanced Haptic Feedback Patterns - distinct vibrations for different actions.
 *
 * Provides tactile feedback that helps users type without looking, reduces errors,
 * and makes the keyboard feel premium and responsive.
 */
class HapticFeedbackManager(private val context: Context) {

    private val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator

    private var enabled = true

    fun setEnabled(enabled: Boolean) {
        this.enabled = enabled
    }

    fun isEnabled(): Boolean = enabled

    /**
     * Key press - light, crisp tap
     */
    fun keyPress() {
        if (!enabled || !vibrator.hasVibrator()) return
        vibrator.vibrate(VibrationEffect.createOneShot(12, VibrationEffect.DEFAULT_AMPLITUDE))
    }

    /**
     * Key press with shift active - slightly stronger
     */
    fun keyPressShifted() {
        if (!enabled || !vibrator.hasVibrator()) return
        vibrator.vibrate(VibrationEffect.createOneShot(18, VibrationEffect.DEFAULT_AMPLITUDE))
    }

    /**
     * Spacebar - medium tap
     */
    fun spacebar() {
        if (!enabled || !vibrator.hasVibrator()) return
        vibrator.vibrate(VibrationEffect.createOneShot(15, VibrationEffect.DEFAULT_AMPLITUDE))
    }

    /**
     * Backspace - soft tap
     */
    fun backspace() {
        if (!enabled || !vibrator.hasVibrator()) return
        vibrator.vibrate(VibrationEffect.createOneShot(10, VibrationEffect.DEFAULT_AMPLITUDE))
    }

    /**
     * Enter/Return - stronger tap
     */
    fun enter() {
        if (!enabled || !vibrator.hasVibrator()) return
        vibrator.vibrate(VibrationEffect.createOneShot(25, VibrationEffect.DEFAULT_AMPLITUDE))
    }

    /**
     * Mode switch (letters → symbols) - pattern pulse
     */
    fun modeSwitch() {
        if (!enabled || !vibrator.hasVibrator()) return
        vibrator.vibrate(VibrationEffect.createWaveform(
            longArrayOf(0, 20, 40, 20, 60),
            intArrayOf(0, 60, 0, 40, 0),
            -1
        ))
    }

    /**
     * Emoji selected - playful double-tap
     */
    fun emojiSelected() {
        if (!enabled || !vibrator.hasVibrator()) return
        vibrator.vibrate(VibrationEffect.createWaveform(
            longArrayOf(0, 15, 30, 15),
            intArrayOf(0, 50, 0, 50),
            -1
        ))
    }

    /**
     * Suggestion accepted - gentle confirmation
     */
    fun suggestionAccepted() {
        if (!enabled || !vibrator.hasVibrator()) return
        vibrator.vibrate(VibrationEffect.createOneShot(20, VibrationEffect.DEFAULT_AMPLITUDE))
    }

    /**
     * Error/wrong input - distinct error buzz
     */
    fun error() {
        if (!enabled || !vibrator.hasVibrator()) return
        vibrator.vibrate(VibrationEffect.createWaveform(
            longArrayOf(0, 50, 50, 50),
            intArrayOf(0, 80, 0, 80),
            -1
        ))
    }

    /**
     * Long press activated - sustained pulse
     */
    fun longPress() {
        if (!enabled || !vibrator.hasVibrator()) return
        vibrator.vibrate(VibrationEffect.createOneShot(80, VibrationEffect.DEFAULT_AMPLITUDE))
    }

    /**
     * Autocorrect applied - subtle indication
     */
    fun autocorrectApplied() {
        if (!enabled || !vibrator.hasVibrator()) return
        vibrator.vibrate(VibrationEffect.createOneShot(8, VibrationEffect.DEFAULT_AMPLITUDE))
    }

    companion object {
        @Volatile
        private var instance: HapticFeedbackManager? = null

        fun getInstance(context: Context): HapticFeedbackManager {
            return instance ?: synchronized(this) {
                instance ?: HapticFeedbackManager(context).also { instance = it }
            }
        }
    }
}
