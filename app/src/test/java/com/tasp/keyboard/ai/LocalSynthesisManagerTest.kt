package com.tasp.keyboard.ai

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LocalSynthesisManagerTest {

    private lateinit var context: Context
    private lateinit var synthesis: LocalSynthesisManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        synthesis = LocalSynthesisManager(context)
    }

    @Test
    fun `summarize shortens long text`() {
        val long = "The quick brown fox jumps over the lazy dog. " +
            "It is a well known pangram. " +
            "Every letter of the English alphabet appears at least once. " +
            "This sentence adds more context that is not essential."
        val summary = synthesis.summarize(long, maxSentences = 2)
        assertTrue(summary.length < long.length)
        assertTrue(summary.isNotBlank())
    }

    @Test
    fun `polish sentence-cases and cleans whitespace`() {
        val raw = "  this IS a  sentence   that needs Cleaning.  "
        val polished = synthesis.polish(raw)
        assertTrue(polished.startsWith("This"))
        assertTrue(!polished.contains("  "))
    }

    @Test
    fun `translate returns text when target matches`() {
        val out = synthesis.translate("hello world", "en")
        // TranslationManager is source=target by default → returns unchanged.
        assertTrue(out.contains("hello"))
    }
}
