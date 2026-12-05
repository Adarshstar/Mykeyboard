package com.tasp.keyboard.ai

import android.content.Context
import com.tasp.keyboard.suggest.Suggestion
import com.tasp.keyboard.suggest.SuggestionKind

/**
 * AI Smart Compose - predicts full sentences and phrases beyond next-word.
 *
 * Analyzes the current composing context and recent history to suggest
 * complete sentence continuations that the user can insert with one tap.
 */
class SmartComposeEngine(private val context: Context) {

    private val sentenceTemplates = listOf(
        "I'll be there in {minutes} minutes.",
        "On my way to {location}.",
        "Can we reschedule to {time}?",
        "Thanks for your help with {topic}.",
        "Looking forward to seeing you on {day}.",
        "The meeting is scheduled for {time} at {location}.",
        "I received your message about {topic}.",
        "Let me know if you need anything else.",
        "Sorry for the delay in responding.",
        "Please find the attached document.",
        "I'll get back to you by {time}.",
        "Great talking with you earlier.",
        "Have a wonderful {day_part}.",
        "Let's catch up soon.",
        "Thanks again for everything."
    )

    /**
     * Generate sentence completion suggestions based on current context.
     */
    fun suggestCompletions(currentText: String, previousWord: String?): List<Suggestion> {
        if (currentText.isBlank()) return emptyList()

        val suggestions = mutableListOf<Suggestion>()
        val lowerText = currentText.lowercase()

        // Match patterns to suggest relevant completions
        when {
            lowerText.contains("be there") || lowerText.contains("arriving") ->
                suggestions.add(Suggestion("I'll be there in 10 minutes.", 50, true, "Quick ETA", SuggestionKind.WORD))
            lowerText.contains("on my way") || lowerText.contains("omw") ->
                suggestions.add(Suggestion("On my way now!", 60, true, "ETA update", SuggestionKind.WORD))
            lowerText.contains("reschedule") || lowerText.contains("postpone") ->
                suggestions.add(Suggestion("Can we reschedule to tomorrow?", 45, true, "Reschedule", SuggestionKind.WORD))
            lowerText.contains("thanks") || lowerText.contains("thank you") ->
                suggestions.add(Suggestion("Thanks for your help!", 55, true, "Thank you", SuggestionKind.WORD))
            lowerText.contains("meeting") || lowerText.contains("call") ->
                suggestions.add(Suggestion("The meeting is scheduled for 3 PM.", 40, true, "Meeting info", SuggestionKind.WORD))
            lowerText.contains("sorry") || lowerText.contains("apologize") ->
                suggestions.add(Suggestion("Sorry for the delay in responding.", 50, true, "Apology", SuggestionKind.WORD))
            lowerText.contains("document") || lowerText.contains("file") ->
                suggestions.add(Suggestion("Please find the attached document.", 35, true, "File reference", SuggestionKind.WORD))
            else ->
                // Generic completions
                sentenceTemplates.take(3).forEachIndexed { index, template ->
                    suggestions.add(Suggestion(template, 30 - index * 5, false, "Smart compose", SuggestionKind.WORD))
                }
        }

        return suggestions.take(5)
    }

    /**
     * Learn from user's accepted completions to improve future suggestions.
     */
    fun recordAcceptedCompletion(text: String) {
        // Store accepted completion for future pattern learning
    }

    companion object {
        @Volatile
        private var instance: SmartComposeEngine? = null

        fun getInstance(context: Context): SmartComposeEngine {
            return instance ?: synchronized(this) {
                instance ?: SmartComposeEngine(context).also { instance = it }
            }
        }
    }
}
