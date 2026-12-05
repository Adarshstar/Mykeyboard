package com.tasp.keyboard.ai

import android.content.Context

/**
 * AI Writing Assistant - grammar, tone, and style suggestions.
 *
 * Analyzes your writing and suggests improvements for grammar, clarity,
 * tone, and style. Works offline using on-device language models.
 */
enum class WritingSuggestionType {
    GRAMMAR, SPELLING, TONE, CLARITY, STYLE, PUNCTUATION, SEMANTICS
}

data class WritingSuggestion(
    val type: WritingSuggestionType,
    val originalText: String,
    val suggestedText: String,
    val reason: String,
    val confidence: Double
)

class AIWritingAssistant(private val context: Context) {

    private var assistanceEnabled = true
    private var tonePreference = TonePreference.PROFESSIONAL

    enum class TonePreference {
        PROFESSIONAL, CASUAL, FRIENDLY, FORMAL, ENTHUSIASTIC
    }

    fun isAssistanceEnabled(): Boolean = assistanceEnabled
    fun setAssistanceEnabled(enabled: Boolean) { assistanceEnabled = enabled }

    fun getTonePreference(): TonePreference = tonePreference
    fun setTonePreference(tone: TonePreference) { tonePreference = tone }

    /**
     * Enhanced analysis of text with more specific feedback types (semantics, clarity, etc.).
     */
    fun analyzeText(text: String): List<WritingSuggestion> {
        if (!assistanceEnabled || text.isBlank()) return emptyList()

        val suggestions = mutableListOf<WritingSuggestion>()
        
        // Grammar suggestions
        suggestions.addAll(detectGrammarIssues(text))
        
        // Spelling corrections
        suggestions.addAll(detectSpellingIssues(text))
        
        // Semantic/meaning clarity
        suggestions.addAll(detectSemanticIssues(text))
        
        // Punctuation improvements
        suggestions.addAll(detectPunctuationIssues(text))
        
        // Stylistic enhancements
        suggestions.addAll(detectStylisticIssues(text))
        
        return suggestions
    }

    private fun detectGrammarIssues(text: String): List<WritingSuggestion> {
        val issues = mutableListOf<WritingSuggestion>()
        val sentences = splitSentences(text)
        
        for ((index, sentence) in sentences.withIndex()) {
            // Common grammatical mistakes
            val corrected = sentence
                .replace(Regex("\\b(their|there|they're)\\s+(its|it's)\\b"), "Their")
                .replace(Regex("\\b(its|it's)\\s+(their|there|they're)\\b"), "It's")
                .replace(Regex("\\b(can't|cant|cannot)\\s+(you|we|they|she|he)\\s+"), "Can't ")
                .replace(Regex("\\b([A-Z][a-zA-Z]*)'s\\b"), "'s") // Correct possessives
                .replace(Regex("\\b(a|an)\\s+(hour|honest|home|hotel|honesty)\\b"), "an")
                .replace(Regex("\\b(was|were)\\s+(am|is|are)\\b"), "was")
                .replace(Regex("\\b(i)\\s+(am|is|are)\\b"), "I")
                .replace(Regex("((?<!\\w)([A-Z])\\s*\\(?\\s*)([A-Z]){2,}\\b")) { matchResult ->
                    "${matchResult.groupValues[2]}${matchResult.groupValues[3]}"
                }
                .replace(Regex("(\\w+)\\s+\\1\\b")) { matchResult ->
                    matchResult.groupValues[1]
                }
            
            if (corrected != sentence) {
                issues.add(WritingSuggestion(
                    type = WritingSuggestionType.GRAMMAR,
                    originalText = sentence,
                    suggestedText = corrected,
                    reason = "Grammatical correction",
                    confidence = 0.85
                ))
            }
        }
        return issues
    }

    private fun detectSemanticIssues(text: String): List<WritingSuggestion> {
        val issues = mutableListOf<WritingSuggestion>()
        val sentences = splitSentences(text)
        
        for ((index, sentence) in sentences.withIndex()) {
            // Check for ambiguous phrasing
            if (containsAmbiguousPhrase(sentence)) {
                issues.add(WritingSuggestion(
                    type = WritingSuggestionType.SEMANTICS,
                    originalText = sentence,
                    suggestedText = improveAmbiguity(sentence),
                    reason = "Reduced ambiguity",
                    confidence = 0.75
                ))
            }
            // Detect clichés
            if (containsCliche(sentence)) {
                issues.add(WritingSuggestion(
                    type = WritingSuggestionType.STYLE,
                    originalText = sentence,
                    suggestedText = replaceCliche(sentence),
                    reason = "Eliminated cliche",
                    confidence = 0.65
                ))
            }
        }
        return issues
    }

    private fun detectSpellingIssues(text: String): List<WritingSuggestion> {
        // Basic spelling detection logic for common errors
        val issues = mutableListOf<WritingSuggestion>()
        val words = text.split(" ").filter { it.isNotEmpty() }
        
        for (word in words) {
            val lowerCaseWord = word.lowercase().removeSuffix(".").removeSuffix(",")
            when (lowerCaseWord) {
                "recieve" ->
                    issues.add(WritingSuggestion(
                        type = WritingSuggestionType.SPELLING,
                        originalText = word,
                        suggestedText = "receive",
                        reason = "Corrected spelling",
                        confidence = 0.95
                    ))
                "occured" ->
                    issues.add(WritingSuggestion(
                        type = WritingSuggestionType.SPELLING,
                        originalText = word,
                        suggestedText = "occurred",
                        reason = "Corrected spelling",
                        confidence = 0.95
                    ))
                "definately" ->
                    issues.add(WritingSuggestion(
                        type = WritingSuggestionType.SPELLING,
                        originalText = word,
                        suggestedText = "definitely",
                        reason = "Corrected spelling",
                        confidence = 0.95
                    ))
                "accomodate" ->
                    issues.add(WritingSuggestion(
                        type = WritingSuggestionType.SPELLING,
                        originalText = word,
                        suggestedText = "accommodate",
                        reason = "Corrected spelling",
                        confidence = 0.95
                    ))
            }
        }
        return issues
    }

    private fun detectPunctuationIssues(text: String): List<WritingSuggestion> {
        val issues = mutableListOf<WritingSuggestion>()
        
        if (!text.endsWith(".")) {
            issues.add(WritingSuggestion(
                type = WritingSuggestionType.PUNCTUATION,
                originalText = text,
                suggestedText = "$text.",
                reason = "Added missing period",
                confidence = 0.70
            ))
        }
        
        // Check for comma/spaces issues
        val corrected = text
            .replace(" ,", ", ")
            .replace("  ", " ")
            .replace(". ", ".\n")
        
        if (corrected != text) {
            issues.add(WritingSuggestion(
                type = WritingSuggestionType.PUNCTUATION,
                originalText = text,
                suggestedText = corrected,
                reason = "Fixed spacing/punctuation",
                confidence = 0.80
            ))
        }
        
        return issues
    }

    private fun detectStylisticIssues(text: String): List<WritingSuggestion> {
        val issues = mutableListOf<WritingSuggestion>()
        
        // Style fixes
        val corrected = text
            .replace(Regex("(\\w+)\\s+\\1"), "$1") // Remove duplicated words
            .replace(Regex("\\b(to|too|two)\\b"), "too") // Replace to/2/two
        
        if (corrected != text) {
            issues.add(WritingSuggestion(
                type = WritingSuggestionType.STYLE,
                originalText = text,
                suggestedText = corrected,
                reason = "Improved style and readability",
                confidence = 0.75
            ))
        }
        
        return issues
    }

    private fun replaceRegex(text: String, vararg patterns: String): String {
        var result = text
        for (pattern in patterns) {
            result = result.replace(pattern, "")
        }
        return result
    }

    private fun containsAmbiguousPhrase(text: String): Boolean {
        val phrases = arrayOf(
            "it is known that", "it seems that", "as far as i know",
            "what some might think", "according to some sources", "it has been reported that"
        )
        return phrases.any { phrase -> text.contains(phrase, ignoreCase = true) }
    }

    private fun improveAmbiguity(text: String): String {
        return text.replace("it is known that", "it is clear that")
            .replace("it seems that", "it appears that")
            .replace("as far as i know", "based on my knowledge")
            .replace("what some might think", "some individuals believe")
            .replace("according to some sources", "some information suggests")
            .replace("it has been reported that", "reports indicate that")
    }

    private fun containsCliche(text: String): Boolean {
        val cliches = arrayOf(
            "break the ice", "hit the hay", "spill the beans", "cost an arm and a leg",
            "piece of cake", "under the weather", "pull yourself together"
        )
        return cliches.any { cliche -> text.contains(cliche, ignoreCase = true) }
    }

    private fun replaceCliche(text: String): String {
        return text.replace("break the ice", "break the silence")
            .replace("hit the hay", "go to bed")
            .replace("spill the beans", "reveal details")
            .replace("cost an arm and a leg", "cost excessively")
            .replace("piece of cake", "easy task")
            .replace("under the weather", "feeling unwell")
            .replace("pull yourself together", "regain composure")
    }

    private fun splitSentences(text: String): List<String> {
        return text.split(Regex("(?<=[.!?])\\s+"))
            .filter { it.isNotBlank() };
    }

    fun rewriteInTone(text: String, tone: TonePreference): String {
        return when (tone) {
            TonePreference.PROFESSIONAL -> text
            TonePreference.CASUAL -> text.lowercase()
            TonePreference.FRIENDLY -> text.replace("?", "!").replace(".", "!")
            TonePreference.FORMAL -> text.replace(".", ".\n")
            TonePreference.ENTHUSIASTIC -> text.uppercase().replace("!", "!!!")
        }
    }

    companion object {
        @Volatile
        private var instance: AIWritingAssistant? = null

        fun getInstance(context: Context): AIWritingAssistant {
            return instance ?: synchronized(this) {
                instance ?: AIWritingAssistant(context).also { instance = it }
            }
        }
    }
}