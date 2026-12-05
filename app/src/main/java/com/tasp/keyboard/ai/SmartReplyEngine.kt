package com.tasp.keyboard.ai

import android.content.Context

/**
 * Smart Reply Suggestions - AI-generated contextual replies.
 *
 * Analyzes incoming message context and suggests appropriate responses
 * that can be inserted with one tap.
 */
class SmartReplyEngine(private val context: Context) {

    private val replyTemplates = mapOf(
        "hello" to listOf("Hi there!", "Hello!", "Hey! How can I help you?"),
        "thanks" to listOf("You're welcome!", "No problem!", "Glad I could help!"),
        "yes" to listOf("Yes, that works for me.", "Sure, I'm in.", "Absolutely!"),
        "no" to listOf("No, I can't make it.", "Unfortunately not.", "Maybe another time."),
        "meeting" to listOf("I'll be there.", "Can we reschedule?", "What time is the meeting?"),
        "call" to listOf("I'll call you back.", "Can you call me later?", "I'm available now."),
        "busy" to listOf("I'm busy right now, can we talk later?", "In a meeting, will call you back.", "Not available at the moment."),
        "running late" to listOf("Running late, be there in 10 minutes.", "Stuck in traffic, sorry!", "On my way, just delayed."),
        "congratulations" to listOf("Congrats!", "Well done!", "So happy for you!"),
        "sorry" to listOf("No worries!", "It's okay.", "Don't apologize, it's fine."),
        "goodbye" to listOf("Bye!", "Goodbye!", "Talk to you soon!"),
        "love" to listOf("Love you too!", "❤️", "Aw, thank you!")
    )

    /**
     * Generate smart replies based on incoming message context.
     */
    fun suggestReplies(incomingText: String): List<String> {
        if (incomingText.isBlank()) return emptyList()

        val lowerText = incomingText.lowercase()
        val suggestions = mutableListOf<String>()

        // Match keywords to reply templates
        replyTemplates.forEach { (keyword, replies) ->
            if (lowerText.contains(keyword)) {
                suggestions.addAll(replies.take(2))
            }
        }

        // Default replies if no keyword matched
        if (suggestions.isEmpty()) {
            suggestions.addAll(listOf(
                "Got it, thanks!",
                "I'll get back to you on that.",
                "Sounds good!",
                "Can you tell me more?"
            ))
        }

        return suggestions.distinct().take(5)
    }

    companion object {
        @Volatile
        private var instance: SmartReplyEngine? = null

        fun getInstance(context: Context): SmartReplyEngine {
            return instance ?: synchronized(this) {
                instance ?: SmartReplyEngine(context).also { instance = it }
            }
        }
    }
}
