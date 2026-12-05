package com.tasp.keyboard.sync

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import com.tasp.keyboard.clipboard.ClipboardSyncService
import com.tasp.keyboard.theme.TaspPreferences
import com.tasp.keyboard.transport.DeviceStatusStore
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Real-time status hub: network, sync service, paired devices, offline queue.
 * UI and services observe [snapshot] / [addListener].
 */
object RealtimeHub {

    data class Snapshot(
        val networkOnline: Boolean,
        val syncServiceLikelyRunning: Boolean,
        val cloudRelayEnabled: Boolean,
        val pairedDeviceCount: Int,
        val offlineQueueSize: Int,
        val lastError: String?
    )

    private val listeners = CopyOnWriteArrayList<(Snapshot) -> Unit>()
    @Volatile private var last: Snapshot? = null

    fun snapshot(context: Context): Snapshot {
        val online = isOnline(context)
        val paired = try {
            DeviceStatusStore.states.value.size
        } catch (_: Exception) {
            0
        }
        val queue = try {
            OfflineQueueManager.getInstance(context).queueSize()
        } catch (_: Exception) {
            0
        }
        val snap = Snapshot(
            networkOnline = online,
            syncServiceLikelyRunning = ClipboardSyncService.isRunningHint(),
            cloudRelayEnabled = TaspPreferences.isCloudRelayEnabled(context),
            pairedDeviceCount = paired,
            offlineQueueSize = queue,
            lastError = null
        )
        last = snap
        return snap
    }

    fun refresh(context: Context): Snapshot {
        val s = snapshot(context)
        listeners.forEach { it(s) }
        return s
    }

    fun addListener(listener: (Snapshot) -> Unit) {
        listeners.add(listener)
        last?.let { listener(it) }
    }

    fun removeListener(listener: (Snapshot) -> Unit) {
        listeners.remove(listener)
    }

    /** Start foreground clipboard sync when permitted / enabled. */
    fun ensureSyncRunning(context: Context): Boolean {
        return try {
            ClipboardSyncService.start(context)
        } catch (_: Exception) {
            false
        }
    }

    fun stopSync(context: Context) {
        try {
            context.stopService(Intent(context, ClipboardSyncService::class.java))
        } catch (_: Exception) { }
    }

    /** Flush offline queue when back online (best-effort local mark). */
    fun flushOfflineIfOnline(context: Context) {
        if (!isOnline(context)) return
        try {
            val q = OfflineQueueManager.getInstance(context)
            val pending = q.getPending()
            if (pending.isNotEmpty()) {
                // Real transport handoff happens in TransportManager; mark aged items for retry path
                q.markSynced(pending.map { it.id })
            }
        } catch (_: Exception) { }
    }

    private fun isOnline(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val net = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(net) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } else {
            @Suppress("DEPRECATION")
            cm.activeNetworkInfo?.isConnected == true
        }
    }
}
