package com.tasp.keyboard.ai

import android.content.Context

/**
 * Auto-Correction Learning - learns from user's typing patterns and corrections.
 *
 * Tracks which words the user corrects and adapts autocorrect suggestions
 * accordingly. Learns custom vocabulary, slang, and personal writing style.
 */
class AutoCorrectionLearner(private val context: Context) {

    private val learnedWords = mutableMapOf<String, Int>()
    private val correctedWords = mutableMapOf<String, String>() // wrong -> right
    private val wordFrequency = mutableMapOf<String, Int>()

    /**
     * Record that the user typed a word (learning from usage).
     */
    fun recordWord(word: String) {
        val clean = word.lowercase()
        wordFrequency[clean] = (wordFrequency[clean] ?: 0) + 1
        // Promote frequently used words to learned vocabulary
        val freq = wordFrequency[clean] ?: 0
        if (freq >= 5) {
            learnedWords[clean] = freq
        }
    }

    /**
     * Record that the user corrected a word (learning from corrections).
     */
    fun recordCorrection(original: String, corrected: String) {
        correctedWords[original.lowercase()] = corrected.lowercase()
        recordWord(corrected)
    }

    /**
     * Get the corrected version of a word if we've learned it.
     */
    fun getCorrection(word: String): String? {
        return correctedWords[word.lowercase()]
    }

    /**
     * Check if a word is in the learned vocabulary.
     */
    fun isLearnedWord(word: String): Boolean = learnedWords.containsKey(word.lowercase())

    /**
     * Get learned word frequency.
     */
    fun getWordFrequency(word: String): Int = wordFrequency[word.lowercase()] ?: 0

    /**
     * Get all learned words sorted by frequency.
     */
    fun getLearnedWords(): List<String> {
        return learnedWords.entries.sortedByDescending { it.value }.map { it.key }
    }

    /**
     * Clear all learned data.
     */
    fun clear() {
        learnedWords.clear()
        correctedWords.clear()
        wordFrequency.clear()
    }

    companion object {
        @Volatile
        private var instance: AutoCorrectionLearner? = null

        fun getInstance(context: Context): AutoCorrectionLearner {
            return instance ?: synchronized(this) {
                instance ?: AutoCorrectionLearner(context).also { instance = it }
            }
        }
    }
}
