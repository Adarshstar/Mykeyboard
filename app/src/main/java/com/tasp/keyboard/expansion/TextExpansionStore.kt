package com.tasp.keyboard.expansion

import android.content.Context
import com.tasp.keyboard.util.readTextOrNull
import com.tasp.keyboard.util.writeTextSafely
import org.json.JSONObject
import java.io.File

class TextExpansionStore private constructor(
    private val file: File,
    private val expansions: MutableMap<String, String>
) {

    fun expansionFor(shorthand: String): String? = expansions[shorthand.lowercase()]

    fun all(): Map<String, String> = expansions.toMap()

    fun set(shorthand: String, expansion: String): Boolean {
        val key = shorthand.trim().lowercase()
        val value = expansion.trim()
        if (key.isEmpty() || value.isEmpty()) return false
        if (expansions.size >= MAX_ENTRIES && !expansions.containsKey(key)) return false
        expansions[key] = value
        return true
    }

    fun remove(shorthand: String) {
        expansions.remove(shorthand.trim().lowercase())
    }

    fun persistNow() {
        val root = JSONObject()
        expansions.forEach { (k, v) -> root.put(k, v) }
        writeTextSafely(file, root.toString())
    }

    companion object {
        private const val MAX_ENTRIES = 200
        private const val FILE_NAME = "text_expansions.json"

        fun load(context: Context): TextExpansionStore {
            val file = File(context.filesDir, FILE_NAME)
            val expansions = mutableMapOf<String, String>()
            readTextOrNull(file)?.let { text ->
                runCatching {
                    val json = JSONObject(text)
                    json.keys().forEach { key -> expansions[key] = json.getString(key) }
                }
            }
            return TextExpansionStore(file, expansions)
        }
    }
}
