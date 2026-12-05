package com.tasp.keyboard.sync

import android.content.Context

/**
 * Multi-Device Group Sync - create device groups for team/family sharing.
 *
 * Instead of pairing 1:1, create groups where clipboard and drafts sync
 * across all members simultaneously. Perfect for families, teams, households.
 */
data class DeviceGroup(
    val id: String,
    val name: String,
    val memberDeviceIds: List<String>,
    val createdAt: Long,
    val ownerDeviceId: String
)

class MultiDeviceGroupManager(private val context: Context) {

    private val groups = mutableListOf<DeviceGroup>()

    /**
     * Create a new device group.
     */
    fun createGroup(name: String, ownerDeviceId: String, memberIds: List<String>): DeviceGroup {
        val group = DeviceGroup(
            id = java.util.UUID.randomUUID().toString(),
            name = name,
            memberDeviceIds = memberIds + ownerDeviceId,
            createdAt = System.currentTimeMillis(),
            ownerDeviceId = ownerDeviceId
        )
        groups.add(group)
        return group
    }

    /**
     * Get all groups.
     */
    fun getGroups(): List<DeviceGroup> = groups.toList()

    /**
     * Get groups a device belongs to.
     */
    fun getGroupsForDevice(deviceId: String): List<DeviceGroup> =
        groups.filter { it.memberDeviceIds.contains(deviceId) }

    /**
     * Add a device to a group.
     */
    fun addDeviceToGroup(groupId: String, deviceId: String) {
        val index = groups.indexOfFirst { it.id == groupId }
        if (index >= 0) {
            val group = groups[index]
            if (!group.memberDeviceIds.contains(deviceId)) {
                groups[index] = group.copy(memberDeviceIds = group.memberDeviceIds + deviceId)
            }
        }
    }

    /**
     * Remove a device from a group.
     */
    fun removeDeviceFromGroup(groupId: String, deviceId: String) {
        val index = groups.indexOfFirst { it.id == groupId }
        if (index >= 0) {
            val group = groups[index]
            groups[index] = group.copy(memberDeviceIds = group.memberDeviceIds.filter { it != deviceId })
        }
    }

    /**
     * Delete a group.
     */
    fun deleteGroup(groupId: String) {
        groups.removeAll { it.id == groupId }
    }

    companion object {
        @Volatile
        private var instance: MultiDeviceGroupManager? = null

        fun getInstance(context: Context): MultiDeviceGroupManager {
            return instance ?: synchronized(this) {
                instance ?: MultiDeviceGroupManager(context).also { instance = it }
            }
        }
    }
}
