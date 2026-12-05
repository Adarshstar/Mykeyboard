package com.tasp.desktop

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CryptoTest {

    @Test
    fun `AES-GCM round-trip preserves plaintext`() {
        val original = "api_key_live_ABCDEFGHIJKLMNOP"
        val ct = Crypto.encryptAesGcm(original)
        assertTrue(ct.isNotEmpty())
        assertEquals(original, Crypto.decryptAesGcm(ct))
    }

    @Test
    fun `ciphertext is base64 and never equals plaintext`() {
        val original = "sensitive clipboard content"
        val ct = Crypto.encryptAesGcm(original)
        assertTrue(ct != original)
        // Base64 alphabet only.
        assertTrue(ct.all { it.isLetterOrDigit() || it == '+' || it == '/' || it == '=' })
    }

    @Test
    fun `hex round-trip works`() {
        val original = "invoice #12345"
        assertEquals(original, original.hexEncode().hexDecode())
    }
}
