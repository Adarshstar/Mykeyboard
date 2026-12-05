package com.tasp.keyboard.security

import android.content.Context
import kotlin.math.pow
import kotlin.math.sqrt

/** A single keystroke timing sample. */
data class KeystrokePattern(
    val key: Char,
    val dwellTime: Long, // ms the key was held
    val flightTime: Long, // ms since previous key release (0 for first)
    val timestamp: Long
)

/**
 * Typing Biometrics — continuous authentication from keystroke dynamics.
 *
 * Builds a behavioral profile from two timing features for every key:
 *  - dwell time: how long a key is held down (press → release)
 *  - flight time: interval from releasing one key to pressing the next
 *
 * The profile stores a rolling mean and standard deviation per key. A
 * confidence score is computed as the probability that the current typing
 * window was produced by the profiled user (z-score → normal CDF).
 *
 * If confidence drops below a threshold, the manager flips to a "locked"
 * state. The IME then silently locks [BiometricClipboardVault] and the
 * password manager — protecting data while the phone is still unlocked
 * (the exact scenario where a thief who already knows the PIN would
 * otherwise walk away with your vault).
 *
 * This complements (does not replace) one-time biometric unlock.
 */
class TypingBiometricsManager(private val context: Context) {

    // Per-key timing profile: key -> (mean, variance, count)
    private val profile = mutableMapOf<String, ProfileStats>()
    private val recent = ArrayDeque<KeystrokePattern>()

    private var learning = true // first N strokes train the profile
    private var locked = false
    private var lockedAtMs = 0L

    var onLocked: (() -> Unit)? = null
    var onUnlocked: (() -> Unit)? = null

    private data class ProfileStats(
        var meanDwell: Double = 0.0,
        var m2Dwell: Double = 0.0,
        var nDwell: Int = 0,
        var meanFlight: Double = 0.0,
        var m2Flight: Double = 0.0,
        var nFlight: Int = 0
    )

    fun isLocked(): Boolean = locked

    fun setLearning(enabled: Boolean) { learning = enabled }

    fun isLearning(): Boolean = learning

    /**
     * Record a keystroke. [dwellTime] = key hold ms; [flightTime] = ms since
     * the previous key was released (0 for the first key in a burst).
     */
    fun recordKeystroke(key: Char, dwellTime: Long, flightTime: Long) {
        if (learning || profile.isEmpty()) {
            updateProfile(key, dwellTime, flightTime)
        }
        recent.addLast(KeystrokePattern(key, dwellTime, flightTime, System.currentTimeMillis()))
        if (recent.size > WINDOW_STROKES) recent.removeFirst()

        if (!learning) {
            evaluateWindow()
        }
    }

    private fun updateProfile(key: Char, dwellTime: Long, flightTime: Long) {
        val s = profile.getOrPut(key.toString()) { ProfileStats() }
        // Welford's online algorithm for mean + variance.
        s.nDwell++
        val d1 = dwellTime.toDouble() - s.meanDwell
        s.meanDwell += d1 / s.nDwell
        s.m2Dwell += d1 * (dwellTime.toDouble() - s.meanDwell)

        if (flightTime > 0) {
            s.nFlight++
            val f1 = flightTime.toDouble() - s.meanFlight
            s.meanFlight += f1 / s.nFlight
            s.m2Flight += f1 * (flightTime.toDouble() - s.meanFlight)
        }
    }

    private fun evaluateWindow() {
        if (recent.size < MIN_SCORE_STROKES) return
        var logProb = 0.0
        var scored = 0

        for (i in 1 until recent.size) {
            val p = recent[i - 1]
            val c = recent[i]
            val s = profile[p.key.toString()] ?: continue
            // flight time of this stroke = gap between prev release and this press
            val flight = p.flightTime.coerceAtLeast(0).toDouble()
            val zFlight = zScore(flight, s.meanFlight, varianceOf(s.nFlight, s.m2Flight))
            logProb += normalLogLikelihood(zFlight)
            scored++

            val zDwell = zScore(c.dwellTime.toDouble(), s.meanDwell, varianceOf(s.nDwell, s.m2Dwell))
            logProb += normalLogLikelihood(zDwell)
            scored++
        }

        if (scored == 0) return

        // Average per-stroke log-likelihood -> transform to a 0..1 confidence.
        val avgLogProb = logProb / scored
        val confidence = confidenceFromAvgLogProb(avgLogProb)

        if (confidence < LOCK_THRESHOLD) {
            if (!locked) {
                locked = true
                lockedAtMs = System.currentTimeMillis()
                onLocked?.invoke()
            }
        } else {
            if (locked) {
                locked = false
                onUnlocked?.invoke()
            }
        }
    }

    /** Confidence score (0..1) across the current window. */
    fun getConfidenceScore(): Double {
        if (recent.size < MIN_SCORE_STROKES) return 0.5
        if (profile.isEmpty()) return 0.5
        var logProb = 0.0
        var scored = 0
        for (i in 1 until recent.size) {
            val p = recent[i - 1]
            val s = profile[p.key.toString()] ?: continue
            logProb += normalLogLikelihood(zScore(p.flightTime.coerceAtLeast(0).toDouble(), s.meanFlight, varianceOf(s.nFlight, s.m2Flight)))
            scored++
        }
        return if (scored == 0) 0.5 else confidenceFromAvgLogProb(logProb / scored)
    }

    fun getProfileSummary(): Map<String, Double> =
        profile.mapValues { (_, s) -> s.meanDwell }

    fun clearProfile() {
        profile.clear()
        recent.clear()
        locked = false
        learning = true
    }

    fun unlock() {
        locked = false
        onUnlocked?.invoke()
    }

    private fun zScore(value: Double, mean: Double, variance: Double): Double =
        if (variance <= 1e-9) 0.0 else (value - mean) / sqrt(variance)

    private fun varianceOf(n: Int, m2: Double): Double =
        if (n <= 1) 0.0 else m2 / (n - 1)

    private fun normalLogLikelihood(z: Double): Double =
        -0.5 * (z.pow(2) + LN_2PI)

    private fun confidenceFromAvgLogProb(avg: Double): Double {
        // avg log-likelihood of a standard normal at its own sample ≈ -0.9189
        // Map that to ~1.0; very negative avg → low confidence.
        val scaled = (avg + 1.5) / 1.5
        return scaled.coerceIn(0.0, 1.0)
    }

    companion object {
        private const val WINDOW_STROKES = 30
        private const val MIN_SCORE_STROKES = 8
        private const val LOCK_THRESHOLD = 0.30
        private const val LN_2PI = 1.8378770664093453

        @Volatile
        private var instance: TypingBiometricsManager? = null

        fun getInstance(context: Context): TypingBiometricsManager {
            return instance ?: synchronized(this) {
                instance ?: TypingBiometricsManager(context).also { instance = it }
            }
        }
    }
}
