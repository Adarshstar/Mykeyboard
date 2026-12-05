package com.tasp.keyboard.collab

import android.content.Context

/**
 * Real-Time Collaboration - multiple people typing in the same text field simultaneously.
 *
 * Like Google Docs but inside the keyboard. See other collaborators' cursors,
 * their typing in real-time, and merge changes automatically.
 */
data class Collaborator(
    val deviceId: String,
    val name: String,
    val color: Int,
    val cursorPosition: Int = 0,
    val lastSeen: Long = System.currentTimeMillis()
)

data class CollaborativeEdit(
    val deviceId: String,
    val position: Int,
    val oldText: String,
    val newText: String,
    val timestamp: Long
)

class RealTimeCollaborationManager(private val context: Context) {

    private var collaborationEnabled = false
    private var currentSessionId: String? = null
    private val collaborators = mutableMapOf<String, Collaborator>()
    private val pendingEdits = mutableListOf<CollaborativeEdit>()

    fun isCollaborationEnabled(): Boolean = collaborationEnabled
    fun setCollaborationEnabled(enabled: Boolean) { collaborationEnabled = enabled }

    fun getCurrentSessionId(): String? = currentSessionId

    /**
     * Start a collaboration session.
     */
    fun startSession(sessionId: String, localDeviceId: String, localName: String) {
        currentSessionId = sessionId
        collaborators[localDeviceId] = Collaborator(
            deviceId = localDeviceId,
            name = localName,
            color = 0xFF6D5DFC.toInt() // Electric Indigo
        )
    }

    /**
     * End the collaboration session.
     */
    fun endSession() {
        currentSessionId = null
        collaborators.clear()
        pendingEdits.clear()
    }

    /**
     * Add a collaborator to the session.
     */
    fun addCollaborator(collaborator: Collaborator) {
        collaborators[collaborator.deviceId] = collaborator
    }

    /**
     * Remove a collaborator.
     */
    fun removeCollaborator(deviceId: String) {
        collaborators.remove(deviceId)
    }

    /**
     * Get all collaborators except self.
     */
    fun getOtherCollaborators(localDeviceId: String): List<Collaborator> =
        collaborators.values.filter { it.deviceId != localDeviceId }.toList()

    /**
     * Record an edit from a collaborator.
     */
    fun recordEdit(edit: CollaborativeEdit) {
        pendingEdits.add(edit)
        // Update collaborator's cursor position
        val collab = collaborators[edit.deviceId] ?: return
        collaborators[edit.deviceId] = collab.copy(
            cursorPosition = edit.position + edit.newText.length,
            lastSeen = edit.timestamp
        )
    }

    /**
     * Get pending edits to apply.
     */
    fun getPendingEdits(): List<CollaborativeEdit> {
        val edits = pendingEdits.toList()
        pendingEdits.clear()
        return edits
    }

    /**
     * Update local collaborator's cursor position.
     */
    fun updateLocalCursor(deviceId: String, position: Int) {
        val collab = collaborators[deviceId] ?: return
        collaborators[deviceId] = collab.copy(cursorPosition = position)
    }

    companion object {
        @Volatile
        private var instance: RealTimeCollaborationManager? = null

        fun getInstance(context: Context): RealTimeCollaborationManager {
            return instance ?: synchronized(this) {
                instance ?: RealTimeCollaborationManager(context).also { instance = it }
            }
        }
    }
}
