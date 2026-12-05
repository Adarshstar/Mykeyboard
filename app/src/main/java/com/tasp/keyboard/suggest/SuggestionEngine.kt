package com.tasp.keyboard.suggest

/**
 * Multi-signal ranking (Gboard-style blend):
 * - Base dictionary frequency
 * - Personal unigram (heavy)
 * - Bigram after previous word (heavier)
 * - Exact-prefix length fitness (prefer not-too-long completions early)
 * - Recency bump from user history when available
 */
class SuggestionEngine(
    private val trie: Trie,
    letterRows: List<String>,
    private val history: UserHistoryStore?
) {
    private val proximity = KeyboardProximity(letterRows)
    private val symSpellIndex = SymSpellIndex.build(trie)

    private val boostedFreq: (String, Int) -> Int = { word, dictFreq ->
        dictFreq + (history?.unigramCount(word) ?: 0) * HISTORY_UNIGRAM_WEIGHT
    }

    private fun contextualFreq(word: String, dictFreq: Int, previousWord: String?): Int {
        val base = boostedFreq(word, dictFreq)
        if (previousWord.isNullOrBlank()) return base
        val bigramHits = history?.bigramCount(previousWord, word) ?: 0
        return base + bigramHits * HISTORY_BIGRAM_WEIGHT
    }

    /**
     * Composite score for ranking. Higher is better.
     * Length fitness: for short prefixes, prefer shorter completions (feels snappier).
     */
    private fun rankScore(
        word: String,
        dictFreq: Int,
        prefixLen: Int,
        previousWord: String?
    ): Long {
        var score = contextualFreq(word, dictFreq, previousWord).toLong()
        val wlen = word.length
        // Prefer exact-ish length when prefix is short (1–2 chars)
        if (prefixLen in 1..2) {
            val ideal = prefixLen + 2
            val delta = kotlin.math.abs(wlen - ideal)
            score += (4 - delta.coerceAtMost(4)) * LENGTH_FIT_WEIGHT
        } else if (prefixLen >= 3) {
            // Longer prefixes: prefer completions that aren't absurdly longer
            val extra = (wlen - prefixLen).coerceAtLeast(0)
            score += (6 - extra.coerceAtMost(6)) * LENGTH_FIT_WEIGHT / 2
        }
        // Exact word match (user finished typing a known word) — surface space/next
        if (wlen == prefixLen) {
            score += EXACT_MATCH_BOOST
        }
        // Mild recency: last-typed unigrams already in history weight; extra if count >= 3
        val u = history?.unigramCount(word) ?: 0
        if (u >= 3) score += RECENCY_STREAK_BOOST
        return score
    }

    fun isKnownWord(word: String): Boolean = trie.contains(word.lowercase())

    fun learnWord(word: String, seedFrequency: Int = LEARNED_WORD_SEED_FREQ) {
        trie.insert(word.lowercase(), seedFrequency)
    }

    fun suggestionsForPrefix(prefix: String, limit: Int = 3, previousWord: String? = null): List<Suggestion> {
        if (prefix.isEmpty()) return emptyList()
        val lowerPrefix = prefix.lowercase()
        val pool = trie.wordsWithPrefix(lowerPrefix, limit * CANDIDATE_POOL_MULTIPLIER)
        return pool
            .map {
                val s = rankScore(it.word, it.frequency, lowerPrefix.length, previousWord)
                it.copy(frequency = s.coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
            }
            .sortedByDescending { it.frequency }
            .take(limit)
            .map { it.copy(word = matchCase(prefix, it.word)) }
    }

    fun autocorrectCandidate(typedWord: String): Suggestion? {
        val lower = typedWord.lowercase()
        if (lower.length < MIN_AUTOCORRECT_LENGTH) return null
        if (typedWord.isNotEmpty() && typedWord == typedWord.uppercase() && typedWord.any { it.isLetter() }) return null
        if (trie.contains(lower)) return null

        val candidates = symSpellIndex.candidatesFor(lower)
        if (candidates.isEmpty()) return null

        val scored = candidates
            .map { (word, freq) -> Triple(word, freq, EditDistance.distance(lower, word, proximity)) }
            .filter { (word, _, dist) -> dist.toFloat() / maxOf(lower.length, word.length) <= MAX_NORMALIZED_DISTANCE }
            .map { (word, freq, dist) -> Triple(word, contextualFreq(word, freq, null), dist) }
            .sortedWith(compareBy<Triple<String, Int, Int>> { it.third }.thenByDescending { it.second })

        val best = scored.firstOrNull() ?: return null
        val runnerUp = scored.getOrNull(1)
        if (runnerUp != null && runnerUp.third == best.third) {
            val ratio = if (runnerUp.second == 0) Float.MAX_VALUE else best.second.toFloat() / runnerUp.second
            if (ratio < MIN_CONFIDENCE_MARGIN) return null
        }

        return Suggestion(word = matchCase(typedWord, best.first), frequency = best.second, exact = false)
    }

    fun decodeGesture(
        path: List<Char>,
        points: List<Pair<Float, Float>>,
        keyCenters: Map<Char, Pair<Float, Float>>,
        limit: Int = 3
    ): List<Suggestion> =
        GestureDecoder.decode(trie, path, points, keyCenters, limit, scoreBoost = boostedFreq)

    /** Next-word predictions from bigrams + high-frequency dictionary starters. */
    fun predictNextWord(previousWord: String?, limit: Int = 3): List<Suggestion> {
        if (previousWord.isNullOrBlank()) {
            return DEFAULT_STARTERS.take(limit).mapIndexed { i, w ->
                Suggestion(word = w, frequency = 1000 - i, exact = false)
            }
        }
        val prev = previousWord.lowercase().trim()
        val fromHistory = history?.predictNext(prev, limit * 3).orEmpty()
        val scored = fromHistory.map { s ->
            Suggestion(
                word = s.word,
                frequency = s.frequency * HISTORY_BIGRAM_WEIGHT + (trie.frequencyOf(s.word) ?: 0),
                exact = false
            )
        }.sortedByDescending { it.frequency }

        if (scored.size >= limit) return scored.take(limit)

        // Backfill with common function words that often follow anything
        val filler = listOf("the", "a", "to", "of", "and", "in", "is", "for")
            .filter { f -> scored.none { it.word.equals(f, true) } }
            .mapIndexed { i, w -> Suggestion(w, 500 - i, false) }

        return (scored + filler).take(limit)
    }

    private fun matchCase(prefix: String, word: String): String {
        if (prefix.isEmpty()) return word
        val allUpper = prefix.all { !it.isLetter() || it.isUpperCase() } && prefix.any { it.isLetter() }
        if (allUpper && prefix.length > 1) return word.uppercase()
        if (prefix[0].isUpperCase()) {
            return word.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        }
        return word
    }

    companion object {
        private const val LEARNED_WORD_SEED_FREQ = 8000
        private const val CANDIDATE_POOL_MULTIPLIER = 10
        private const val HISTORY_UNIGRAM_WEIGHT = 12000
        private const val HISTORY_BIGRAM_WEIGHT = 18000
        private const val LENGTH_FIT_WEIGHT = 400
        private const val EXACT_MATCH_BOOST = 2500
        private const val RECENCY_STREAK_BOOST = 1500
        private const val MIN_AUTOCORRECT_LENGTH = 2
        private const val MAX_NORMALIZED_DISTANCE = 0.45f
        private const val MIN_CONFIDENCE_MARGIN = 1.35f
        private val DEFAULT_STARTERS = listOf("I", "The", "to", "a", "you")
    }
}
