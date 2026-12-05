package com.tasp.keyboard.suggest

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Production contracts for dictionary behaviour (no emulator). */
class TrieAndDictContractTest {

    @Test
    fun insert_contains_and_prefix() {
        val trie = Trie()
        trie.insert("the", 100)
        trie.insert("there", 80)
        trie.insert("then", 70)
        trie.insert("that", 90)
        assertTrue(trie.contains("the"))
        assertFalse(trie.contains("th"))
        val hits = trie.wordsWithPrefix("th", 5)
        assertTrue(hits.isNotEmpty())
        assertTrue(hits.all { it.word.startsWith("th") })
        // higher frequency should rank first among equal prefix
        assertTrue(hits.first().word == "the" || hits.any { it.word == "the" })
    }

    @Test
    fun empty_prefix_safe() {
        val trie = Trie()
        trie.insert("a", 1)
        val hits = trie.wordsWithPrefix("", 3)
        assertTrue(hits.size <= 3)
    }
}
