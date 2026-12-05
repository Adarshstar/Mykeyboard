package com.tasp.keyboard.suggest

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.util.zip.GZIPInputStream

object DictionaryLoader {

    private const val DEFAULT_MAX_WORDS = 20_000
    /** First milestone — engine can go ready before full file is read. */
    const val FAST_READY_WORDS = 8_000

    suspend fun load(
        context: Context,
        assetPath: String = "dictionaries/english_words.txt.gz",
        maxWords: Int = DEFAULT_MAX_WORDS
    ): Trie = withContext(Dispatchers.IO) {
        loadSync(context, assetPath, maxWords)
    }

    /**
     * @param onMilestone called once when [FAST_READY_WORDS] reached (same Trie instance keeps filling)
     */
    fun loadSync(
        context: Context,
        assetPath: String = "dictionaries/english_words.txt.gz",
        maxWords: Int = DEFAULT_MAX_WORDS,
        onMilestone: ((Trie) -> Unit)? = null
    ): Trie {
        val trie = Trie()
        var rank = 20_000
        var count = 0
        var milestoneFired = false
        try {
            openAsset(context, assetPath).use { stream ->
                BufferedReader(InputStreamReader(stream), 64 * 1024).use { reader ->
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        val raw = line!!.trim()
                        if (raw.isEmpty() || raw.startsWith("#")) continue
                        val sp = raw.indexOf(' ')
                        val word: String
                        val freq: Int
                        if (sp > 0) {
                            word = raw.substring(0, sp)
                            freq = raw.substring(sp + 1).toIntOrNull() ?: rank
                        } else {
                            word = raw
                            freq = rank
                        }
                        if (word.isEmpty()) continue
                        // Avoid extra lowercase alloc if already lower
                        val key = if (word.any { it.isUpperCase() }) word.lowercase() else word
                        trie.insert(key, freq)
                        rank = (rank - 1).coerceAtLeast(1)
                        count++
                        if (!milestoneFired && count >= FAST_READY_WORDS) {
                            milestoneFired = true
                            onMilestone?.invoke(trie)
                        }
                        if (count >= maxWords) break
                    }
                }
            }
        } catch (_: Exception) {
            // empty / partial trie
        }
        return trie
    }

    private fun openAsset(context: Context, assetPath: String): InputStream {
        val stream = context.assets.open(assetPath)
        return if (assetPath.endsWith(".gz")) GZIPInputStream(stream) else stream
    }
}
