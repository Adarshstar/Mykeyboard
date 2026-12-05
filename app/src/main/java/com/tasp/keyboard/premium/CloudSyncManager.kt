package com.tasp.keyboard.premium

import android.content.Context

/**
 * Cloud Sync Manager - premium cloud sync across devices.
 *
 * Sync clipboard, drafts, themes, and settings across all paired devices
 * using encrypted cloud storage.
 */
data class SyncItem(
    val id: String,
    val type: SyncType,
    val data: String, // JSON
    val deviceId: String,
    val timestamp: Long,
    val isSynced: Boolean = false
)

enum class SyncType {
    CLIPBOARD, DRAFT, THEME, SETTINGS, DICTIONARY, MACRO, TEMPLATE
}

class CloudSyncManager(private val context: Context) {

    private var syncEnabled = false
    private var autoSync = true
    private var syncIntervalMinutes = 15
    private var pendingSync = mutableListOf<SyncItem>()
    private var lastSyncTime: Long = 0

    fun isSyncEnabled(): Boolean = syncEnabled
    fun setSyncEnabled(enabled: Boolean) { syncEnabled = enabled }

    fun isAutoSync(): Boolean = autoSync
    fun setAutoSync(enabled: Boolean) { autoSync = enabled }

    fun getSyncIntervalMinutes(): Int = syncIntervalMinutes
    fun setSyncIntervalMinutes(minutes: Int) { syncIntervalMinutes = minutes }

    fun getLastSyncTime(): Long = lastSyncTime

    /**
     * Add an item to sync queue.
     */
    fun addToSyncQueue(item: SyncItem) {
        pendingSync.add(item)
    }

    /**
     * Get all pending sync items.
     */
    fun getPendingSyncItems(): List<SyncItem> = pendingSync.toList()

    /**
     * Mark items as synced.
     */
    fun markAsSynced(ids: List<String>) {
        pendingSync.removeAll { ids.contains(it.id) }
        lastSyncTime = System.currentTimeMillis()
    }

    /**
     * Get sync status summary.
     */
    fun getSyncStatus(): SyncStatus {
        return SyncStatus(
            isEnabled = syncEnabled,
            isAutoSync = autoSync,
            pendingCount = pendingSync.size,
            lastSyncTime = lastSyncTime
        )
    }

    data class SyncStatus(
        val isEnabled: Boolean,
        val isAutoSync: Boolean,
        val pendingCount: Int,
        val lastSyncTime: Long
    )

    companion object {
        @Volatile
        private var instance: CloudSyncManager? = null

        fun getInstance(context: Context): CloudSyncManager {
            return instance ?: synchronized(this) {
                instance ?: CloudSyncManager(context).also { instance = it }
            }
        }
    }
}
