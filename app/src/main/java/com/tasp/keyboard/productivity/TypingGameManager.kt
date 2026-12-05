package com.tasp.keyboard.productivity

import android.content.Context

/**
 * Typing Games & Challenges - gamified typing practice built into the keyboard.
 *
 * Speed tests, accuracy challenges, and daily typing goals to improve typing skills.
 * All games are accessible from the keyboard settings.
 */
class TypingGameManager(private val context: Context) {

    private var dailyGoalWpm = 40
    private var streakDays = 0
    private var lastActivityDate: String? = null

    fun getDailyGoalWpm(): Int = dailyGoalWpm
    fun setDailyGoalWpm(wpm: Int) { dailyGoalWpm = wpm }

    fun getStreakDays(): Int = streakDays

    /**
     * Record a typing session and update streak.
     */
    fun recordSession(wpm: Double, accuracy: Double, date: String) {
        if (lastActivityDate == null || date != lastActivityDate) {
            // New day - check if consecutive
            if (lastActivityDate != null) {
                val lastDate = java.time.LocalDate.parse(lastActivityDate!!)
                val currentDate = java.time.LocalDate.parse(date)
                if (currentDate == lastDate.plusDays(1)) {
                    streakDays++
                } else if (currentDate != lastDate) {
                    streakDays = 1
                }
            } else {
                streakDays = 1
            }
            lastActivityDate = date
        }
    }

    /**
     * Get typing challenge levels.
     */
    fun getChallengeLevels(): List<ChallengeLevel> {
        return listOf(
            ChallengeLevel("Beginner", 20, 0.85),
            ChallengeLevel("Intermediate", 40, 0.90),
            ChallengeLevel("Advanced", 60, 0.95),
            ChallengeLevel("Expert", 80, 0.98),
            ChallengeLevel("Master", 100, 0.99)
        )
    }

    data class ChallengeLevel(
        val name: String,
        val targetWpm: Int,
        val targetAccuracy: Double
    )

    companion object {
        @Volatile
        private var instance: TypingGameManager? = null

        fun getInstance(context: Context): TypingGameManager {
            return instance ?: synchronized(this) {
                instance ?: TypingGameManager(context).also { instance = it }
            }
        }
    }
}
