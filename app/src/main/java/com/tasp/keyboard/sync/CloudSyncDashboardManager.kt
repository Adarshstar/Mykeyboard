package com.tasp.keyboard.sync

import android.content.Context

/**
 * Cloud Sync Dashboard UI - manage cloud relay connections and sync status.
 *
 * Provides a UI dashboard for monitoring cross-device sync status,
 * managing relay servers, and viewing sync history.
 */
data class SyncStatus(
    val deviceId: String,
    val deviceName: String,
    val lastSynced: Long?,
    val status: String, // ONLINE, OFFLINE, SYNCING, ERROR
    val itemsSynced: Int
)

class CloudSyncDashboardManager(private val context: Context) {

    private val syncedDevices = mutableListOf<SyncStatus>()

    /**
     * Add or update a synced device status.
     */
    fun updateDeviceStatus(status: SyncStatus) {
        syncedDevices.removeAll { it.deviceId == status.deviceId }
        syncedDevices.add(status)
    }

    /**
     * Get all synced devices.
     */
    fun getSyncedDevices(): List<SyncStatus> = syncedDevices.toList()

    /**
     * Get online devices only.
     */
    fun getOnlineDevices(): List<SyncStatus> = syncedDevices.filter { it.status == "ONLINE" }

    /**
     * Remove a device from sync.
     */
    fun removeDevice(deviceId: String) {
        syncedDevices.removeAll { it.deviceId == deviceId }
    }

    /**
     * Get total items synced across all devices.
     */
    fun totalItemsSynced(): Int = syncedDevices.sumOf { it.itemsSynced }

    companion object {
        @Volatile
        private var instance: CloudSyncDashboardManager? = null

        fun getInstance(context: Context): CloudSyncDashboardManager {
            return instance ?: synchronized(this) {
                instance ?: CloudSyncDashboardManager(context).also { instance = it }
            }
        }
    }
}
