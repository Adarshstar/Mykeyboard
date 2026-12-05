package com.tasp.keyboard.pairing

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import android.util.Base64

class TrustStore(context: Context) {

    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val prefs = EncryptedSharedPreferences.create(
        context,
        "tasp_trust_store",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    fun saveTrustedDevice(deviceId: String, derivedKeyBytes: ByteArray, displayName: String) {
        prefs.edit()
            .putString("key_$deviceId", Base64.encodeToString(derivedKeyBytes, Base64.NO_WRAP))
            .putString("name_$deviceId", displayName)
            .apply()
        val known = prefs.getStringSet("known_devices", emptySet())!!.toMutableSet()
        known.add(deviceId)
        prefs.edit().putStringSet("known_devices", known).apply()
    }

    fun getDerivedKey(deviceId: String): ByteArray? =
        prefs.getString("key_$deviceId", null)?.let { Base64.decode(it, Base64.NO_WRAP) }

    fun isTrusted(deviceId: String): Boolean = getDerivedKey(deviceId) != null

    fun trustedCount(): Int = listTrustedDevices().size

    fun listTrustedDevices(): List<Pair<String, String>> =
        prefs.getStringSet("known_devices", emptySet())!!.map {
            it to (prefs.getString("name_$it", it) ?: it)
        }

    fun forget(deviceId: String) {
        prefs.edit().remove("key_$deviceId").remove("name_$deviceId").apply()
        val known = prefs.getStringSet("known_devices", emptySet())!!.toMutableSet()
        known.remove(deviceId)
        prefs.edit().putStringSet("known_devices", known).apply()
    }

    fun rename(deviceId: String, newName: String) {
        if (!isTrusted(deviceId)) return
        prefs.edit().putString("name_$deviceId", newName).apply()
    }
}
