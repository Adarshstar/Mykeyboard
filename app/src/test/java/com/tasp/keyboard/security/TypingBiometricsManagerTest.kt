package com.tasp.keyboard.security

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TypingBiometricsManagerTest {

    private lateinit var context: Context
    private lateinit var manager: TypingBiometricsManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        manager = TypingBiometricsManager(context)
        manager.setLearning(false)
    }

    private fun typeConsistent(size: Int) {
        repeat(size) {
            manager.recordKeystroke('a', 80L, 120L)
        }
    }

    @Test
    fun `consistent typing yields high confidence`() {
        typeConsistent(40)
        val score = manager.getConfidenceScore()
        assertTrue("expected high confidence, got $score", score > 0.5)
    }

    @Test
    fun `locked flag is false when cadence matches`() {
        typeConsistent(40)
        assertEquals(false, manager.isLocked())
    }

    @Test
    fun `clear profile resets learning state`() {
        typeConsistent(40)
        manager.clearProfile()
        assertTrue(manager.isLearning())
    }

    @Test
    fun `abnormal cadence after learning lowers confidence`() {
        // Learn a fast, stable profile.
        typeConsistent(60)
        val baseline = manager.getConfidenceScore()

        // Now type with wildly different, erratic timing.
        repeat(40) { i ->
            manager.recordKeystroke('a', (400 + i * 15).toLong(), (500 + (i % 7) * 60).toLong())
        }
        val anomalous = manager.getConfidenceScore()
        assertTrue("expected anomalous score below baseline ($baseline), got $anomalous", anomalous < baseline)
    }
}
