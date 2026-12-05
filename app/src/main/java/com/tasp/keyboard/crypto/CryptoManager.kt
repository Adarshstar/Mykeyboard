package com.tasp.keyboard.crypto

import java.nio.charset.StandardCharsets
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.spec.X509EncodedKeySpec
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

object CryptoManager {

    private const val EC_CURVE = "secp256r1"
    private const val GCM_TAG_BITS = 128
    private const val GCM_IV_BYTES = 12

    fun generateKeyPair(): KeyPair {
        val kpg = KeyPairGenerator.getInstance("EC")
        kpg.initialize(java.security.spec.ECGenParameterSpec(EC_CURVE))
        return kpg.generateKeyPair()
    }

    fun deriveSharedKey(localPrivate: java.security.PrivateKey, remotePublicKeyBytes: ByteArray): SecretKeySpec {
        val keyFactory = KeyFactory.getInstance("EC")
        val remotePublicKey = keyFactory.generatePublic(X509EncodedKeySpec(remotePublicKeyBytes))

        val agreement = KeyAgreement.getInstance("ECDH")
        agreement.init(localPrivate)
        agreement.doPhase(remotePublicKey, true)
        val sharedSecret = agreement.generateSecret()

        val okm = hkdfSha256(ikm = sharedSecret, salt = HKDF_SALT, info = HKDF_INFO, length = 32)
        return SecretKeySpec(okm, "AES")
    }

    private val HKDF_SALT = "TASP-Keyboard-clipboard-bridge-v1-salt".toByteArray(StandardCharsets.UTF_8)

    private val HKDF_INFO = "TASP-clipboard-bridge-AES256GCM-v1".toByteArray(StandardCharsets.UTF_8)

    private fun hkdfSha256(ikm: ByteArray, salt: ByteArray, info: ByteArray, length: Int): ByteArray {
        fun hmacSha256(key: ByteArray, data: ByteArray): ByteArray {
            val mac = javax.crypto.Mac.getInstance("HmacSHA256")
            mac.init(SecretKeySpec(key, "HmacSHA256"))
            return mac.doFinal(data)
        }

        val prk = hmacSha256(salt, ikm)

        val okm = ByteArray(length)
        var previousBlock = ByteArray(0)
        var offset = 0
        var counter = 1
        while (offset < length) {
            val input = previousBlock + info + byteArrayOf(counter.toByte())
            previousBlock = hmacSha256(prk, input)
            val toCopy = minOf(previousBlock.size, length - offset)
            System.arraycopy(previousBlock, 0, okm, offset, toCopy)
            offset += toCopy
            counter++
        }
        return okm
    }

    fun encrypt(key: SecretKeySpec, plaintext: ByteArray): EncryptedPayload {
        val iv = ByteArray(GCM_IV_BYTES).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val ciphertext = cipher.doFinal(plaintext)
        return EncryptedPayload(iv, ciphertext)
    }

    fun decrypt(key: SecretKeySpec, payload: EncryptedPayload): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, payload.iv))
        return cipher.doFinal(payload.ciphertext)
    }

    fun contentHash(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    data class EncryptedPayload(val iv: ByteArray, val ciphertext: ByteArray)
}
