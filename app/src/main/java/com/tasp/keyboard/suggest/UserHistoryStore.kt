package com.tasp.keyboard.suggest

import android.content.Context
import com.tasp.keyboard.util.readTextOrNull
import com.tasp.keyboard.util.writeTextSafely
import org.json.JSONObject
import java.io.File

class UserHistoryStore private constructor(
    private val file: File,
    private val unigrams: MutableMap<String, Int>,
    private val bigrams: MutableMap<String, MutableMap<String, Int>>,
    private val pendingWords: MutableMap<String, Int>,
    private val learnedWords: MutableSet<String>
) {

    fun record(previousWord: String?, word: String) {
        val w = word.lowercase()
        if (w.isEmpty()) return

        unigrams[w] = (unigrams[w] ?: 0) + 1
        if (unigrams.size > MAX_UNIGRAMS) {
            unigrams.entries.minByOrNull { it.value }?.key?.let { unigrams.remove(it) }
        }

        val p = previousWord?.lowercase()
        if (!p.isNullOrEmpty()) {
            val next = bigrams.getOrPut(p) { mutableMapOf() }
            next[w] = (next[w] ?: 0) + 1
            if (next.size > MAX_NEXT_PER_KEY) {
                next.entries.minByOrNull { it.value }?.key?.let { next.remove(it) }
            }
            if (bigrams.size > MAX_BIGRAM_KEYS) {
                bigrams.entries.minByOrNull { entry -> entry.value.values.sum() }?.key?.let { bigrams.remove(it) }
            }
        }
    }

    fun recordOutOfVocabulary(word: String): Boolean {
        val w = word.lowercase()
        if (w.length < MIN_LEARN_LENGTH || learnedWords.contains(w)) return false

        val count = (pendingWords[w] ?: 0) + 1
        pendingWords[w] = count
        if (pendingWords.size > MAX_PENDING) {
            pendingWords.entries.minByOrNull { it.value }?.key?.let { pendingWords.remove(it) }
        }

        if (count >= PROMOTE_THRESHOLD && learnedWords.size < MAX_LEARNED) {
            learnedWords.add(w)
            pendingWords.remove(w)
            return true
        }
        return false
    }

    fun learnedWordsSnapshot(): Set<String> = learnedWords.toSet()

    fun unigramCount(word: String): Int = unigrams[word.lowercase()] ?: 0

    /** Count of (previousWord -> word) transitions seen, for context-boosting a specific candidate. */
    fun bigramCount(previousWord: String, word: String): Int =
        bigrams[previousWord.lowercase()]?.get(word.lowercase()) ?: 0

    fun predictNext(previousWord: String, limit: Int = 3): List<Suggestion> {
        val next = bigrams[previousWord.lowercase()] ?: return emptyList()
        return next.entries
            .sortedByDescending { it.value }
            .take(limit)
            .map { (word, count) -> Suggestion(word, count, exact = false) }
    }

    fun snapshotJson(): String {
        val root = JSONObject()
        val u = JSONObject()
        unigrams.forEach { (word, count) -> u.put(word, count) }
        root.put("unigrams", u)
        val b = JSONObject()
        bigrams.forEach { (prev, next) ->
            val inner = JSONObject()
            next.forEach { (word, count) -> inner.put(word, count) }
            b.put(prev, inner)
        }
        root.put("bigrams", b)
        val p = JSONObject()
        pendingWords.forEach { (word, count) -> p.put(word, count) }
        root.put("pendingWords", p)
        root.put("learnedWords", org.json.JSONArray(learnedWords.toList()))
        return root.toString()
    }

    fun persistNow() {
        writeTextSafely(file, snapshotJson())
    }

    /** Clears all learned words (and the user's typing history for this language). */
    fun clear() {
        unigrams.clear()
        bigrams.clear()
        pendingWords.clear()
        learnedWords.clear()
        persistNow()
    }

    companion object {
        private const val MAX_UNIGRAMS = 5000
        private const val MAX_BIGRAM_KEYS = 2000
        private const val MAX_NEXT_PER_KEY = 20
        private const val MAX_PENDING = 500
        private const val MAX_LEARNED = 500
        private const val MIN_LEARN_LENGTH = 2
        private const val PROMOTE_THRESHOLD = 2

        fun load(context: Context, languageId: String): UserHistoryStore {
            val file = File(context.filesDir, "user_history_$languageId.json")
            val unigrams = mutableMapOf<String, Int>()
            val bigrams = mutableMapOf<String, MutableMap<String, Int>>()
            val pendingWords = mutableMapOf<String, Int>()
            val learnedWords = mutableSetOf<String>()

            readTextOrNull(file)?.let { text ->
                runCatching {
                    val json = JSONObject(text)
                    json.optJSONObject("unigrams")?.let { obj ->
                        obj.keys().forEach { key -> unigrams[key] = obj.getInt(key) }
                    }
                    json.optJSONObject("bigrams")?.let { obj ->
                        obj.keys().forEach { prev ->
                            val inner = obj.getJSONObject(prev)
                            val map = mutableMapOf<String, Int>()
                            inner.keys().forEach { next -> map[next] = inner.getInt(next) }
                            bigrams[prev] = map
                        }
                    }

                    json.optJSONObject("pendingWords")?.let { obj ->
                        obj.keys().forEach { key -> pendingWords[key] = obj.getInt(key) }
                    }
                    json.optJSONArray("learnedWords")?.let { arr ->
                        for (i in 0 until arr.length()) learnedWords.add(arr.getString(i))
                    }
                }
            }
            return UserHistoryStore(file, unigrams, bigrams, pendingWords, learnedWords)
        }
    }
}
