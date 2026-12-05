package com.tasp.keyboard.productivity

import android.content.Context

/**
 * Productivity Features - meeting notes, task creation, calendar integration.
 *
 * Turn typed text into actionable items: meeting notes, tasks, calendar events.
 * Detects dates, times, and action items in real-time.
 */
data class DetectedAction(
    val type: ActionType,
    val text: String,
    val confidence: Double,
    val suggestedAction: String
)

enum class ActionType {
    MEETING, TASK, REMINDER, EVENT, CONTACT, ADDRESS, PHONE, EMAIL, URL
}

class ProductivityManager(private val context: Context) {

    private val meetingKeywords = listOf("meeting", "call", "conference", "standup", "sync")
    private val taskKeywords = listOf("todo", "task", "action", "follow up", "reminder")
    private val reminderKeywords = listOf("remind me", "don't forget", "remember to")

    /**
     * Detect actionable items in typed text.
     */
    fun detectActions(text: String): List<DetectedAction> {
        val actions = mutableListOf<DetectedAction>()
        val lower = text.lowercase()

        meetingKeywords.forEach { kw ->
            if (lower.contains(kw)) {
                actions.add(DetectedAction(ActionType.MEETING, text, 0.8, "Create meeting event"))
            }
        }

        taskKeywords.forEach { kw ->
            if (lower.contains(kw)) {
                actions.add(DetectedAction(ActionType.TASK, text, 0.75, "Create task"))
            }
        }

        reminderKeywords.forEach { kw ->
            if (lower.contains(kw)) {
                actions.add(DetectedAction(ActionType.REMINDER, text, 0.85, "Set reminder"))
            }
        }

        // Detect dates and times
        val dateRegex = kotlin.text.Regex("\\b\\d{1,2}[/\\-]\\d{1,2}[/\\-]\\d{2,4}\\b")
        if (dateRegex.containsMatchIn(text)) {
            actions.add(DetectedAction(ActionType.EVENT, text, 0.7, "Add to calendar"))
        }

        val timeRegex = kotlin.text.Regex("\\b\\d{1,2}:\\d{2}\\b")
        if (timeRegex.containsMatchIn(text)) {
            actions.add(DetectedAction(ActionType.EVENT, text, 0.6, "Schedule at this time"))
        }

        return actions.distinctBy { it.type }
    }

    /**
     * Create a meeting event from detected text.
     */
    fun createMeetingEvent(text: String): String {
        return "Meeting created: $text"
    }

    /**
     * Create a task from detected text.
     */
    fun createTask(text: String): String {
        return "Task created: $text"
    }

    companion object {
        @Volatile
        private var instance: ProductivityManager? = null

        fun getInstance(context: Context): ProductivityManager {
            return instance ?: synchronized(this) {
                instance ?: ProductivityManager(context).also { instance = it }
            }
        }
    }
}
