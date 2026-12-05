package com.tasp.keyboard.ai

import android.content.Context
import com.tasp.keyboard.util.readTextOrNull
import com.tasp.keyboard.util.writeTextSafely
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Typing Statistics Dashboard - tracks WPM, accuracy, keystrokes, and usage patterns.
 *
 * Provides insights into typing speed, most-used words, daily activity,
 * and progress over time. All data stays on-device.
 */
class TypingStatsManager(private val context: Context) {

    private val statsFile = File(context.filesDir, "typing_stats.json")
    private var dailyStats = mutableMapOf<String, DailyStats>()

    data class DailyStats(
        val date: String,
        var keystrokes: Int = 0,
        var wordsTyped: Int = 0,
        var sessionCount: Int = 0,
        var totalTimeSeconds: Int = 0,
        var corrections: Int = 0,
        var suggestionsAccepted: Int = 0
    )

    data class TypingSession(
        val startTime: Long,
        var endTime: Long = 0,
        var keystrokes: Int = 0,
        var wordsTyped: Int = 0,
        var corrections: Int = 0,
        var suggestionsAccepted: Int = 0
    )

    private var currentSession: TypingSession? = null

    /**
     * Start a new typing session.
     */
    fun startSession() {
        currentSession = TypingSession(startTime = System.currentTimeMillis())
    }

    /**
     * End the current typing session and save stats.
     */
    fun endSession() {
        val session = currentSession ?: return
        val sessionSeconds = ((System.currentTimeMillis() - session.startTime) / 1000).toInt()
        val today = java.time.LocalDate.now().toString()

        dailyStats[today] = dailyStats[today]?.let {
            it.copy(
                keystrokes = it.keystrokes + session.keystrokes,
                wordsTyped = it.wordsTyped + session.wordsTyped,
                sessionCount = it.sessionCount + 1,
                totalTimeSeconds = it.totalTimeSeconds + sessionSeconds,
                corrections = it.corrections + session.corrections,
                suggestionsAccepted = it.suggestionsAccepted + session.suggestionsAccepted
            )
        } ?: DailyStats(
            date = today,
            keystrokes = session.keystrokes,
            wordsTyped = session.wordsTyped,
            sessionCount = 1,
            totalTimeSeconds = sessionSeconds,
            corrections = session.corrections,
            suggestionsAccepted = session.suggestionsAccepted
        )

        currentSession = null
        persistStats()
    }

    /**
     * Record a keystroke.
     */
    fun recordKeystroke() {
        dailyStats.values.firstOrNull { it.date == java.time.LocalDate.now().toString() }?.let {
            it.keystrokes++
        }
        currentSession?.keystrokes++
    }

    /**
     * Record a typed word.
     */
    fun recordWord() {
        dailyStats.values.firstOrNull { it.date == java.time.LocalDate.now().toString() }?.let {
            it.wordsTyped++
        }
        currentSession?.wordsTyped++
    }

    /**
     * Record a correction (backspace/delete).
     */
    fun recordCorrection() {
        dailyStats.values.firstOrNull { it.date == java.time.LocalDate.now().toString() }?.let {
            it.corrections++
        }
        currentSession?.corrections++
    }

    /**
     * Record a suggestion acceptance.
     */
    fun recordSuggestionAccepted() {
        dailyStats.values.firstOrNull { it.date == java.time.LocalDate.now().toString() }?.let {
            it.suggestionsAccepted++
        }
        currentSession?.suggestionsAccepted++
    }

    /**
     * Get stats for a specific date.
     */
    fun statsForDate(date: String): DailyStats? = dailyStats[date]

    /**
     * Get stats for the last N days.
     */
    fun statsForLastNDays(days: Int): List<DailyStats> {
        val today = java.time.LocalDate.now()
        return (0 until days).map { offset ->
            val date = today.minusDays(offset.toLong()).toString()
            dailyStats[date] ?: DailyStats(date = date)
        }.reversed()
    }

    /**
     * Calculate average WPM over the last 7 days.
     */
    fun averageWpm(): Double {
        val weekStats = statsForLastNDays(7)
        val totalWords = weekStats.sumOf { it.wordsTyped }
        val totalMinutes = weekStats.sumOf { it.totalTimeSeconds } / 60.0
        return if (totalMinutes > 0) totalWords / totalMinutes else 0.0
    }

    /**
     * Count consecutive calendar days (ending today or yesterday) with wordsTyped > 0.
     */
    fun streakDays(): Int {
        var cursor = java.time.LocalDate.now()
        if (dailyStats[cursor.toString()]?.wordsTyped == 0) cursor = cursor.minusDays(1)
        var streak = 0
        while (true) {
            val day = dailyStats[cursor.toString()]
            if (day != null && day.wordsTyped > 0) {
                streak++
                cursor = cursor.minusDays(1)
            } else {
                break
            }
        }
        return streak
    }

    /**
     * Best WPM across all tracked days: max of wordsTyped / (totalTimeSeconds/60).
     */
    fun bestWpm(): Double {
        return dailyStats.values
            .filter { it.totalTimeSeconds > 0 }
            .maxOfOrNull { it.wordsTyped.toDouble() / (it.totalTimeSeconds / 60.0) }
            ?: 0.0
    }

    /**
     * Calculate accuracy percentage over the last 7 days.
     */
    fun averageAccuracy(): Double {
        val weekStats = statsForLastNDays(7)
        val totalKeystrokes = weekStats.sumOf { it.keystrokes }
        val totalCorrections = weekStats.sumOf { it.corrections }
        return if (totalKeystrokes > 0) ((totalKeystrokes - totalCorrections).toDouble() / totalKeystrokes) * 100 else 100.0
    }

    private fun persistStats() {
        val arr = JSONArray()
        dailyStats.values.forEach { stats ->
            arr.put(
                JSONObject(
                    mapOf(
                        "date" to stats.date,
                        "keystrokes" to stats.keystrokes,
                        "wordsTyped" to stats.wordsTyped,
                        "sessionCount" to stats.sessionCount,
                        "totalTimeSeconds" to stats.totalTimeSeconds,
                        "corrections" to stats.corrections,
                        "suggestionsAccepted" to stats.suggestionsAccepted
                    )
                )
            )
        }
        writeTextSafely(statsFile, arr.toString())
    }

    fun loadStats() {
        readTextOrNull(statsFile)?.let { text ->
            runCatching {
                val arr = JSONArray(text)
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    dailyStats[obj.getString("date")] = DailyStats(
                        date = obj.getString("date"),
                        keystrokes = obj.optInt("keystrokes", 0),
                        wordsTyped = obj.optInt("wordsTyped", 0),
                        sessionCount = obj.optInt("sessionCount", 0),
                        totalTimeSeconds = obj.optInt("totalTimeSeconds", 0),
                        corrections = obj.optInt("corrections", 0),
                        suggestionsAccepted = obj.optInt("suggestionsAccepted", 0)
                    )
                }
            }
        }
    }

    companion object {
        @Volatile
        private var instance: TypingStatsManager? = null

        fun getInstance(context: Context): TypingStatsManager {
            return instance ?: synchronized(this) {
                instance ?: TypingStatsManager(context).also { instance = it; it.loadStats() }
            }
        }
    }
}
