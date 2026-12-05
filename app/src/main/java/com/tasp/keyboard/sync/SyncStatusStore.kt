package com.tasp.keyboard.sync

import android.content.Context

/** Lightweight last-sync timestamps for Home + reliability UX. */
object SyncStatusStore {
    private const val PREFS = "tasp_sync_status"
    private const val KEY_LAST_IN = "last_inbound_ms"
    private const val KEY_LAST_OUT = "last_outbound_ms"
    private const val KEY_LAST_PEER = "last_peer_label"

    fun markInbound(context: Context, peerLabel: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putLong(KEY_LAST_IN, System.currentTimeMillis())
            .putString(KEY_LAST_PEER, peerLabel)
            .apply()
    }

    fun markOutbound(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putLong(KEY_LAST_OUT, System.currentTimeMillis())
            .apply()
    }

    fun lastInboundMs(context: Context): Long =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(KEY_LAST_IN, 0L)

    fun lastOutboundMs(context: Context): Long =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(KEY_LAST_OUT, 0L)

    fun lastPeerLabel(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_LAST_PEER, "") ?: ""

    fun relativeLabel(context: Context): String {
        val last = maxOf(lastInboundMs(context), lastOutboundMs(context))
        if (last <= 0L) return "No sync yet"
        val sec = (System.currentTimeMillis() - last) / 1000L
        return when {
            sec < 15 -> "Just now"
            sec < 60 -> "${sec}s ago"
            sec < 3600 -> "${sec / 60}m ago"
            sec < 86400 -> "${sec / 3600}h ago"
            else -> "${sec / 86400}d ago"
        }
    }
}
