package com.tasp.desktop

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import java.util.Base64

/**
 * On-device AES-GCM-256 encryption for the desktop hook.
 *
 * The key is derived locally (from a device passphrase or Keystore file) and
 * never leaves the device. Only ciphertext is transmitted to the relay.
 *
 * NOTE: For a production deployment the AES key is exchanged with the Android
 * peer during pairing (via QR, like the mobile transport). Here we use a
 * deterministic local key file so the module is self-contained and testable.
 */
object Crypto {

    private val random = SecureRandom()
    private const val GCM_TAG_BITS = 128
    private const val GCM_IV_BYTES = 12

    private val key: SecretKeySpec by lazy {
        val keyFile = java.io.File(System.getProperty("user.home"), ".tasp/desktop.key")
        if (!keyFile.exists()) {
            keyFile.parentFile?.mkdirs()
            val bytes = ByteArray(32).also { random.nextBytes(it) }
            keyFile.writeBytes(bytes)
            SecretKeySpec(bytes, "AES")
        } else {
            SecretKeySpec(keyFile.readBytes(), "AES")
        }
    }

    /** Encrypt [plaintext] → base64 ciphertext (IV prepended). */
    fun encryptAesGcm(plaintext: String): String {
        val iv = ByteArray(GCM_IV_BYTES).also { random.nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val ct = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        val out = iv + ct
        return Base64.getEncoder().encodeToString(out)
    }

    /** Decrypt base64 ciphertext (IV prepended) → plaintext. */
    fun decryptAesGcm(ciphertextB64: String): String {
        val raw = Base64.getDecoder().decode(ciphertextB64)
        val iv = raw.copyOfRange(0, GCM_IV_BYTES)
        val ct = raw.copyOfRange(GCM_IV_BYTES, raw.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        return String(cipher.doFinal(ct), Charsets.UTF_8)
    }
}

/** Hex-encode a string (used as a stable plaintext envelope before encryption). */
fun String.hexEncode(): String = this.toByteArray(Charsets.UTF_8).joinToString("") { "%02x".format(it) }

fun String.hexDecode(): String = runCatching {
    val bytes = ByteArray(this.length / 2) {
        this.substring(it * 2, it * 2 + 2).toInt(16).toByte()
    }
    String(bytes, Charsets.UTF_8)
}.getOrDefault("")
