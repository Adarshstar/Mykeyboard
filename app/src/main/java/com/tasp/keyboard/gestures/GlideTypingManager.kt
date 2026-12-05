package com.tasp.keyboard.gestures

import android.content.Context
import com.tasp.keyboard.suggest.PredictionService
import com.tasp.keyboard.theme.TaspPreferences

/**
 * Glide / swipe typing — path of keys → ranked word candidates.
 * Uses PredictionService.decodeGlide (language-aware trie + shape/path score).
 */
class GlideTypingManager(private val context: Context) {

    @Volatile private var glideEnabled = TaspPreferences.isGlideTypingEnabled(context)

    fun isGlideEnabled(): Boolean = glideEnabled

    fun setGlideEnabled(enabled: Boolean) {
        glideEnabled = enabled
        TaspPreferences.setGlideTypingEnabled(context, enabled)
    }

    fun reloadPreference() {
        glideEnabled = TaspPreferences.isGlideTypingEnabled(context)
    }

    /**
     * Decode a swipe path into candidate words (best first).
     * Requires at least 2 distinct letters after collapse.
     */
    fun decode(
        path: List<Char>,
        points: List<Pair<Float, Float>> = emptyList(),
        keyCenters: Map<Char, Pair<Float, Float>> = emptyMap()
    ): List<String> {
        if (!glideEnabled || path.size < 2) return emptyList()
        val centers = keyCenters.ifEmpty {
            path.mapIndexed { i, c -> c.lowercaseChar() to (i * 48f to 0f) }.toMap()
        }
        val pts = if (points.size >= 2) points else path.mapIndexed { i, _ -> i * 48f to 0f }
        val ranked = PredictionService.decodeGlide(path, pts, centers, limit = 3)
        if (ranked.isNotEmpty()) return ranked
        val collapsed = buildString {
            var prev: Char? = null
            for (c in path) {
                val lc = c.lowercaseChar()
                if (lc.isLetter() && lc != prev) {
                    append(lc)
                    prev = lc
                }
            }
        }
        return if (collapsed.length >= 2) listOf(collapsed) else emptyList()
    }

    companion object {
        @Volatile private var instance: GlideTypingManager? = null
        fun getInstance(context: Context): GlideTypingManager =
            instance ?: synchronized(this) {
                instance ?: GlideTypingManager(context.applicationContext).also { instance = it }
            }
    }
}
