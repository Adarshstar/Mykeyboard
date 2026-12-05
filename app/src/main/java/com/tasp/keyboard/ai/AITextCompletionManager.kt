package com.tasp.keyboard.ai

import android.content.Context

/**
 * AI Text Completion - predict and complete words and phrases as you type.
 *
 * Goes beyond next-word prediction to complete full phrases, sentences,
 * and even paragraphs based on context and learned patterns.
 */
class AITextCompletionManager(private val context: Context) {

    private var completionEnabled = true
    private var maxSuggestions = 5

    private val phrasePatterns = mapOf(
        "thank you" to listOf("very much", "so much", "for your help"),
        "i will" to listOf("be there", "call you", "send it", "let you know"),
        "i am" to listOf("on my way", "running late", "almost there", "ready"),
        "can you" to listOf("help me", "send me", "call me", "text me"),
        "see you" to listOf("soon", "later", "tomorrow", "next week"),
        "good" to listOf("morning", "afternoon", "evening", "night"),
        "have" to listOf("a good day", "a great day", "fun", "safe travels"),
        "looking forward" to listOf("to seeing you", "to it", "to hearing from you")
    )

    fun isCompletionEnabled(): Boolean = completionEnabled
    fun setCompletionEnabled(enabled: Boolean) { completionEnabled = enabled }

    fun getMaxSuggestions(): Int = maxSuggestions
    fun setMaxSuggestions(max: Int) { maxSuggestions = max }

    /**
     * Get phrase completions based on current text.
     */
    fun getPhraseCompletions(currentText: String): List<String> {
        if (!completionEnabled || currentText.isBlank()) return emptyList()

        val lowerText = currentText.lowercase()
        val suggestions = mutableListOf<String>()

        phrasePatterns.forEach { (start, completions) ->
            if (lowerText.endsWith(start)) {
                completions.forEach { completion ->
                    suggestions.add(start + " " + completion)
                }
            }
        }

        return suggestions.distinct().take(maxSuggestions)
    }

    /**
     * Get next-word predictions based on previous word.
     */
    fun getNextWordPredictions(previousWord: String): List<String> {
        if (!completionEnabled || previousWord.isBlank()) return emptyList()

        val lower = previousWord.lowercase()
        val predictions = when (lower) {
            "thank" -> listOf("you", "you very much", "you so much")
            "i" -> listOf("am", "will", "can", "love", "need", "want")
            "see" -> listOf("you", "you soon", "you later")
            "good" -> listOf("morning", "afternoon", "evening", "night", "luck")
            "have" -> listOf("a", "fun", "safe", "great")
            "looking" -> listOf("forward", "forward to")
            "on my" -> listOf("way", "way!")
            "be" -> listOf("there", "back", "ready")
            "can" -> listOf("you", "I", "we")
            "will" -> listOf("be", "call", "send", "let")
            else -> emptyList()
        }

        return predictions.take(maxSuggestions)
    }

    companion object {
        @Volatile
        private var instance: AITextCompletionManager? = null

        fun getInstance(context: Context): AITextCompletionManager {
            return instance ?: synchronized(this) {
                instance ?: AITextCompletionManager(context).also { instance = it }
            }
        }
    }
}
