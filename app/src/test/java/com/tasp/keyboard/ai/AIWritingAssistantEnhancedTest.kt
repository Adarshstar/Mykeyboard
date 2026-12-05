package com.tasp.keyboard.ai

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AIWritingAssistantEnhancedTest {

    private lateinit var context: Context
    private lateinit var assistant: AIWritingAssistant

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        assistant = AIWritingAssistant.getInstance(context)
    }

    @Test
    fun `detect grammar and suggest corrections`() {
        val text = "i am going to the store"
        val suggestions = assistant.analyzeText(text)
        assertTrue(suggestions.isNotEmpty())
        assertTrue(suggestions.any { it.type == WritingSuggestionType.GRAMMAR })
    }

    @Test
    fun `detect semantic ambiguity`() {
        val text = "It is known that he will come."
        val suggestions = assistant.analyzeText(text)
        assertTrue(suggestions.isNotEmpty())
        assertTrue(suggestions.any { it.type == WritingSuggestionType.SEMANTICS })
    }

    @Test
    fun `detect cliches`() {
        val text = "It's a piece of cake."
        val suggestions = assistant.analyzeText(text)
        assertTrue(suggestions.isNotEmpty())
        assertTrue(suggestions.any { it.type == WritingSuggestionType.STYLE })
    }

    @Test
    fun `detect spelling`() {
        val text = "Recieve this book."
        val suggestions = assistant.analyzeText(text)
        assertTrue(suggestions.isNotEmpty())
        assertTrue(suggestions.any { it.type == WritingSuggestionType.SPELLING })
    }

    @Test
    fun `detect punctuation`() {
        val text = "Hello world"
        val suggestions = assistant.analyzeText(text)
        assertTrue(suggestions.isNotEmpty())
        assertTrue(suggestions.any { it.type == WritingSuggestionType.PUNCTUATION })
    }
}