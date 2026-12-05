package com.tasp.keyboard.transport

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class DraftMessage(val fromDeviceId: String, val text: String, val timestamp: Long)

object DraftSyncStore {
    private val _incomingDraft = MutableStateFlow<DraftMessage?>(null)
    val incomingDraft: StateFlow<DraftMessage?> = _incomingDraft.asStateFlow()

    private val _outgoingDraftRequests = MutableStateFlow<String?>(null)
    val outgoingDraftRequests: StateFlow<String?> = _outgoingDraftRequests.asStateFlow()

    fun publishIncomingDraft(fromDeviceId: String, text: String) {
        _incomingDraft.value = DraftMessage(fromDeviceId, text, System.currentTimeMillis())
    }

    fun consumeIncomingDraft() {
        _incomingDraft.value = null
    }

    fun requestOutgoingDraft(text: String) {
        _outgoingDraftRequests.value = text
    }
}
