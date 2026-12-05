package com.tasp.keyboard.clipboard

import android.content.Context
import android.net.Uri

/**
 * Rich Clipboard - support for images, files, and rich text in clipboard history.
 *
 * Beyond plain text, store images, files, links, and formatted content.
 * Each item has a type and metadata for smart filtering.
 */
data class RichClipItem(
    val id: String,
    val type: ClipType, // TEXT, IMAGE, FILE, LINK, FORMATTED_TEXT
    val content: String, // text content or file path
    val thumbnailUri: String?, // for images/files
    val sizeBytes: Long,
    val addedAt: Long,
    val pinned: Boolean = false,
    val tags: List<String> = emptyList()
)

enum class ClipType {
    TEXT, IMAGE, FILE, LINK, FORMATTED_TEXT
}

class RichClipboardManager(private val context: Context) {

    private val items = mutableListOf<RichClipItem>()

    /**
     * Add a rich clipboard item.
     */
    fun addItem(item: RichClipItem) {
        items.removeAll { it.id == item.id }
        items.add(0, item)
        // Auto-expire unpinned items older than 7 days
        expireOldItems()
    }

    private fun expireOldItems() {
        val cutoff = System.currentTimeMillis() - 7L * 24 * 60 * 60 * 1000
        items.removeAll { !it.pinned && it.addedAt < cutoff }
    }

    /**
     * Get all items, optionally filtered by type.
     */
    fun getItems(type: ClipType? = null): List<RichClipItem> {
        return if (type != null) items.filter { it.type == type } else items
    }

    /**
     * Get pinned items only.
     */
    fun getPinnedItems(): List<RichClipItem> = items.filter { it.pinned }

    /**
     * Search items by content or tags.
     */
    fun searchItems(query: String): List<RichClipItem> {
        if (query.isBlank()) return items
        val q = query.lowercase()
        return items.filter {
            it.content.lowercase().contains(q) || it.tags.any { it.lowercase().contains(q) }
        }
    }

    /**
     * Pin/unpin an item.
     */
    fun togglePin(itemId: String) {
        val index = items.indexOfFirst { it.id == itemId }
        if (index >= 0) {
            val item = items[index]
            items[index] = item.copy(pinned = !item.pinned)
        }
    }

    /**
     * Add tags to an item.
     */
    fun tagItem(itemId: String, tags: List<String>) {
        val index = items.indexOfFirst { it.id == itemId }
        if (index >= 0) {
            val item = items[index]
            items[index] = item.copy(tags = (item.tags + tags).distinct())
        }
    }

    /**
     * Remove an item.
     */
    fun removeItem(itemId: String) {
        items.removeAll { it.id == itemId }
    }

    /**
     * Clear all unpinned items.
     */
    fun clearUnpinned() {
        items.removeAll { !it.pinned }
    }

    fun itemCount(): Int = items.size

    companion object {
        @Volatile
        private var instance: RichClipboardManager? = null

        fun getInstance(context: Context): RichClipboardManager {
            return instance ?: synchronized(this) {
                instance ?: RichClipboardManager(context).also { instance = it }
            }
        }
    }
}
