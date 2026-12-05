package com.tasp.keyboard.suggest

import kotlin.math.abs
import kotlin.math.hypot

/**
 * Swipe / glide decoder.
 *
 * Design goals (weak-device friendly):
 * 1. Never scan the full dictionary — only words sharing first (and ideally last) letter.
 * 2. Cap candidates before expensive shape matching.
 * 3. Prefer exact path collapse, then shape+frequency blend.
 */
object GestureDecoder {

    private const val RESAMPLE_COUNT = 28
    private const val MAX_CANDIDATES = 160
    private const val FREQ_BLEND_WEIGHT = 0.08f

    fun decode(
        trie: Trie,
        path: List<Char>,
        points: List<Pair<Float, Float>>,
        keyCenters: Map<Char, Pair<Float, Float>>,
        limit: Int = 3,
        scoreBoost: (String, Int) -> Int = { _, freq -> freq }
    ): List<Suggestion> {
        if (path.size < 2) return emptyList()

        val letters = path.map { it.lowercaseChar() }.filter { it.isLetter() }
        if (letters.size < 2) return emptyList()

        // Collapse consecutive duplicates: q-w-w-e → qwe
        val collapsed = buildString {
            var prev: Char? = null
            for (c in letters) {
                if (c != prev) {
                    append(c)
                    prev = c
                }
            }
        }
        if (collapsed.length < 2) return emptyList()

        val first = collapsed.first()
        val last = collapsed.last()
        val minLen = (collapsed.length - 2).coerceAtLeast(2)
        val maxLen = collapsed.length + 3

        // 1) Exact collapsed string if in dictionary
        val exactHits = mutableListOf<Suggestion>()
        if (trie.contains(collapsed)) {
            exactHits += Suggestion(collapsed, 50_000, exact = true)
        }

        // 2) Candidates: same first letter, length window, optionally same last letter
        val keyed = trie.wordsWithPrefix(first.toString(), limit = MAX_CANDIDATES * 3)
            .map { it.word to it.frequency }
            .filter { (w, _) ->
                w.length in minLen..maxLen &&
                    w.first() == first &&
                    // soft preference: last letter match OR close length
                    (w.last() == last || abs(w.length - collapsed.length) <= 1)
            }
            .sortedByDescending { it.second }
            .take(MAX_CANDIDATES)

        if (keyed.isEmpty() && exactHits.isEmpty()) {
            // Last resort: return collapsed path as a typed word
            return listOf(Suggestion(collapsed, 1, exact = false))
        }

        val useShape = points.size >= 2 && keyCenters.isNotEmpty()
        val resampledActual = if (useShape) resample(points, RESAMPLE_COUNT) else emptyList()
        val keySpacing = if (useShape) typicalKeySpacing(keyCenters) else 1f

        val scored = keyed.mapNotNull { (word, freq) ->
            val shape = if (useShape) {
                shapeScore(word, resampledActual, keyCenters, keySpacing)
            } else {
                // Path-overlap score without coordinates
                pathOverlapScore(collapsed, word)
            }
            if (shape >= Float.MAX_VALUE / 2) return@mapNotNull null
            val boosted = maxOf(1, scoreBoost(word, freq))
            val blended = shape - FREQ_BLEND_WEIGHT * kotlin.math.ln(1f + boosted.toFloat())
            Triple(word, freq, blended)
        }.sortedBy { it.third }

        val out = LinkedHashMap<String, Suggestion>()
        exactHits.forEach { out[it.word] = it }
        for ((word, freq, _) in scored) {
            if (out.size >= limit) break
            out.putIfAbsent(word, Suggestion(word, freq, exact = word == collapsed))
        }
        return out.values.take(limit).toList()
    }

    /** Cheaper than full DTW when no pixel path is available. */
    private fun pathOverlapScore(collapsed: String, word: String): Float {
        var i = 0
        var j = 0
        var matched = 0
        while (i < collapsed.length && j < word.length) {
            if (collapsed[i] == word[j]) {
                matched++
                i++
                j++
            } else if (collapsed.length > word.length) {
                i++
            } else {
                j++
            }
        }
        val coverage = matched.toFloat() / maxOf(collapsed.length, word.length)
        val lenPenalty = abs(collapsed.length - word.length) * 0.15f
        return (1f - coverage) + lenPenalty
    }

    private fun shapeScore(
        word: String,
        resampledActual: List<Pair<Float, Float>>,
        keyCenters: Map<Char, Pair<Float, Float>>,
        keySpacing: Float
    ): Float {
        val idealPoints = ArrayList<Pair<Float, Float>>(word.length)
        for (c in word) {
            val center = keyCenters[c] ?: keyCenters[c.lowercaseChar()] ?: return Float.MAX_VALUE
            idealPoints.add(center)
        }
        if (idealPoints.size < 2) return Float.MAX_VALUE
        val resampledIdeal = resample(idealPoints, RESAMPLE_COUNT)
        var total = 0f
        for (i in 0 until RESAMPLE_COUNT) {
            val a = resampledActual[i]
            val b = resampledIdeal[i]
            total += hypot((a.first - b.first).toDouble(), (a.second - b.second).toDouble()).toFloat()
        }
        return (total / RESAMPLE_COUNT) / keySpacing.coerceAtLeast(1f)
    }

    private fun typicalKeySpacing(keyCenters: Map<Char, Pair<Float, Float>>): Float {
        val centers = keyCenters.values.toList()
        if (centers.size < 2) return 48f
        var sum = 0f
        var n = 0
        for (i in centers.indices) {
            var best = Float.MAX_VALUE
            for (j in centers.indices) {
                if (i == j) continue
                val d = hypot(
                    (centers[i].first - centers[j].first).toDouble(),
                    (centers[i].second - centers[j].second).toDouble()
                ).toFloat()
                if (d < best) best = d
            }
            if (best < Float.MAX_VALUE) {
                sum += best
                n++
            }
        }
        return if (n > 0) sum / n else 48f
    }

    private fun resample(points: List<Pair<Float, Float>>, count: Int): List<Pair<Float, Float>> {
        if (points.isEmpty()) return List(count) { 0f to 0f }
        if (points.size == 1) return List(count) { points[0] }
        val lengths = FloatArray(points.size)
        for (i in 1 until points.size) {
            lengths[i] = lengths[i - 1] + hypot(
                (points[i].first - points[i - 1].first).toDouble(),
                (points[i].second - points[i - 1].second).toDouble()
            ).toFloat()
        }
        val total = lengths.last().coerceAtLeast(0.001f)
        val out = ArrayList<Pair<Float, Float>>(count)
        for (i in 0 until count) {
            val target = total * (i.toFloat() / (count - 1).coerceAtLeast(1))
            var idx = 1
            while (idx < lengths.size && lengths[idx] < target) idx++
            val i1 = (idx - 1).coerceAtLeast(0)
            val i2 = idx.coerceAtMost(points.lastIndex)
            val seg = (lengths[i2] - lengths[i1]).coerceAtLeast(0.001f)
            val t = ((target - lengths[i1]) / seg).coerceIn(0f, 1f)
            val x = points[i1].first + (points[i2].first - points[i1].first) * t
            val y = points[i1].second + (points[i2].second - points[i1].second) * t
            out.add(x to y)
        }
        return out
    }
}
