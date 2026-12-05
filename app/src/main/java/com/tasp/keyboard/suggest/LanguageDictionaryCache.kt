package com.tasp.keyboard.suggest

import android.content.Context
import java.util.LinkedHashMap
import java.util.concurrent.Executors
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

/**
 * LRU cache of language Tries so switching languages is fast without
 * holding every dictionary in memory at once.
 */
object LanguageDictionaryCache {

    /** Active + English + one recent. */
    private const val MAX_CACHED = 3

    private val lock = ReentrantLock()
    private val cache = object : LinkedHashMap<String, Trie>(MAX_CACHED, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Trie>?): Boolean =
            size > MAX_CACHED
    }
    private val preloadExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "tasp-dict-preload").apply { isDaemon = true; priority = Thread.NORM_PRIORITY - 1 }
    }

    fun peek(languageId: String): Trie? = lock.withLock { cache[languageId] }

    fun put(languageId: String, trie: Trie) = lock.withLock {
        cache[languageId] = trie
    }

    fun getOrLoad(context: Context, languageId: String): Trie {
        lock.withLock {
            cache[languageId]?.let { return it }
        }
        val lang = com.tasp.keyboard.layout.Languages.byId(languageId, context)
        val trie = DictionaryLoader.loadSync(context, lang.dictionaryAsset)
        lock.withLock {
            cache[languageId] = trie
        }
        return trie
    }

    fun preload(context: Context, languageId: String) {
        val app = context.applicationContext
        preloadExecutor.execute {
            runCatching { getOrLoad(app, languageId) }
        }
    }

    /** Warm active language + English in background for instant first keystroke. */
    fun warmPair(context: Context, primaryId: String) {
        val app = context.applicationContext
        preloadExecutor.execute {
            runCatching { getOrLoad(app, primaryId) }
            if (primaryId != "english") {
                runCatching { getOrLoad(app, "english") }
            }
        }
    }

    fun evictAll() = lock.withLock { cache.clear() }

    fun cachedIds(): Set<String> = lock.withLock { cache.keys.toSet() }
}
