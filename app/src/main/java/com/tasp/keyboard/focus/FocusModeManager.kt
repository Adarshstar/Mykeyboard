package com.tasp.keyboard.focus

import android.content.Context
import java.time.LocalDateTime

/**
 * Focus Mode & Screen Time - distraction-free typing with usage limits.
 *
 * Helps users stay focused by tracking typing time, setting app-specific limits,
 * and providing focus sessions with break reminders.
 */
class FocusModeManager(private val context: Context) {

    private var focusModeEnabled = false
    private var dailyTimeLimitMinutes = 120 // 2 hours default
    private var sessionStartTime: Long? = null
    private var todayTypedMinutes = 0

    data class FocusSession(
        val startTime: Long,
        var endTime: Long = 0,
        var minutesTyped: Int = 0,
        var appsUsed: MutableSet<String> = mutableSetOf()
    )

    private val sessions = mutableListOf<FocusSession>()

    fun isFocusModeEnabled(): Boolean = focusModeEnabled

    fun setFocusModeEnabled(enabled: Boolean) {
        focusModeEnabled = enabled
        if (enabled) {
            sessionStartTime = System.currentTimeMillis()
            sessions.add(FocusSession(startTime = sessionStartTime!!))
        } else {
            sessionStartTime = null
        }
    }

    fun getDailyTimeLimitMinutes(): Int = dailyTimeLimitMinutes

    fun setDailyTimeLimitMinutes(minutes: Int) {
        dailyTimeLimitMinutes = minutes
    }

    fun getTodayTypedMinutes(): Int = todayTypedMinutes

    fun addTypedMinutes(minutes: Int) {
        todayTypedMinutes += minutes
        sessions.lastOrNull()?.let { it.minutesTyped += minutes }
    }

    fun isTimeLimitReached(): Boolean = todayTypedMinutes >= dailyTimeLimitMinutes

    fun getSessions(): List<FocusSession> = sessions.toList()

    fun recordAppUsed(packageName: String) {
        sessions.lastOrNull()?.appsUsed?.add(packageName)
    }

    companion object {
        @Volatile
        private var instance: FocusModeManager? = null

        fun getInstance(context: Context): FocusModeManager {
            return instance ?: synchronized(this) {
                instance ?: FocusModeManager(context).also { instance = it }
            }
        }
    }
}
