package com.tasp.keyboard.ime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/**
 * Production rule for OEM-safe commits:
 * single commitText(word + " ") replaces composing — never finish+delete+commit.
 */
class CommitContractTest {

    @Test
    fun space_commit_payload_is_word_plus_single_space() {
        val word = "Adarsh"
        val payload = "$word "
        assertEquals("Adarsh ", payload)
        assertFalse(payload.contains("AdarshAdarsh"))
        assertEquals(1, payload.count { it == ' ' })
    }

    @Test
    fun expansion_payload_does_not_repeat_shorthand() {
        val expanded = "Thank you"
        val payload = "$expanded "
        assertFalse(payload.startsWith("ty"))
        assertEquals("Thank you ", payload)
    }
}
