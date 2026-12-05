package com.tasp.keyboard.theme

import android.content.Context

/**
 * Animation Manager - keyboard animations and visual transitions.
 *
 * Controls key press animations, popup transitions, theme transitions,
 * gesture feedback animations, and celebratory effects.
 */
data class AnimationConfig(
    val keyPressDuration: Long = 100, // ms
    val keyPressScale: Float = 0.92f,
    val popupShowDuration: Long = 150, // ms
    val popupHideDuration: Long = 100, // ms
    val themeTransitionDuration: Long = 300, // ms
    val suggestionAppearDuration: Long = 200, // ms
    val celebrationParticleCount: Int = 12,
    val hapticOnKeyPress: Boolean = true,
    val visualRipple: Boolean = true
)

enum class AnimationStyle {
    NONE, SUBTLE, MODERATE, EXPRESSIVE, FLAMBOYANT
}

class KeyboardAnimationManager(private val context: Context) {

    private var animationsEnabled = true
    private var animationStyle = AnimationStyle.MODERATE
    private var config = AnimationConfig()

    fun isAnimationsEnabled(): Boolean = animationsEnabled
    fun setAnimationsEnabled(enabled: Boolean) { animationsEnabled = enabled }

    fun getAnimationStyle(): AnimationStyle = animationStyle
    fun setAnimationStyle(style: AnimationStyle) {
        animationStyle = style
        config = when (style) {
            AnimationStyle.NONE -> AnimationConfig(
                keyPressDuration = 0, keyPressScale = 1.0f,
                popupShowDuration = 0, popupHideDuration = 0,
                themeTransitionDuration = 0, suggestionAppearDuration = 0,
                celebrationParticleCount = 0, hapticOnKeyPress = false, visualRipple = false
            )
            AnimationStyle.SUBTLE -> AnimationConfig(
                keyPressDuration = 80, keyPressScale = 0.96f,
                popupShowDuration = 100, popupHideDuration = 80,
                themeTransitionDuration = 200, suggestionAppearDuration = 150,
                celebrationParticleCount = 6, hapticOnKeyPress = true, visualRipple = false
            )
            AnimationStyle.MODERATE -> AnimationConfig(
                keyPressDuration = 100, keyPressScale = 0.92f,
                popupShowDuration = 150, popupHideDuration = 100,
                themeTransitionDuration = 300, suggestionAppearDuration = 200,
                celebrationParticleCount = 12, hapticOnKeyPress = true, visualRipple = true
            )
            AnimationStyle.EXPRESSIVE -> AnimationConfig(
                keyPressDuration = 120, keyPressScale = 0.88f,
                popupShowDuration = 200, popupHideDuration = 120,
                themeTransitionDuration = 400, suggestionAppearDuration = 250,
                celebrationParticleCount = 20, hapticOnKeyPress = true, visualRipple = true
            )
            AnimationStyle.FLAMBOYANT -> AnimationConfig(
                keyPressDuration = 150, keyPressScale = 0.85f,
                popupShowDuration = 250, popupHideDuration = 150,
                themeTransitionDuration = 500, suggestionAppearDuration = 300,
                celebrationParticleCount = 30, hapticOnKeyPress = true, visualRipple = true
            )
        }
    }

    fun getConfig(): AnimationConfig = config

    /**
     * Get scale factor for key press animation based on style.
     */
    fun getKeyPressScale(): Float = config.keyPressScale

    /**
     * Get duration for key press animation.
     */
    fun getKeyPressDuration(): Long = config.keyPressDuration

    companion object {
        @Volatile
        private var instance: KeyboardAnimationManager? = null

        fun getInstance(context: Context): KeyboardAnimationManager {
            return instance ?: synchronized(this) {
                instance ?: KeyboardAnimationManager(context).also { instance = it }
            }
        }
    }
}
