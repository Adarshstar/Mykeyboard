package com.tasp.keyboard.ai

import android.app.ActivityManager
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.ln

/**
 * Micro-LM for weak hardware.
 *
 * - Sub-ms path always (bigrams + char 3-grams + FastLocalAi)
 * - Learns from typing and **persists** to app files (survives restart)
 * - Optional pack slot on STRONG devices only (`files/ml/optional_pack.json`)
 * - Never loads multi-hundred-MB transformers by default
 */
object MicroLm {

    enum class Tier { WEAK, MID, STRONG }

    private val bigrams = HashMap<String, HashMap<String, Int>>(256)
    private val unigrams = HashMap<String, Int>(512)
    private val charTri = HashMap<String, Int>(1024)
    private val tierRef = AtomicReference<Tier?>(null)
    @Volatile private var warmed = false
    @Volatile private var dirty = false
    @Volatile private var optionalPackLoaded = false
    private var appContext: Context? = null

    fun tier(context: Context): Tier {
        tierRef.get()?.let { return it }
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mem = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        val totalMb = mem.totalMem / (1024 * 1024)
        val t = when {
            totalMb < 3072 -> Tier.WEAK
            totalMb < 6144 -> Tier.MID
            else -> Tier.STRONG
        }
        tierRef.set(t)
        return t
    }

    fun warmUp(context: Context) {
        if (warmed) return
        synchronized(this) {
            if (warmed) return
            appContext = context.applicationContext
            tier(context)
            val prior = listOf(
                "the", "and", "you", "for", "that", "with", "this", "have", "from",
                "your", "what", "when", "will", "would", "could", "should", "about",
                "thanks", "please", "hello", "today", "tomorrow", "meeting", "message"
            )
            prior.forEach { absorbWord(it) }
            loadFromDisk(context)
            // Optional pack: STRONG only, never blocks
            if (tier(context) == Tier.STRONG) {
                loadOptionalPack(context)
            }
            warmed = true
        }
    }

    fun learn(prev: String?, word: String) {
        val w = normalize(word) ?: return
        unigrams[w] = (unigrams[w] ?: 0) + 1
        absorbWord(w)
        val p = normalize(prev)
        if (p != null) {
            val row = bigrams.getOrPut(p) { HashMap(8) }
            row[w] = (row[w] ?: 0) + 1
        }
        dirty = true
        // Debounced persist
        appContext?.let { ctx ->
            if (unigrams.size % 8 == 0) persistAsync(ctx)
        }
    }

    fun complete(
        context: Context,
        languageId: String,
        prefix: String,
        prevWord: String?,
        beforeCursor: String,
        limit: Int = 3
    ): List<String> {
        // Never block the IME thread on disk warm-up
        if (!warmed) {
            appContext = context.applicationContext
            // Kick background warm once
            Thread({ warmUp(context.applicationContext) }, "microlm-warm").apply {
                isDaemon = true; priority = Thread.NORM_PRIORITY - 1; start()
            }
            return FastLocalAi.suggest(languageId, prefix, beforeCursor, limit)
        }
        val out = LinkedHashSet<String>()
        val prev = normalize(prevWord)

        if (prefix.isBlank() && prev != null) {
            bigrams[prev]
                ?.entries
                ?.sortedByDescending { it.value }
                ?.take(limit)
                ?.forEach { out.add(it.key) }
        }

        if (prefix.isNotBlank()) {
            val pl = prefix.lowercase()
            unigrams.entries
                .asSequence()
                .filter { it.key.startsWith(pl) && it.key != pl }
                .sortedByDescending { it.value }
                .take(limit)
                .forEach { out.add(matchCase(prefix, it.key)) }
        }

        FastLocalAi.suggest(languageId, prefix, beforeCursor, limit).forEach { out.add(it) }

        val ranked = out
            .map { it to score(it) }
            .sortedByDescending { it.second }
            .map { it.first }
            .take(limit)

        if (tier(context) == Tier.STRONG && prefix.isBlank() && ranked.size < limit) {
            trySystemGenAi(beforeCursor)?.let { nano ->
                if (nano.isNotBlank()) return (listOf(nano) + ranked).distinct().take(limit)
            }
        }

        return ranked.ifEmpty {
            FastLocalAi.suggest(languageId, prefix, beforeCursor, limit)
        }
    }

    fun describeTier(context: Context): String {
        val base = when (tier(context)) {
            Tier.WEAK -> "Micro-LM · efficient (low RAM)"
            Tier.MID -> "Micro-LM · balanced"
            Tier.STRONG -> "Micro-LM · full local"
        }
        return if (optionalPackLoaded) "$base · optional pack on" else base
    }

    fun isOptionalPackLoaded(): Boolean = optionalPackLoaded

    fun isWarmed(): Boolean = warmed

    /** Next-word candidates from learned bigrams (neural-lite path). */
    fun predictNextWords(prevWord: String?, limit: Int = 3): List<String> {
        val p = normalize(prevWord) ?: return emptyList()
        return bigrams[p]
            ?.entries
            ?.sortedByDescending { it.value }
            ?.take(limit)
            ?.map { it.key }
            .orEmpty()
    }

    /** Soft rescore candidates by unigram + bigram affinity to prev. */
    fun rescoreCandidates(prevWord: String?, candidates: List<String>): List<String> {
        if (candidates.isEmpty()) return candidates
        val p = normalize(prevWord)
        return candidates
            .map { c ->
                val w = normalize(c) ?: c.lowercase()
                val u = unigrams[w] ?: 0
                val b = if (p != null) bigrams[p]?.get(w) ?: 0 else 0
                c to (u + b * 3)
            }
            .sortedByDescending { it.second }
            .map { it.first }
    }

    /** Force flush learned tables (e.g. onStop). */
    fun persistNow(context: Context) {
        if (!dirty) return
        synchronized(this) {
            runCatching {
                val file = storeFile(context)
                file.parentFile?.mkdirs()
                val root = JSONObject()
                val uni = JSONObject()
                unigrams.entries.take(800).forEach { (k, v) -> uni.put(k, v) }
                root.put("unigrams", uni)
                val bi = JSONObject()
                bigrams.entries.take(400).forEach { (prev, row) ->
                    val o = JSONObject()
                    row.entries.sortedByDescending { it.value }.take(12).forEach { (w, c) ->
                        o.put(w, c)
                    }
                    bi.put(prev, o)
                }
                root.put("bigrams", bi)
                file.writeText(root.toString())
                dirty = false
            }
        }
    }

    // —— disk ——

    private fun storeFile(context: Context) = File(context.filesDir, "microlm/user_lm.json")

    private fun loadFromDisk(context: Context) {
        runCatching {
            val file = storeFile(context)
            if (!file.isFile) return
            val root = JSONObject(file.readText())
            root.optJSONObject("unigrams")?.let { uni ->
                uni.keys().forEach { k ->
                    unigrams[k] = uni.optInt(k, 0)
                    absorbWord(k)
                }
            }
            root.optJSONObject("bigrams")?.let { bi ->
                bi.keys().forEach { prev ->
                    val row = HashMap<String, Int>(8)
                    bi.getJSONObject(prev).let { o ->
                        o.keys().forEach { w -> row[w] = o.optInt(w, 0) }
                    }
                    bigrams[prev] = row
                }
            }
        }
    }

    private fun persistAsync(context: Context) {
        Thread {
            persistNow(context)
        }.apply { isDaemon = true; name = "microlm-persist" }.start()
    }

    /**
     * Optional pack for STRONG devices only.
     * Place a small JSON at files/ml/optional_pack.json:
     * { "phrases": ["…"], "bigrams": { "hello": { "there": 3 } } }
     * Never auto-downloaded; user/OEM can drop the file later.
     */
    private fun loadOptionalPack(context: Context) {
        runCatching {
            val file = File(context.filesDir, "ml/optional_pack.json")
            val assetFallback = runCatching {
                context.assets.open("ml/optional_pack.json").bufferedReader().readText()
            }.getOrNull()
            val text = when {
                file.isFile -> file.readText()
                assetFallback != null -> assetFallback
                else -> return
            }
            val root = JSONObject(text)
            root.optJSONArray("phrases")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val p = arr.optString(i)
                    if (p.isNotBlank()) {
                        unigrams[p.lowercase()] = (unigrams[p.lowercase()] ?: 0) + 5
                        absorbWord(p.lowercase())
                    }
                }
            }
            root.optJSONObject("bigrams")?.let { bi ->
                bi.keys().forEach { prev ->
                    val row = bigrams.getOrPut(prev) { HashMap(8) }
                    bi.getJSONObject(prev).keys().forEach { w ->
                        row[w] = (row[w] ?: 0) + bi.getJSONObject(prev).optInt(w, 1)
                    }
                }
            }
            optionalPackLoaded = true
        }
    }

    private fun absorbWord(w: String) {
        val padded = "  $w "
        for (i in 0..padded.length - 3) {
            val tri = padded.substring(i, i + 3)
            charTri[tri] = (charTri[tri] ?: 0) + 1
        }
    }

    private fun score(text: String): Double {
        if (text.isEmpty()) return 0.0
        if (text.length <= 2) return 2.0
        var s = 0.0
        val padded = "  ${text.lowercase()} "
        var n = 0
        for (i in 0..padded.length - 3) {
            val c = charTri[padded.substring(i, i + 3)] ?: 0
            s += ln((c + 1).toDouble())
            n++
        }
        normalize(text)?.let { u -> s += ln(((unigrams[u] ?: 0) + 1).toDouble()) }
        return if (n == 0) s else s / n
    }

    private fun normalize(s: String?): String? {
        if (s.isNullOrBlank()) return null
        val t = s.trim().lowercase().trim { !it.isLetter() && it != '\'' }
        return t.takeIf { it.length in 1..32 }
    }

    private fun matchCase(prefix: String, word: String): String {
        if (prefix.isEmpty()) return word
        if (prefix.all { it.isUpperCase() }) return word.uppercase()
        if (prefix.first().isUpperCase()) return word.replaceFirstChar { it.uppercaseChar() }
        return word
    }

    private fun trySystemGenAi(prompt: String): String? {
        if (prompt.length < 8) return null
        return try {
            Class.forName("com.google.mlkit.genai.prompt.Generation")
            null
        } catch (_: Throwable) {
            null
        }
    }
}
