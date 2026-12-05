package com.tasp.keyboard.language

import android.content.Context

/**
 * Multi-Language Auto-Detection & Layout Switching.
 *
 * Detects the language being typed in real-time and automatically switches
 * the keyboard layout, dictionary, and autocorrect to match.
 */
class LanguageDetector(private val context: Context) {

    private var currentLanguage = "en"
    private var autoSwitchEnabled = true

    private val languageSamples = mapOf(
        "en" to listOf("the", "and", "you", "that", "was", "for", "are", "with", "his", "they"),
        "es" to listOf("el", "la", "de", "que", "y", "a", "en", "un", "ser", "estar"),
        "fr" to listOf("le", "la", "et", "que", "un", "une", "dans", "pour", "sur", "avec"),
        "de" to listOf("der", "die", "und", "die", "in", "zu", "den", "von", "ist", "sie"),
        "hi" to listOf("है", "हैं", "का", "की", "में", "को", "से", "पर", "यह", "यहां"),
        "zh" to listOf("的", "了", "在", "是", "我", "有", "和", "不", "人", "们"),
        "ja" to listOf("の", "に", "は", "を", "た", "い", "で", "と", "が", "です"),
        "ru" to listOf("и", "в", "во", "не", "что", "он", "на", "я", "с", "как")
    )

    fun isAutoSwitchEnabled(): Boolean = autoSwitchEnabled

    fun setAutoSwitchEnabled(enabled: Boolean) {
        autoSwitchEnabled = enabled
    }

    fun currentLanguage(): String = currentLanguage

    /**
     * Detect language from text sample.
     */
    fun detectLanguage(text: String): String {
        if (!autoSwitchEnabled || text.isBlank()) return currentLanguage

        val words = text.split(Regex("\\s+|[.,!?;:]"))
            .map { it.lowercase().trim() }
            .filter { it.isNotEmpty() }

        if (words.isEmpty()) return currentLanguage

        var bestLanguage = currentLanguage
        var bestScore = 0

        languageSamples.forEach { (lang, samples) ->
            var score = 0
            samples.forEach { sample ->
                if (words.any { it == sample }) score++
            }
            if (score > bestScore) {
                bestScore = score
                bestLanguage = lang
            }
        }

        // Only switch if we have decent confidence
        if (bestScore >= 3 && bestLanguage != currentLanguage) {
            currentLanguage = bestLanguage
        }

        return currentLanguage
    }

    /**
     * Force set language (manual override).
     */
    fun setLanguage(language: String) {
        currentLanguage = language
        autoSwitchEnabled = false
    }

    /**
     * Re-enable auto-detection.
     */
    fun enableAutoSwitch() {
        autoSwitchEnabled = true
    }

    val supportedLanguages: Map<String, String> = mapOf(
        "en" to "English",
        "es" to "Español",
        "fr" to "Français",
        "de" to "Deutsch",
        "hi" to "हिन्दी",
        "zh" to "中文",
        "ja" to "日本語",
        "ru" to "Русский",
        "pt" to "Português",
        "it" to "Italiano",
        "ar" to "العربية",
        "ko" to "한국어"
    )

    companion object {
        @Volatile
        private var instance: LanguageDetector? = null

        fun getInstance(context: Context): LanguageDetector {
            return instance ?: synchronized(this) {
                instance ?: LanguageDetector(context).also { instance = it }
            }
        }
    }
}
