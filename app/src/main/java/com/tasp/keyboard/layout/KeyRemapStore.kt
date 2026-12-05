package com.tasp.keyboard.layout

import android.content.Context
import com.tasp.keyboard.util.readTextOrNull
import com.tasp.keyboard.util.writeTextSafely
import org.json.JSONObject
import java.io.File

/**
 * KeyRemapStore — user-editable per-key remapping.
 *
 * Keys are identified by (mode, originalChar) — e.g. "LETTERS:e" — since the
 * keyboard geometry exposes each key's original character, not a row/col pair.
 * Persisted as JSON in `filesDir/key_remap.json`. Empty map when the file is
 * missing or corrupt (never crash).
 */
class KeyRemapStore private constructor(
    private val file: File,
    private val remaps: MutableMap<String, String>
) {

    /** Resolve the effective char for a physical key; returns the original char when unremapped. */
    fun resolve(mode: KeyboardMode, originalChar: Char): Char {
        return remaps[key(mode, originalChar)]?.firstOrNull() ?: originalChar
    }

    /** Set a remap; empty char clears it. Persists immediately. */
    fun set(mode: KeyboardMode, originalChar: Char, char: Char) {
        val k = key(mode, originalChar)
        if (char == '\u0000' || char == originalChar) remaps.remove(k) else remaps[k] = char.toString()
        persist()
    }

    fun clear(mode: KeyboardMode, originalChar: Char) {
        remaps.remove(key(mode, originalChar))
        persist()
    }

    fun resetAll() {
        remaps.clear()
        persist()
    }

    fun count(): Int = remaps.size

    fun allRemaps(): Map<String, String> = remaps.toMap()

    private fun key(mode: KeyboardMode, originalChar: Char): String = "$mode:$originalChar"

    private fun persist() {
        writeTextSafely(file, JSONObject(remaps).toString())
    }

    companion object {
        @Volatile
        private var instance: KeyRemapStore? = null

        fun load(context: Context): KeyRemapStore {
            instance?.let { return it }
            synchronized(this) {
                instance?.let { return it }
                val file = File(context.filesDir, "key_remap.json")
                val map = mutableMapOf<String, String>()
                readTextOrNull(file)?.let { text ->
                    runCatching {
                        val json = JSONObject(text)
                        json.keys().forEach { k ->
                            val v = json.optString(k)
                            if (v.isNotBlank()) map[k] = v
                        }
                    }
                }
                val store = KeyRemapStore(file, map)
                instance = store
                return store
            }
        }

        /** Reset the cached instance (used by tests). */
        fun resetForTests() {
            instance = null
        }

        /** Build an in-memory store for tests (no file I/O). */
        fun createEmpty(): KeyRemapStore {
            return KeyRemapStore(File("/dev/null"), mutableMapOf())
        }
    }
}
