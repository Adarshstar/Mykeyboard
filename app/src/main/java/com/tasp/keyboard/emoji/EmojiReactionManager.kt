package com.tasp.keyboard.emoji

import android.content.Context

/**
 * Emoji Reaction Manager - quick emoji reactions for messages.
 *
 * Provides one-tap emoji reactions for common message types,
 * custom reaction sets, and frequently used emojis.
 */
data class EmojiReaction(
    val id: String,
    val emoji: String,
    val label: String,
    val category: String,
    val useCount: Int = 0
)

class EmojiReactionManager(private val context: Context) {

    private var reactionsEnabled = true
    private val defaultReactions = listOf(
        EmojiReaction("like", "👍", "Like", "General"),
        EmojiReaction("love", "❤️", "Love", "General"),
        EmojiReaction("laugh", "😂", "Laugh", "General"),
        EmojiReaction("wow", "😮", "Wow", "General"),
        EmojiReaction("sad", "😢", "Sad", "General"),
        EmojiReaction("angry", "😡", "Angry", "General"),
        EmojiReaction("thank_you", "🙏", "Thank You", "Polite"),
        EmojiReaction("ok", "👌", "OK", "General"),
        EmojiReaction("celebrate", "🎉", "Celebrate", "General"),
        EmojiReaction("thinking", "🤔", "Thinking", "General"),
        EmojiReaction("fire", "🔥", "Fire", "Slang"),
        EmojiReaction("100", "💯", "Hundred", "Slang"),
        EmojiReaction("heart_eyes", "😍", "Heart Eyes", "Romantic"),
        EmojiReaction("kiss", "😘", "Kiss", "Romantic"),
        EmojiReaction("clap", "👏", "Clap", "General"),
        EmojiReaction("pray", "🙏", "Pray", "Polite"),
        EmojiReaction("crossed_fingers", "🤞", "Crossed Fingers", "General"),
        EmojiReaction("coffee", "☕", "Coffee", "Food"),
        EmojiReaction("pizza", "🍕", "Pizza", "Food"),
        EmojiReaction("beer", "🍺", "Beer", "Drinks")
    )

    private var customReactions = mutableListOf<EmojiReaction>()
    private var recentReactions = mutableListOf<EmojiReaction>()

    fun isReactionsEnabled(): Boolean = reactionsEnabled
    fun setReactionsEnabled(enabled: Boolean) { reactionsEnabled = enabled }

    /**
     * Get all default reactions.
     */
    fun getDefaultReactions(): List<EmojiReaction> = defaultReactions

    /**
     * Get all custom reactions.
     */
    fun getCustomReactions(): List<EmojiReaction> = customReactions.toList()

    /**
     * Get recent reactions (most recently used).
     */
    fun getRecentReactions(limit: Int = 10): List<EmojiReaction> =
        recentReactions.take(limit)

    /**
     * Get reactions by category.
     */
    fun getReactionsByCategory(category: String): List<EmojiReaction> {
        val all = defaultReactions + customReactions
        return all.filter { it.category == category }
    }

    /**
     * Get all categories.
     */
    fun getCategories(): List<String> =
        (defaultReactions + customReactions).map { it.category }.distinct()

    /**
     * Add a custom reaction.
     */
    fun addCustomReaction(reaction: EmojiReaction) {
        customReactions.removeAll { it.id == reaction.id }
        customReactions.add(reaction)
    }

    /**
     * Remove a custom reaction.
     */
    fun removeCustomReaction(id: String) {
        customReactions.removeAll { it.id == id }
    }

    /**
     * Record a reaction usage (for recent tracking).
     */
    fun recordReactionUse(reactionId: String) {
        val reaction = (defaultReactions + customReactions).find { it.id == reactionId }
        if (reaction != null) {
            // Move to front of recent list
            recentReactions.removeAll { it.id == reactionId }
            recentReactions.add(0, reaction)
            // Keep only last 20
            if (recentReactions.size > 20) {
                recentReactions = recentReactions.take(20).toMutableList()
            }
        }
    }

    /**
     * Search reactions by emoji or label.
     */
    fun searchReactions(query: String): List<EmojiReaction> {
        if (query.isBlank()) return defaultReactions
        val q = query.lowercase()
        return (defaultReactions + customReactions).filter {
            it.emoji.lowercase().contains(q) ||
            it.label.lowercase().contains(q) ||
            it.category.lowercase().contains(q)
        }
    }

    companion object {
        @Volatile
        private var instance: EmojiReactionManager? = null

        fun getInstance(context: Context): EmojiReactionManager {
            return instance ?: synchronized(this) {
                instance ?: EmojiReactionManager(context).also { instance = it }
            }
        }
    }
}
