package com.tasp.keyboard.ai

import android.content.Context

/**
 * Context-Aware Emoji Suggestions - suggests emojis based on what you're typing.
 *
 * Detects emotional context, topics, and patterns to surface relevant emojis
 * alongside word suggestions, without needing to open the emoji picker.
 */
class EmojiSuggestionEngine(private val context: Context) {

    private val emojiMap = mapOf(
        "happy" to listOf("😊", "😄", "🥰", "😃"),
        "sad" to listOf("😢", "😞", "💔", "😔"),
        "love" to listOf("❤️", "😍", "🥰", "😘"),
        "angry" to listOf("😠", "😡", "🤬", "💢"),
        "laugh" to listOf("😂", "🤣", "😆", "😹"),
        "think" to listOf("🤔", "🧐", "🤨", "💭"),
        "fire" to listOf("🔥", "⚡", "🌋"),
        "coffee" to listOf("☕", "🫖", "🥤"),
        "pizza" to listOf("🍕", "🍝", "🍔"),
        "birthday" to listOf("🎂", "🎈", "🎉", "🎁"),
        "travel" to listOf("✈️", "🏖️", "🏔️", "🗺️"),
        "work" to listOf("💼", "📊", "🖥️", "📋"),
        "money" to listOf("💰", "💵", "💳", "💸"),
        "time" to listOf("⏰", "⏳", "🕐", "📅"),
        "success" to listOf("✅", "🎯", "🏆", "🥇"),
        "warning" to listOf("⚠️", "🚨", "🛑", "❗")
    )

    private val positiveWords = listOf("happy", "great", "awesome", "excited", "love", "amazing", "wonderful")
    private val negativeWords = listOf("sad", "bad", "terrible", "angry", "hate", "awful", "disappointed")

    /**
     * Suggest emojis based on the current typing context.
     */
    fun suggestEmojis(currentText: String): List<String> {
        if (currentText.isBlank()) return emptyList()

        val lowerText = currentText.lowercase()
        val suggested = mutableListOf<String>()

        // Check for keyword matches
        emojiMap.forEach { (keyword, emojis) ->
            if (lowerText.contains(keyword)) {
                suggested.addAll(emojis.take(2))
            }
        }

        // Sentiment-based suggestions
        val hasPositive = positiveWords.any { lowerText.contains(it) }
        val hasNegative = negativeWords.any { lowerText.contains(it) }

        if (hasPositive && suggested.isEmpty()) {
            suggested.addAll(listOf("😊", "😄", "❤️"))
        } else if (hasNegative && suggested.isEmpty()) {
            suggested.addAll(listOf("😢", "😞", "💔"))
        }

        return suggested.distinct().take(6)
    }

    companion object {
        @Volatile
        private var instance: EmojiSuggestionEngine? = null

        fun getInstance(context: Context): EmojiSuggestionEngine {
            return instance ?: synchronized(this) {
                instance ?: EmojiSuggestionEngine(context).also { instance = it }
            }
        }
    }
}
