package com.tasp.keyboard.protocol

import org.json.JSONObject
import android.util.Base64
import com.tasp.keyboard.crypto.CryptoManager

data class ClipAdvertisement(
    val deviceId: String,
    val contentHash: String,
    val contentType: String,
    val sizeBytes: Int,
    val timestamp: Long
) {
    fun toJson(): String = JSONObject().apply {
        put("d", deviceId)
        put("h", contentHash)
        put("t", contentType)
        put("s", sizeBytes)
        put("ts", timestamp)
    }.toString()

    companion object {
        fun fromJson(raw: String): ClipAdvertisement {
            val o = JSONObject(raw)
            return ClipAdvertisement(
                deviceId = o.getString("d"),
                contentHash = o.getString("h"),
                contentType = o.getString("t"),
                sizeBytes = o.getInt("s"),
                timestamp = o.getLong("ts")
            )
        }
    }
}

data class ClipPayload(
    val deviceId: String,
    val contentType: String,
    val ivBase64: String,
    val ciphertextBase64: String
) {
    fun toJson(): String = JSONObject().apply {
        put("d", deviceId)
        put("t", contentType)
        put("iv", ivBase64)
        put("ct", ciphertextBase64)
    }.toString()

    fun toEncryptedPayload(): CryptoManager.EncryptedPayload =
        CryptoManager.EncryptedPayload(
            iv = Base64.decode(ivBase64, Base64.NO_WRAP),
            ciphertext = Base64.decode(ciphertextBase64, Base64.NO_WRAP)
        )

    companion object {
        fun fromJson(raw: String): ClipPayload {
            val o = JSONObject(raw)
            return ClipPayload(
                deviceId = o.getString("d"),
                contentType = o.getString("t"),
                ivBase64 = o.getString("iv"),
                ciphertextBase64 = o.getString("ct")
            )
        }

        fun from(deviceId: String, contentType: String, encrypted: CryptoManager.EncryptedPayload): ClipPayload =
            ClipPayload(
                deviceId = deviceId,
                contentType = contentType,
                ivBase64 = Base64.encodeToString(encrypted.iv, Base64.NO_WRAP),
                ciphertextBase64 = Base64.encodeToString(encrypted.ciphertext, Base64.NO_WRAP)
            )
    }
}
