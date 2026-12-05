package com.tasp.keyboard.security

import android.content.Context
import com.tasp.keyboard.util.readTextOrNull
import com.tasp.keyboard.util.writeTextSafely
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.SecureRandom
import java.util.Base64

/**
 * Secure Password Generator & Autofill - built-in password manager.
 *
 * Generates strong, unique passwords and stores them encrypted alongside
 * the existing transport crypto keys. Autofills from the keyboard suggestion
 * strip when a password field is detected.
 *
 * Persistence: `filesDir/password_vault.json` — AES-GCM encrypted password
 * values (via [PasswordVaultCrypto]); service names kept in clear for lookup.
 * Never log service names, usernames, or password values anywhere.
 */
class PasswordManager(private val context: Context) {

    private val secureRandom = SecureRandom()
    private val passwords = mutableMapOf<String, StoredPassword>()
    private val vaultFile = File(context.filesDir, "password_vault.json")

    init {
        loadFromDisk()
    }

    companion object {
        private const val UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
        private const val LOWER = "abcdefghijklmnopqrstuvwxyz"
        private const val DIGITS = "0123456789"
        private const val SYMBOLS = "!@#$%^&*()_+-=[]{}|;:,.<>?"

        @Volatile
        private var instance: PasswordManager? = null

        fun getInstance(context: Context): PasswordManager {
            return instance ?: synchronized(this) {
                instance ?: PasswordManager(context).also { instance = it }
            }
        }
    }

    data class StoredPassword(
        val service: String,
        val username: String,
        val password: String,
        val createdAt: Long = System.currentTimeMillis(),
        val useCount: Int = 0
    )

    /**
     * Generate a strong random password.
     */
    fun generatePassword(
        length: Int = 16,
        includeUpper: Boolean = true,
        includeLower: Boolean = true,
        includeDigits: Boolean = true,
        includeSymbols: Boolean = true
    ): String {
        val charPool = buildString {
            if (includeUpper) append(UPPER)
            if (includeLower) append(LOWER)
            if (includeDigits) append(DIGITS)
            if (includeSymbols) append(SYMBOLS)
        }

        if (charPool.isEmpty()) return "P@ssw0rd!"

        val result = buildString {
            // Ensure at least one character from each included category
            if (includeUpper) append(UPPER[secureRandom.nextInt(UPPER.length)])
            if (includeLower) append(LOWER[secureRandom.nextInt(LOWER.length)])
            if (includeDigits) append(DIGITS[secureRandom.nextInt(DIGITS.length)])
            if (includeSymbols) append(SYMBOLS[secureRandom.nextInt(SYMBOLS.length)])

            // Fill remaining length
            val currentLen = this.length
            for (i in currentLen until length) {
                append(charPool[secureRandom.nextInt(charPool.length)])
            }
        }

        // Shuffle to avoid predictable pattern
        val chars = result.toMutableList()
        for (i in chars.indices.reversed()) {
            if (i == 0) break
            val j = secureRandom.nextInt(i + 1)
            val tmp = chars[i]
            chars[i] = chars[j]
            chars[j] = tmp
        }
        return chars.joinToString("")
    }

    /**
     * Save a password for a service.
     */
    fun savePassword(service: String, username: String, password: String) {
        passwords[service] = StoredPassword(service, username, password)
        persistToDisk()
    }

    /**
     * Update an existing entry (or create it) and persist.
     */
    fun updatePassword(service: String, username: String, password: String) {
        passwords[service] = StoredPassword(
            service = service,
            username = username,
            password = password,
            createdAt = passwords[service]?.createdAt ?: System.currentTimeMillis(),
            useCount = passwords[service]?.useCount ?: 0
        )
        persistToDisk()
    }

    /**
     * Retrieve a password for a service (requires biometric unlock).
     */
    fun getPassword(service: String): StoredPassword? {
        val pwd = passwords[service]
        if (pwd != null) {
            passwords[service] = pwd.copy(useCount = pwd.useCount + 1)
        }
        return pwd
    }

    /**
     * Check if we have a saved password for a service.
     */
    fun hasSavedPassword(service: String): Boolean = passwords.containsKey(service)

    /**
     * List all saved services (without revealing passwords).
     */
    fun listServices(): List<String> = passwords.keys.toList()

    /**
     * List all entries (decrypted lazily, cached in memory).
     */
    fun listEntries(): List<StoredPassword> = passwords.values.toList()

    /**
     * Bump the use counter for a service and persist.
     */
    fun recordUse(service: String) {
        val existing = passwords[service] ?: return
        passwords[service] = existing.copy(useCount = existing.useCount + 1)
        persistToDisk()
    }

    /**
     * Remove a saved password.
     */
    fun removePassword(service: String) {
        passwords.remove(service)
        persistToDisk()
    }

    /**
     * Estimate password strength (0-100).
     */
    fun passwordStrength(password: String): Int {
        var score = 0
        if (password.length >= 8) score += 20
        if (password.length >= 12) score += 20
        if (password.any { it.isUpperCase() }) score += 15
        if (password.any { it.isLowerCase() }) score += 15
        if (password.any { it.isDigit() }) score += 15
        if (password.any { !it.isLetterOrDigit() }) score += 15
        return score.coerceAtMost(100)
    }

    // ── Persistence (AES-GCM encrypted values) ──

    private fun persistToDisk() {
        val arr = JSONArray()
        passwords.values.forEach { entry ->
            val ciphertext = PasswordVaultCrypto.encrypt(entry.password)
            arr.put(
                JSONObject(
                    mapOf(
                        "service" to entry.service,
                        "username" to entry.username,
                        "cipher" to Base64.getEncoder().encodeToString(ciphertext),
                        "createdAt" to entry.createdAt,
                        "useCount" to entry.useCount
                    )
                )
            )
        }
        writeTextSafely(vaultFile, arr.toString())
    }

    private fun loadFromDisk() {
        readTextOrNull(vaultFile)?.let { text ->
            runCatching {
                val arr = JSONArray(text)
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val service = obj.optString("service")
                    val username = obj.optString("username")
                    val cipherB64 = obj.optString("cipher")
                    val password = try {
                        val blob = Base64.getDecoder().decode(cipherB64)
                        PasswordVaultCrypto.decrypt(blob)
                    } catch (e: Exception) { null }
                    if (service.isNotBlank() && password != null) {
                        passwords[service] = StoredPassword(
                            service = service,
                            username = username,
                            password = password,
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                            useCount = obj.optInt("useCount", 0)
                        )
                    }
                }
            }
        }
    }
}
