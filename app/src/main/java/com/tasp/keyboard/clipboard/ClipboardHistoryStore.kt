package com.tasp.keyboard.clipboard

import android.content.Context
import com.tasp.keyboard.util.readTextOrNull
import com.tasp.keyboard.util.writeTextSafely
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class ClipEntry(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val pinned: Boolean = false,
    val addedAt: Long = System.currentTimeMillis(),
    val deviceLabel: String = "This device",
    val fromPeer: Boolean = false,
    val kind: ClipKind = ClipKind.TEXT,
    val shareCount: Int = 0
)

/**
 * Local vault for Sync Clipboard — pinned forever, peers labeled, typed, searchable.
 */
class ClipboardHistoryStore private constructor(
    private val file: File,
    private val entries: MutableList<ClipEntry>
) {

    @Synchronized fun all(): List<ClipEntry> = entries.toList()

    fun unpinned(): List<ClipEntry> = entries.filter { !it.pinned }

    fun pinned(): List<ClipEntry> = entries.filter { it.pinned }

    fun fromPeers(): List<ClipEntry> = entries.filter { it.fromPeer }

    fun byKind(kind: ClipKind): List<ClipEntry> = entries.filter { it.kind == kind }

    fun peerCount(): Int = entries.count { it.fromPeer }

    fun pinnedCount(): Int = entries.count { it.pinned }

    @Synchronized fun addFromPeer(text: String, deviceLabel: String) {
        if (text.isBlank()) return
        entries.removeAll { it.text == text }
        entries.add(
            0,
            ClipEntry(
                text = text,
                deviceLabel = deviceLabel.ifBlank { "Paired device" },
                fromPeer = true,
                kind = ClipKind.detect(text)
            )
        )
        expireOldUnpinned()
        trim()
        persistNow()
    }

    @Synchronized fun add(text: String, deviceLabel: String = "This device") {
        if (text.isBlank()) return
        val existingIndex = entries.indexOfFirst { it.text == text }
        if (existingIndex >= 0) {
            val entry = entries.removeAt(existingIndex)
            entries.add(0, entry.copy(addedAt = System.currentTimeMillis(), kind = ClipKind.detect(text)))
        } else {
            entries.add(
                0,
                ClipEntry(
                    text = text,
                    deviceLabel = deviceLabel,
                    fromPeer = false,
                    kind = ClipKind.detect(text)
                )
            )
            expireOldUnpinned()
        }
        trim()
    }

    fun markShared(text: String) {
        val i = entries.indexOfFirst { it.text == text }
        if (i >= 0) entries[i] = entries[i].copy(shareCount = entries[i].shareCount + 1)
    }

    private fun expireOldUnpinned() {
        val cutoff = System.currentTimeMillis() - UNPINNED_EXPIRY_MS
        entries.removeAll { !it.pinned && it.addedAt < cutoff }
    }

    private fun trim() {
        while (entries.size > MAX_ENTRIES) {
            val idx = entries.indexOfLast { !it.pinned }
            if (idx < 0) break
            entries.removeAt(idx)
        }
    }

    @Synchronized fun pin(text: String) {
        val index = entries.indexOfFirst { it.text == text }
        if (index >= 0) entries[index] = entries[index].copy(pinned = true)
    }

    @Synchronized fun unpin(text: String) {
        val index = entries.indexOfFirst { it.text == text }
        if (index >= 0) entries[index] = entries[index].copy(pinned = false)
    }

    @Synchronized fun remove(text: String) {
        entries.removeAll { it.text == text }
    }

    @Synchronized fun clear() {
        entries.removeAll { !it.pinned }
    }

    @Synchronized fun search(query: String): List<ClipEntry> {
        if (query.isBlank()) return entries.toList()
        val q = query.lowercase().trim()
        return entries.filter {
            it.text.lowercase().contains(q) ||
                it.deviceLabel.lowercase().contains(q) ||
                it.kind.label.lowercase().contains(q) ||
                it.kind.name.lowercase().contains(q)
        }
    }

    @Synchronized fun persistNow() {
        val arr = JSONArray()
        entries.forEach { entry ->
            arr.put(
                JSONObject(
                    mapOf(
                        "id" to entry.id,
                        "text" to entry.text,
                        "pinned" to entry.pinned,
                        "addedAt" to entry.addedAt,
                        "deviceLabel" to entry.deviceLabel,
                        "fromPeer" to entry.fromPeer,
                        "kind" to entry.kind.name,
                        "shareCount" to entry.shareCount
                    )
                )
            )
        }
        writeTextSafely(file, arr.toString())
    }

    companion object {
        private const val MAX_ENTRIES = 150
        private const val UNPINNED_EXPIRY_MS = 30L * 24 * 60 * 60 * 1000
        private const val FILE_NAME = "clipboard_history.json"

        @Volatile private var instance: ClipboardHistoryStore? = null

        fun load(context: Context): ClipboardHistoryStore {
            instance?.let { return it }
            synchronized(this) {
                instance?.let { return it }
                val file = File(context.applicationContext.filesDir, FILE_NAME)
                val entries = mutableListOf<ClipEntry>()
                readTextOrNull(file)?.let { text ->
                    runCatching {
                        val arr = JSONArray(text)
                        for (i in 0 until arr.length()) {
                            val obj = arr.getJSONObject(i)
                            val raw = obj.getString("text")
                            val kindName = obj.optString("kind", null)
                            val kind = runCatching { ClipKind.valueOf(kindName) }.getOrElse { ClipKind.detect(raw) }
                            entries.add(
                                ClipEntry(
                                    id = obj.optString("id", UUID.randomUUID().toString()),
                                    text = raw,
                                    pinned = obj.optBoolean("pinned", false),
                                    addedAt = obj.optLong("addedAt", System.currentTimeMillis()),
                                    deviceLabel = obj.optString("deviceLabel", "This device"),
                                    fromPeer = obj.optBoolean("fromPeer", false),
                                    kind = kind,
                                    shareCount = obj.optInt("shareCount", 0)
                                )
                            )
                        }
                    }
                }
                return ClipboardHistoryStore(file, entries).also { instance = it }
            }
        }
    }
}
