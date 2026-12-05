package com.tasp.keyboard.premium

import android.content.Context

/**
 * AI Typing Add-on Manager - premium AI typing features.
 *
 * Grammar checking, tone suggestions, AI text completion,
 * smart replies, and auto-correction learning.
 */
data class AIFeature(
    val id: String,
    val name: String,
    val description: String,
    val isEnabled: Boolean = false,
    val dailyLimit: Int = 100,
    val usedToday: Int = 0
)

class AITypingAddonManager(private val context: Context) {

    private var aiTypingEnabled = false
    private var aiFeatures = mutableMapOf<String, AIFeature>()

    init {
        registerDefaultAIFeatures()
    }

    private fun registerDefaultAIFeatures() {
        aiFeatures["grammar_check"] = AIFeature(
            id = "grammar_check",
            name = "Grammar Check",
            description = "Real-time grammar and spelling suggestions",
            dailyLimit = 100
        )
        aiFeatures["tone_suggestions"] = AIFeature(
            id = "tone_suggestions",
            name = "Tone Suggestions",
            description = "Rewrite text in professional, casual, friendly, or formal tone",
            dailyLimit = 50
        )
        aiFeatures["text_completion"] = AIFeature(
            id = "text_completion",
            name = "AI Text Completion",
            description = "Complete phrases and sentences based on context",
            dailyLimit = 200
        )
        aiFeatures["smart_reply"] = AIFeature(
            id = "smart_reply",
            name = "Smart Reply",
            description = "Context-aware reply suggestions for messages",
            dailyLimit = 100
        )
        aiFeatures["auto_correction_learning"] = AIFeature(
            id = "auto_correction_learning",
            name = "Auto-Correction Learning",
            description = "Learns your typing patterns and corrections",
            dailyLimit = -1 // unlimited
        )
    }

    fun isAITypingEnabled(): Boolean = aiTypingEnabled
    fun setAITypingEnabled(enabled: Boolean) { aiTypingEnabled = enabled }

    /**
     * Get all AI features.
     */
    fun getAIFeatures(): List<AIFeature> = aiFeatures.values.toList()

    /**
     * Get AI feature by ID.
     */
    fun getAIFeature(id: String): AIFeature? = aiFeatures[id]

    /**
     * Check if an AI feature is available (enabled and within limits).
     */
    fun isAIFeatureAvailable(featureId: String): Boolean {
        if (!aiTypingEnabled) return false
        val feature = aiFeatures[featureId] ?: return false
        if (!feature.isEnabled) return false
        if (feature.dailyLimit >= 0) {
            return feature.usedToday < feature.dailyLimit
        }
        return true // unlimited
    }

    /**
     * Record usage of an AI feature.
     */
    fun recordAIFeatureUsage(featureId: String) {
        val feature = aiFeatures[featureId] ?: return
        aiFeatures[featureId] = feature.copy(usedToday = feature.usedToday + 1)
    }

    /**
     * Reset daily usage counters (called at midnight).
     */
    fun resetDailyUsage() {
        aiFeatures = aiFeatures.mapValues { it.value.copy(usedToday = 0) }.toMutableMap()
    }

    /**
     * Enable/disable a specific AI feature.
     */
    fun setAIFeatureEnabled(featureId: String, enabled: Boolean) {
        val feature = aiFeatures[featureId] ?: return
        aiFeatures[featureId] = feature.copy(isEnabled = enabled)
    }

    companion object {
        @Volatile
        private var instance: AITypingAddonManager? = null

        fun getInstance(context: Context): AITypingAddonManager {
            return instance ?: synchronized(this) {
                instance ?: AITypingAddonManager(context).also { instance = it }
            }
        }
    }
}
