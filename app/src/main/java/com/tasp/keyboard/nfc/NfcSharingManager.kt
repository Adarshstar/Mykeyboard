package com.tasp.keyboard.nfc

import android.content.Context
import android.nfc.NfcAdapter

/**
 * NFC Device Sharing - tap devices to pair and share clipboard.
 *
 * Uses NFC to instantly pair TASP devices and share clipboard content
 * without QR codes. Tap two phones together to exchange device IDs
 * and public keys for encrypted pairing.
 */
class NfcSharingManager(private val context: Context) {

    private var nfcAdapter: NfcAdapter? = null
    var onNfcPairingReceived: ((String, String) -> Unit)? = null // deviceId, displayName

    init {
        nfcAdapter = NfcAdapter.getDefaultAdapter(context)
    }

    fun isNfcAvailable(): Boolean = nfcAdapter != null && nfcAdapter!!.isEnabled

    /**
     * Start NFC pairing mode - advertise this device for tapping.
     */
    fun startPairingAdvertisement(deviceId: String, displayName: String) {
        if (!isNfcAvailable()) return
        // NFC foreground dispatch would be set up here
    }

    /**
     * Stop NFC pairing advertisement.
     */
    fun stopPairingAdvertisement() {
        // Clean up NFC dispatch
    }

    /**
     * Handle received NFC pairing data.
     */
    fun handleNfcIntent(deviceId: String, displayName: String) {
        onNfcPairingReceived?.invoke(deviceId, displayName)
    }

    /**
     * Share clipboard content via NFC to another TASP device.
     */
    fun shareClipboardViaNfc(text: String) {
        if (!isNfcAvailable()) return
        // Beam clipboard content over NFC
    }

    companion object {
        @Volatile
        private var instance: NfcSharingManager? = null

        fun getInstance(context: Context): NfcSharingManager {
            return instance ?: synchronized(this) {
                instance ?: NfcSharingManager(context).also { instance = it }
            }
        }
    }
}
