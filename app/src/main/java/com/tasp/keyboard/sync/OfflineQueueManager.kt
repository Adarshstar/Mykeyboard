package com.tasp.keyboard.sync

import android.content.Context

/**
 * Offline Message Queue - queue clipboard/draft items when devices are offline.
 *
 * When paired devices are out of range, items are queued locally and
 * automatically synced when devices reconnect. Supports priority ordering
 * and TTL expiration.
 */
data class QueuedItem(
    val id: String,
    val content: String,
    val contentType: String, // "text" or "draft"
    val targetDeviceId: String?,
    val queuedAt: Long,
    val ttlMillis: Long = 7 * 24 * 60 * 60 * 1000, // 7 days
    val priority: Int = 0 // higher = synced first
)

class OfflineQueueManager(private val context: Context) {

    private val queue = mutableListOf<QueuedItem>()

    /**
     * Add an item to the offline queue.
     */
    fun enqueue(item: QueuedItem) {
        queue.add(item)
        // Sort by priority (highest first), then by time
        queue.sortByDescending { it.priority }
        queue.sortByDescending { it.queuedAt }
        expireOldItems()
    }

    /**
     * Get all pending items, optionally filtered by target device.
     */
    fun getPending(targetDeviceId: String? = null): List<QueuedItem> {
        expireOldItems()
        return if (targetDeviceId != null) {
            queue.filter { it.targetDeviceId == targetDeviceId }
        } else {
            queue.toList()
        }
    }

    /**
     * Mark items as synced and remove them.
     */
    fun markSynced(itemIds: List<String>) {
        queue.removeAll { itemIds.contains(it.id) }
    }

    /**
     * Remove a specific item from the queue.
     */
    fun removeItem(itemId: String) {
        queue.removeAll { it.id == itemId }
    }

    /**
     * Clear the entire queue.
     */
    fun clearQueue() {
        queue.clear()
    }

    /**
     * Get queue size.
     */
    fun queueSize(): Int = queue.size

    private fun expireOldItems() {
        val now = System.currentTimeMillis()
        queue.removeAll { now - it.queuedAt > it.ttlMillis }
    }

    companion object {
        @Volatile
        private var instance: OfflineQueueManager? = null

        fun getInstance(context: Context): OfflineQueueManager {
            return instance ?: synchronized(this) {
                instance ?: OfflineQueueManager(context).also { instance = it }
            }
        }
    }
}
