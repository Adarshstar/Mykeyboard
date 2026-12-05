package com.tasp.keyboard.textops

import android.content.Context
import kotlin.math.ceil

/**
 * Text Operations Manager - advanced text manipulation operations.
 *
 * Change case, format text, word/character count, reading time,
 * text statistics, and quick text transformations.
 */
data class TextStats(
    val characterCount: Int,
    val wordCount: Int,
    val sentenceCount: Int,
    val paragraphCount: Int,
    val readingTimeMinutes: Int,
    val averageWordLength: Double,
    val readingLevel: String
)

class TextOperationsManager(private val context: Context) {

    private var textOpsEnabled = true

    fun isTextOpsEnabled(): Boolean = textOpsEnabled
    fun setTextOpsEnabled(enabled: Boolean) { textOpsEnabled = enabled }

    /**
     * Convert text to uppercase.
     */
    fun toUpperCase(text: String): String = text.uppercase()

    /**
     * Convert text to lowercase.
     */
    fun toLowerCase(text: String): String = text.lowercase()

    /**
     * Convert text to title case.
     */
    fun toTitleCase(text: String): String {
        return text.split(" ").joinToString(" ") { word ->
            if (word.isEmpty()) word else word[0].uppercase() + word.substring(1)
        }
    }

    /**
     * Convert text to sentence case.
     */
    fun toSentenceCase(text: String): String {
        if (text.isEmpty()) return text
        return text[0].uppercase() + text.substring(1).lowercase()
    }

    /**
     * Convert text to camelCase.
     */
    fun toCamelCase(text: String): String {
        val words = text.split(Regex("[\\s_\\-]+"))
        return words.joinToString("") { word ->
            if (word.isEmpty()) "" else word[0].uppercase() + word.substring(1).lowercase()
        }
    }

    /**
     * Convert text to snake_case.
     */
    fun toSnakeCase(text: String): String {
        return text.lowercase().replace(Regex("\\s+"), "_")
    }

    /**
     * Convert text to kebab-case.
     */
    fun toKebabCase(text: String): String {
        return text.lowercase().replace(Regex("\\s+"), "-")
    }

    /**
     * Get text statistics.
     */
    fun getTextStats(text: String): TextStats {
        val charCount = text.length
        val words = text.split(Regex("\\s+")).filter { it.isNotEmpty() }
        val wordCount = words.size
        val sentenceCount = text.split(Regex("[.!?]+")).filter { it.isNotEmpty() }.size
        val paragraphCount = text.split(Regex("\\n\\n+")).filter { it.isNotEmpty() }.size
        val avgWordLength = if (wordCount > 0) words.sumOf { it.length.toDouble() } / wordCount else 0.0
        val readingTime = if (wordCount > 0) ceil(wordCount / 200.0).toInt() else 0 // 200 WPM
        val readingLevel = when {
            avgWordLength < 4.0 -> "Easy"
            avgWordLength < 6.0 -> "Intermediate"
            else -> "Advanced"
        }

        return TextStats(
            characterCount = charCount,
            wordCount = wordCount,
            sentenceCount = sentenceCount,
            paragraphCount = paragraphCount,
            readingTimeMinutes = readingTime,
            averageWordLength = avgWordLength,
            readingLevel = readingLevel
        )
    }

    /**
     * Remove extra whitespace.
     */
    fun cleanWhitespace(text: String): String {
        return text.trim().replace(Regex("\\s+"), " ")
    }

    /**
     * Remove all punctuation.
     */
    fun removePunctuation(text: String): String {
        return text.replace(Regex("[\\p{Punct}]"), "")
    }

    /**
     * Extract all email addresses from text.
     */
    fun extractEmails(text: String): List<String> {
        val emailRegex = Regex("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}")
        return emailRegex.findAll(text).map { it.value }.toList()
    }

    /**
     * Extract all URLs from text.
     */
    fun extractUrls(text: String): List<String> {
        val urlRegex = Regex("https?://[^\\s]+")
        return urlRegex.findAll(text).map { it.value }.toList()
    }

    /**
     * Extract all phone numbers from text.
     */
    fun extractPhoneNumbers(text: String): List<String> {
        val phoneRegex = Regex("\\b\\d{10}\\b")
        return phoneRegex.findAll(text).map { it.value }.toList()
    }

    companion object {
        @Volatile
        private var instance: TextOperationsManager? = null

        fun getInstance(context: Context): TextOperationsManager {
            return instance ?: synchronized(this) {
                instance ?: TextOperationsManager(context).also { instance = it }
            }
        }
    }
}
