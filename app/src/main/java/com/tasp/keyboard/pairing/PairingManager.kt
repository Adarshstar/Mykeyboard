package com.tasp.keyboard.pairing

import android.content.Context
import android.util.Base64
import com.tasp.keyboard.crypto.CryptoManager
import java.security.KeyPair
import java.util.UUID

class PairingManager(private val context: Context) {

    private val trustStore = TrustStore(context)
    private var pendingKeyPair: KeyPair? = null
    private var localDeviceId: String = getOrCreateLocalDeviceId(context)

    fun startPairing(): PairingCode {
        val keyPair = CryptoManager.generateKeyPair()
        pendingKeyPair = keyPair
        return PairingCode(
            deviceId = localDeviceId,
            publicKeyBase64 = Base64.encodeToString(keyPair.public.encoded, Base64.NO_WRAP),
            displayName = localDeviceDisplayName(context)
        )
    }

    fun completePairing(peerCode: PairingCode): Boolean {
        // Prevent pairing with ourselves
        if (peerCode.deviceId == localDeviceId) return false

        val keyPair = pendingKeyPair ?: return false
        pendingKeyPair = null // Clear immediately to prevent replay

        val peerPublicKeyBytes = Base64.decode(peerCode.publicKeyBase64, Base64.NO_WRAP)
        val sharedKey = CryptoManager.deriveSharedKey(keyPair.private, peerPublicKeyBytes)
        trustStore.saveTrustedDevice(peerCode.deviceId, sharedKey.encoded, peerCode.displayName)
        return true
    }

    fun trustStoreRef(): TrustStore = trustStore

    fun localDeviceId(): String = localDeviceId

    data class PairingCode(val deviceId: String, val publicKeyBase64: String, val displayName: String) {

        fun encode(): String = "$deviceId:$publicKeyBase64:$displayName"

        companion object {
            fun decode(raw: String): PairingCode {
                val parts = raw.split(":", limit = 3)

                return PairingCode(parts[0], parts[1], parts.getOrElse(2) { parts[0] })
            }
        }
    }

    companion object {
        private fun getOrCreateLocalDeviceId(context: Context): String {
            val prefs = context.getSharedPreferences("tasp_device", Context.MODE_PRIVATE)
            return prefs.getString("device_id", null) ?: UUID.randomUUID().toString().also {
                prefs.edit().putString("device_id", it).apply()
            }
        }

        private fun localDeviceDisplayName(context: Context): String {
            val settingName = android.provider.Settings.Global.getString(
                context.contentResolver,
                android.provider.Settings.Global.DEVICE_NAME
            )
            return if (!settingName.isNullOrBlank()) settingName else android.os.Build.MODEL
        }
    }
}
