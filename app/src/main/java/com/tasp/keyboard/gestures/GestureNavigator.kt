package com.tasp.keyboard.gestures

import android.view.MotionEvent
import kotlin.math.sqrt

/**
 * Gesture Navigation - swipe gestures on the keyboard for common actions.
 *
 * Swipe left/right on spacebar = move cursor
 * Swipe up from any key = capitalize word
 * Swipe left two fingers = delete word
 * Swipe right two fingers = select word
 * Three-finger swipe up = clipboard history
 * Three-finger swipe down = quick phrases
 */
class GestureNavigator {

    enum class Gesture {
        CURSOR_LEFT, CURSOR_RIGHT,
        CAPITALIZE_WORD, DELETE_WORD, SELECT_WORD,
        SHOW_CLIPBOARD, SHOW_PHRASES,
        NONE
    }

    private var startX = 0f
    private var startY = 0f
    private var startTime = 0L
    private var fingerCount = 0

    private val minSwipeDistance = 60f
    private val maxSwipeDuration = 500L

    fun onTouchDown(x: Float, y: Float, pointerCount: Int, time: Long) {
        startX = x
        startY = y
        startTime = time
        fingerCount = pointerCount
    }

    fun onTouchUp(x: Float, y: Float, time: Long): Gesture {
        val dx = x - startX
        val dy = y - startY
        val duration = time - startTime
        val distance = sqrt(dx * dx + dy * dy)

        if (duration > maxSwipeDuration || distance < minSwipeDistance) {
            return Gesture.NONE
        }

        val isVertical = abs(dy) > abs(dx)

        return when {
            fingerCount >= 3 && isVertical && dy < -minSwipeDistance -> Gesture.SHOW_CLIPBOARD
            fingerCount >= 3 && isVertical && dy > minSwipeDistance -> Gesture.SHOW_PHRASES
            fingerCount < 3 && !isVertical && dx < -minSwipeDistance -> Gesture.CURSOR_LEFT
            fingerCount < 3 && !isVertical && dx > minSwipeDistance -> Gesture.CURSOR_RIGHT
            fingerCount < 3 && isVertical && dy < -minSwipeDistance -> Gesture.CAPITALIZE_WORD
            fingerCount == 2 && isVertical && dy > minSwipeDistance -> Gesture.DELETE_WORD
            fingerCount == 2 && !isVertical && dx > minSwipeDistance -> Gesture.SELECT_WORD
            else -> Gesture.NONE
        }
    }

    fun onCancel() {
        // Reset state
    }

    private fun abs(v: Float): Float = if (v < 0) -v else v

    companion object {
        @Volatile
        private var instance: GestureNavigator? = null

        fun getInstance(): GestureNavigator {
            return instance ?: synchronized(this) {
                instance ?: GestureNavigator().also { instance = it }
            }
        }
    }
}
