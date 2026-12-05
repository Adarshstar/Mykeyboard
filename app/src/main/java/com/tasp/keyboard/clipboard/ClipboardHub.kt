package com.tasp.keyboard.clipboard

import android.content.Context
import com.tasp.keyboard.pairing.TrustStore
import com.tasp.keyboard.theme.ConnectionStatus
import com.tasp.keyboard.transport.DeviceStatusStore

/** Snapshot for hero Sync Clipboard UI + toolbar. */
data class ClipboardHubSnapshot(
    val pairedDevices: Int,
    val onlineDevices: Int,
    val historyCount: Int,
    val pinnedCount: Int,
    val peerClips: Int,
    val syncRunning: Boolean,
    val deviceNames: List<String>
)

object ClipboardHub {
    fun snapshot(context: Context): ClipboardHubSnapshot {
        val trust = TrustStore(context)
        val devices = trust.listTrustedDevices()
        val states = DeviceStatusStore.states.value
        val online = devices.count { (id, _) ->
            val s = states[id]?.status
            s == ConnectionStatus.CONNECTED || s == ConnectionStatus.NEARBY || s == ConnectionStatus.SYNCING
        }
        val store = ClipboardHistoryStore.load(context)
        return ClipboardHubSnapshot(
            pairedDevices = devices.size,
            onlineDevices = online,
            historyCount = store.all().size,
            pinnedCount = store.pinnedCount(),
            peerClips = store.peerCount(),
            syncRunning = ClipboardSyncService.isRunningHint(),
            deviceNames = devices.map { it.second }.take(6)
        )
    }
}
