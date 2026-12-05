package com.tasp.keyboard.suggest

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.tasp.keyboard.clipboard.ClipEntry
import com.tasp.keyboard.clipboard.ClipboardHistoryStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ClipboardAutocompleteTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    private fun storeWith(vararg entries: ClipEntry): ClipboardHistoryStore {
        val store = ClipboardHistoryStore.load(context)
        entries.forEach { store.add(it.text) }
        return store
    }

    @Test
    fun `exact prefix match is ranked above substring match`() {
        val store = storeWith(
            ClipEntry(text = "ak_live_abc123"),
            ClipEntry(text = "some invoice number 99999")
        )
        val engine = ClipboardAutocomplete(store)
        val results = engine.suggestionsFor("ak_live")
        assertEquals(1, results.size)
        assertEquals("ak_live_abc123", results[0].word)
        assertEquals(SuggestionKind.CLIPBOARD, results[0].kind)
        assertTrue(results[0].exact)
    }

    @Test
    fun `empty prefix surfaces recent clipboard as quick-paste chips`() {
        val store = storeWith(ClipEntry(text = "first"), ClipEntry(text = "second"))
        val engine = ClipboardAutocomplete(store)
        val results = engine.suggestionsFor("", limit = 3)
        assertTrue(results.isNotEmpty())
        assertTrue(results.all { it.kind == SuggestionKind.CLIPBOARD })
    }

    @Test
    fun `non-matching prefix returns nothing`() {
        val store = storeWith(ClipEntry(text = "api_key_xyz"))
        val engine = ClipboardAutocomplete(store)
        assertEquals(0, engine.suggestionsFor("zzzz").size)
    }

    @Test
    fun `pinned clipboard item is boosted above unpinned`() {
        val store = storeWith(
            ClipEntry(text = "unpinned_text"),
            ClipEntry(text = "pinned_text", pinned = true)
        )
        val engine = ClipboardAutocomplete(store)
        val results = engine.suggestionsFor("text")
        assertEquals("pinned_text", results[0].word)
    }
}
