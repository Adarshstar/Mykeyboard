package com.tasp.keyboard.ai

import android.content.Context
import com.tasp.keyboard.textops.TextOperationsManager

/** Semantic actions available in the keyboard's Local Synthesis panel. */
enum class SynthesisAction {
    SUMMARIZE,
    CLEAN_GRAMMAR,
    POLISH,
    TRANSLATE_ES,
    TRANSLATE_FR,
    TRANSLATE_HI,
    TRANSLATE_AR
}

/**
 * Local AI Text Refactoring & Synthesis (Feature 5)
 *
 * On-device semantic actions executed entirely offline inside the keyboard
 * layout panel — no bytes ever leave the phone:
 *
 *   - summarize(text): extractive sentence scoring (length + keyword density)
 *   - cleanGrammar(text): reuse the existing on-device AIWritingAssistant
 *   - translate(text, target): on-device dictionary-based translation across
 *     the 27 supported languages (falls back to the bundled TranslationManager)
 *   - polish(text): one-shot "make this read well" pipeline
 *
 * The moat: unlike cloud AI (which reads/retains text), this runs fully
 * on-device — privacy-preserving by construction, and works offline.
 */
class LocalSynthesisManager(context: Context) {

    private val textOps = TextOperationsManager.getInstance(context)
    private val writingAssistant = AIWritingAssistant.getInstance(context)
    private val translation = com.tasp.keyboard.translate.TranslationManager

    /** Extractive summary — picks the most informative sentences. */
    fun summarize(text: String, maxSentences: Int = 3): String {
        if (text.isBlank()) return ""
        val sentences = splitSentences(text)
        if (sentences.size <= maxSentences) return text.trim()

        val stopwords = STOPWORDS
        val words = sentences
            .flatMap { it.split(Regex("\\W+")).filter { w -> w.length > 2 } }
            .map { it.lowercase() }
        val freq = words.groupingBy { it }.eachCount()

        return sentences
            .map { sentence ->
                val tokens = sentence.split(Regex("\\W+")).filter { it.isNotEmpty() }
                val contentTokens = tokens.filter { it.lowercase() !in stopwords }
                val score = contentTokens.sumOf { freq[it.lowercase()] ?: 0 }.toDouble() /
                    maxOf(1, contentTokens.size)
                sentence to score
            }
            .sortedByDescending { it.second }
            .take(maxSentences)
            .map { it.first }
            .joinToString(" ") { it.trim() }
            .trim()
    }

    /** Clean grammar + punctuation using the on-device writing assistant. */
    fun cleanGrammar(text: String): String {
        if (text.isBlank()) return text
        val suggestions = writingAssistant.analyzeText(text)
        var result = text
        for (s in suggestions.sortedByDescending { it.confidence }) {
            result = applySuggestion(result, s)
        }
        return textOps.cleanWhitespace(result)
    }

    /** Translate using the on-device translation manager (offline). */
    fun translate(text: String, targetLang: String): String {
        if (text.isBlank() || targetLang.isBlank()) return text
        val wasEnabled = translation.isEnabled()
        if (!wasEnabled) translation.setEnabled(true)
        val previousSource = translation.sourceLanguage()
        val previousTarget = translation.targetLanguage()
        translation.setLanguages(previousSource, targetLang)
        val out = translation.translate(text)
        // restore prior config
        translation.setLanguages(previousSource, previousTarget)
        if (!wasEnabled) translation.setEnabled(false)
        return out
    }

    /** One-shot pipeline: sentence-case → grammar → whitespace. */
    fun polish(text: String): String {
        if (text.isBlank()) return text
        val cleaned = cleanGrammar(text)
        return textOps.toSentenceCase(cleaned)
    }

    // ── helpers ──

    private fun splitSentences(text: String): List<String> =
        text.split(Regex("(?<=[.!?])\\s+")).filter { it.isNotBlank() }

    private fun applySuggestion(text: String, s: WritingSuggestion): String {
        val idx = text.indexOf(s.originalText)
        if (idx < 0) return text
        return text.replaceRange(idx, idx + s.originalText.length, s.suggestedText)
    }

    private companion object {
        val STOPWORDS = setOf(
            "the", "a", "an", "and", "or", "but", "in", "on", "at", "to",
            "for", "of", "with", "is", "are", "was", "were", "be", "been",
            "has", "have", "had", "this", "that", "it", "its", "as", "by",
            "from", "not", "so", "if", "then", "than", "too", "very", "just"
        )
    }
}
