package com.tasp.keyboard.ai

import android.content.Context

/**
 * Clipboard Analytics - track clipboard usage patterns.
 *
 * Analyzes what you copy, how often, from which apps, and suggests
 * optimizations. All data stays on-device.
 */
data class ClipboardEvent(
    val timestamp: Long,
    val content: String,
    val contentType: String,
    val sourceApp: String?,
    val charCount: Int
)

class ClipboardAnalyticsManager(private val context: Context) {

    private val events = mutableListOf<ClipboardEvent>()

    /**
     * Record a clipboard copy event.
     */
    fun recordCopy(content: String, contentType: String, sourceApp: String?) {
        events.add(
            ClipboardEvent(
                timestamp = System.currentTimeMillis(),
                content = content,
                contentType = contentType,
                sourceApp = sourceApp,
                charCount = content.length
            )
        )
        // Keep only last 1000 events
        if (events.size > 1000) {
            events.subList(0, events.size - 1000).clear()
        }
    }

    /**
     * Get events for the last N days.
     */
    fun getEventsForDays(days: Int): List<ClipboardEvent> {
        val cutoff = System.currentTimeMillis() - days.toLong() * 24 * 60 * 60 * 1000
        return events.filter { it.timestamp >= cutoff }
    }

    /**
     * Get most copied content (top items).
     */
    fun getTopCopiedItems(limit: Int = 10): List<Pair<String, Int>> {
        val counts = events.groupBy { it.content }
            .mapValues { it.value.size }
        return counts.entries.sortedByDescending { it.value }
            .map { it.key to it.value }
            .take(limit)
    }

    /**
     * Get most active source apps.
     */
    fun getTopSourceApps(limit: Int = 5): List<Pair<String, Int>> {
        val counts = events
            .filter { it.sourceApp != null }
            .groupBy { it.sourceApp!! }
            .mapValues { it.value.size }
        return counts.entries.sortedByDescending { it.value }
            .map { it.key to it.value }
            .take(limit)
    }

    /**
     * Get average content length.
     */
    fun getAverageContentLength(): Double {
        if (events.isEmpty()) return 0.0
        return events.sumOf { it.charCount.toDouble() } / events.size
    }

    /**
     * Get total copy count.
     */
    fun getTotalCopies(): Int = events.size

    companion object {
        @Volatile
        private var instance: ClipboardAnalyticsManager? = null

        fun getInstance(context: Context): ClipboardAnalyticsManager {
            return instance ?: synchronized(this) {
                instance ?: ClipboardAnalyticsManager(context).also { instance = it }
            }
        }
    }
}
