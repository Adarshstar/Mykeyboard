package com.tasp.keyboard.premium

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.tasp.keyboard.theme.TaspPreferences

/**
 * Secure entitlement storage.
 * - Pro flag in EncryptedSharedPreferences (AES256 via Android Keystore)
 * - Mirrors to TaspPreferences for lightweight feature gates
 * - Purchase tokens stored hashed; never log tokens
 *
 * Production: also verify purchases with Play Developer API on your backend.
 */
object LicenseSecurity {

    private const val FILE = "tasp_license_secure"
    private const val KEY_PRO = "pro_active"
    private const val KEY_TIER = "tier_id"
    private const val KEY_TOKEN_HASH = "token_hash"
    private const val KEY_EXPIRY = "expiry_ms"
    private const val KEY_INSTALL_ID = "install_id"

    private fun prefs(context: Context) = try {
        val master = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            FILE,
            master,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (_: Exception) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    }

    fun isPro(context: Context): Boolean {
        val secure = prefs(context).getBoolean(KEY_PRO, false)
        val expiry = prefs(context).getLong(KEY_EXPIRY, 0L)
        if (secure && expiry > 0 && System.currentTimeMillis() > expiry) {
            clear(context)
            return false
        }
        return secure || TaspPreferences.isProUnlocked(context)
    }

    fun ensureInstallId(context: Context): String {
        val p = prefs(context)
        val existing = p.getString(KEY_INSTALL_ID, null)
        if (existing != null) return existing
        val id = java.util.UUID.randomUUID().toString()
        p.edit().putString(KEY_INSTALL_ID, id).apply()
        return id
    }

    fun grantPro(
        context: Context,
        tierId: String,
        purchaseToken: String?,
        expiryMs: Long = 0L
    ) {
        ensureInstallId(context)
        val hash = purchaseToken?.let {
            java.security.MessageDigest.getInstance("SHA-256")
                .digest(it.toByteArray())
                .joinToString("") { b -> "%02x".format(b) }
        } ?: ""
        prefs(context).edit()
            .putBoolean(KEY_PRO, true)
            .putString(KEY_TIER, tierId)
            .putString(KEY_TOKEN_HASH, hash)
            .putLong(KEY_EXPIRY, expiryMs)
            .apply()
        TaspPreferences.setProUnlocked(context, true)
    }

    fun clear(context: Context) {
        prefs(context).edit().clear().apply()
        TaspPreferences.setProUnlocked(context, false)
    }

    fun tierId(context: Context): String? =
        prefs(context).getString(KEY_TIER, null)
}
