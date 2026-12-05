package com.tasp.keyboard.emoji

import android.content.Context

/**
 * Emoji Kitchen - mix and match emojis to create custom combinations.
 *
 * Combine two emojis to create unique stickers (e.g., 😂 + ❤️ = laughing with love).
 * All combinations generated locally, no cloud dependency.
 */
class EmojiKitchenManager(private val context: Context) {

    private val mixableEmojis = listOf(
        "😂", "❤️", "😍", "😭", "😡", "🤔", "🎉", "🔥", "💯", "😊",
        "😅", "😎", "🤗", "😴", "🤯", "😇", "😈", "👻", "👽", "🤖"
    )

    private val combinations = mutableMapOf<String, String>()

    /**
     * Get available emojis for mixing.
     */
    fun getMixableEmojis(): List<String> = mixableEmojis

    /**
     * Mix two emojis to create a combination key.
     * Returns a combination identifier that can be used to look up or generate the mixed emoji.
     */
    fun mix(emoji1: String, emoji2: String): String {
        val key = listOf(emoji1, emoji2).sorted().joinToString("+")
        return combinations.getOrPut(key) {
            // Generate a combination key (in a real implementation, this would render a custom sticker)
            "MIX:$emoji1+$emoji2"
        }
    }

    /**
     * Get all saved combinations.
     */
    fun getCombinations(): Map<String, String> = combinations.toMap()

    /**
     * Save a custom combination.
     */
    fun saveCombination(key: String, result: String) {
        combinations[key] = result
    }

    companion object {
        @Volatile
        private var instance: EmojiKitchenManager? = null

        fun getInstance(context: Context): EmojiKitchenManager {
            return instance ?: synchronized(this) {
                instance ?: EmojiKitchenManager(context).also { instance = it }
            }
        }
    }
}
