package com.tasp.keyboard.transport

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import com.tasp.keyboard.crypto.CryptoManager
import com.tasp.keyboard.pairing.PairingManager
import com.tasp.keyboard.protocol.ClipAdvertisement
import com.tasp.keyboard.protocol.ClipPayload
import com.tasp.keyboard.translate.TranslationManager
import com.tasp.keyboard.theme.ConnectionStatus
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicReference
import javax.crypto.spec.SecretKeySpec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class TransportManager(
    private val context: Context,
    private val pairingManager: PairingManager
) {
    private val trustStore = pairingManager.trustStoreRef()
    private val localDeviceId = pairingManager.localDeviceId()
    private val clipboardManager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager

    private val bleTransport = BleTransport(context)
    private val lanTransport = LanTransport(context, localDeviceId)
    private val wifiAwareTransport = WifiAwareTransport(context, localDeviceId)
    private val cloudRelayTransport = CloudRelayTransport(context, localDeviceId, trustStore)

    private val lastRemoteAppliedHash = AtomicReference<String?>(null)
    private val lastLocalBroadcastHash = AtomicReference<String?>(null)
    private val lastRemoteAppliedDraftHash = AtomicReference<String?>(null)
    private val lastLocalDraftHash = AtomicReference<String?>(null)

    private val payloadsByRecipient = ConcurrentHashMap<Pair<String, String>, ClipPayload>()
    private val payloadKeyQueue = ConcurrentLinkedQueue<Pair<String, String>>()

    @Volatile private var isStarted = false

    private fun cachePayload(key: Pair<String, String>, payload: ClipPayload) {
        payloadsByRecipient[key] = payload
        payloadKeyQueue.add(key)
        while (payloadsByRecipient.size > MAX_CACHED_PAYLOADS) {
            val oldKey = payloadKeyQueue.poll()
            if (oldKey != null) payloadsByRecipient.remove(oldKey)
        }
    }

    private fun getCachedPayload(key: Pair<String, String>): ClipPayload? = payloadsByRecipient[key]

    private val statusScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var staleCheckJob: Job? = null

    fun start() {
        if (isStarted) return
        isStarted = true
        bleTransport.setListener(advertisementListener)
        lanTransport.setListener(advertisementListener)
        wifiAwareTransport.setListener(advertisementListener)
        cloudRelayTransport.setListener(advertisementListener)
        lanTransport.setPayloadProvider { requesterId, contentType -> getCachedPayload(requesterId to contentType) }
        wifiAwareTransport.setPayloadProvider { requesterId, contentType -> getCachedPayload(requesterId to contentType) }
        cloudRelayTransport.setPayloadProvider { requesterId, contentType -> getCachedPayload(requesterId to contentType) }

        trustStore.listTrustedDevices().forEach { (id, _) -> DeviceStatusStore.update(id, ConnectionStatus.OFFLINE) }
        bleTransport.start()
        lanTransport.start()
        wifiAwareTransport.start()
        cloudRelayTransport.start()

        staleCheckJob = statusScope.launch {
            while (isActive) {
                delay(STALE_CHECK_INTERVAL_MS)
                DeviceStatusStore.markStaleAsOffline(STALE_THRESHOLD_MS)
            }
        }
    }

    fun stop() {
        isStarted = false
        bleTransport.stop()
        lanTransport.stop()
        wifiAwareTransport.stop()
        cloudRelayTransport.stop()
        staleCheckJob?.cancel()
    }

    fun onLocalClipboardChanged(text: String) {
        val translatedText = TranslationManager.translate(text)
        val bytes = text.toByteArray(StandardCharsets.UTF_8)
        val hash = CryptoManager.contentHash(bytes)
        if (!broadcastIfNew(bytes, hash, "text", lastRemoteAppliedHash.get(), lastLocalBroadcastHash) { lastLocalBroadcastHash.set(it) }) return
        val advertisement = buildAdvertisement(bytes, hash, "text")
        bleTransport.advertise(advertisement)
        lanTransport.advertise(advertisement)
        wifiAwareTransport.advertise(advertisement)
        cloudRelayTransport.advertise(advertisement)
        // Also broadcast translated version if different
        if (translatedText != text) {
            val translatedBytes = translatedText.toByteArray(StandardCharsets.UTF_8)
            val translatedHash = CryptoManager.contentHash(translatedBytes)
            val translatedAd = buildAdvertisement(translatedBytes, translatedHash, "text_translated")
            bleTransport.advertise(translatedAd)
            lanTransport.advertise(translatedAd)
            wifiAwareTransport.advertise(translatedAd)
            cloudRelayTransport.advertise(translatedAd)
        }
    }

    fun onLocalDraftChanged(text: String) {
        val translatedText = TranslationManager.translate(text)
        val bytes = text.toByteArray(StandardCharsets.UTF_8)
        val hash = CryptoManager.contentHash(bytes)
        if (!broadcastIfNew(bytes, hash, "draft", lastRemoteAppliedDraftHash.get(), lastLocalDraftHash) { lastLocalDraftHash.set(it) }) return
        val advertisement = buildAdvertisement(bytes, hash, "draft")
        lanTransport.advertise(advertisement)
        wifiAwareTransport.advertise(advertisement)
        cloudRelayTransport.advertise(advertisement)
        // Also broadcast translated version if different
        if (translatedText != text) {
            val translatedBytes = translatedText.toByteArray(StandardCharsets.UTF_8)
            val translatedHash = CryptoManager.contentHash(translatedBytes)
            val translatedAd = buildAdvertisement(translatedBytes, translatedHash, "draft_translated")
            lanTransport.advertise(translatedAd)
            wifiAwareTransport.advertise(translatedAd)
            cloudRelayTransport.advertise(translatedAd)
        }
    }

    private fun broadcastIfNew(plaintextBytes: ByteArray, hash: String, contentType: String, lastRemoteHash: String?, lastLocalHash: AtomicReference<String?>, setLastLocalHash: (String) -> Unit): Boolean {
        // Atomic check-and-set to prevent race conditions across coroutines
        val current = lastLocalHash.get()
        if (hash == lastRemoteHash || hash == current) return false
        if (!lastLocalHash.compareAndSet(current, hash)) return false // Another coroutine already set it

        val trustedDevices = trustStore.listTrustedDevices()
        if (trustedDevices.isEmpty()) return false

        trustedDevices.forEach { (deviceId, _) ->
            val keyBytes = trustStore.getDerivedKey(deviceId) ?: return@forEach
            val key = SecretKeySpec(keyBytes, "AES")
            val encrypted = CryptoManager.encrypt(key, plaintextBytes)
            cachePayload(deviceId to contentType, ClipPayload.from(localDeviceId, contentType, encrypted))
        }
        return true
    }

    private fun buildAdvertisement(plaintextBytes: ByteArray, hash: String, contentType: String) = ClipAdvertisement(
        deviceId = localDeviceId,
        contentHash = hash,
        contentType = contentType,
        sizeBytes = plaintextBytes.size,
        timestamp = System.currentTimeMillis()
    )

    private val advertisementListener = object : ClipTransport.TransportListener {
        override fun onAdvertisementReceived(advertisement: ClipAdvertisement) {
            if (advertisement.deviceId == localDeviceId) return
            if (!trustStore.isTrusted(advertisement.deviceId)) {
                DeviceStatusStore.update(advertisement.deviceId, ConnectionStatus.NOT_TRUSTED)
                return
            }

            // Skip if we already applied this exact content (prevents echo loop)
            if (advertisement.contentHash == lastRemoteAppliedHash.get() && advertisement.contentType == "text") return
            if (advertisement.contentHash == lastRemoteAppliedDraftHash.get() && advertisement.contentType == "draft") return

            when (advertisement.contentType) {
                "draft" -> handleDraftAdvertisement(advertisement)
                else -> handleClipboardAdvertisement(advertisement)
            }
        }
    }

    private fun handleClipboardAdvertisement(advertisement: ClipAdvertisement) {
        if (advertisement.contentHash == lastRemoteAppliedHash.get()) return

        DeviceStatusStore.update(advertisement.deviceId, ConnectionStatus.NEARBY)
        DeviceStatusStore.update(advertisement.deviceId, ConnectionStatus.SYNCING)
        fetchPreferringAware(advertisement) { bytes ->
            if (bytes == null) {
                DeviceStatusStore.update(advertisement.deviceId, ConnectionStatus.ERROR)
                return@fetchPreferringAware
            }
            runCatching {
                val payload = ClipPayload.fromJson(String(bytes, StandardCharsets.UTF_8))
                val keyBytes = trustStore.getDerivedKey(advertisement.deviceId) ?: return@fetchPreferringAware
                val key = SecretKeySpec(keyBytes, "AES")
                val plaintext = CryptoManager.decrypt(key, payload.toEncryptedPayload())
                applyToLocalClipboard(String(plaintext, StandardCharsets.UTF_8), advertisement.contentHash, advertisement.deviceId.take(8))
                DeviceStatusStore.update(advertisement.deviceId, ConnectionStatus.CONNECTED)
            }.onFailure {
                DeviceStatusStore.update(advertisement.deviceId, ConnectionStatus.ERROR)
            }
        }
    }

    private fun handleDraftAdvertisement(advertisement: ClipAdvertisement) {
        if (advertisement.contentHash == lastRemoteAppliedDraftHash.get()) return

        DeviceStatusStore.update(advertisement.deviceId, ConnectionStatus.NEARBY)
        fetchPreferringAware(advertisement) { bytes ->
            if (bytes == null) return@fetchPreferringAware
            runCatching {
                val payload = ClipPayload.fromJson(String(bytes, StandardCharsets.UTF_8))
                val keyBytes = trustStore.getDerivedKey(advertisement.deviceId) ?: return@fetchPreferringAware
                val key = SecretKeySpec(keyBytes, "AES")
                val plaintext = CryptoManager.decrypt(key, payload.toEncryptedPayload())
                lastRemoteAppliedDraftHash.set(advertisement.contentHash)
                DraftSyncStore.publishIncomingDraft(advertisement.deviceId, String(plaintext, StandardCharsets.UTF_8))
            }
        }
    }

    private fun fetchPreferringAware(advertisement: ClipAdvertisement, onResult: (ByteArray?) -> Unit) {
        wifiAwareTransport.fetchPayload(advertisement.deviceId, advertisement.contentType) { awareResult ->
            if (awareResult != null) {
                onResult(awareResult)
            } else {
                lanTransport.fetchPayload(advertisement.deviceId, advertisement.contentType) { lanResult ->
                    if (lanResult != null) {
                        onResult(lanResult)
                    } else {
                        cloudRelayTransport.fetchPayload(advertisement.deviceId, advertisement.contentType, onResult)
                    }
                }
            }
        }
    }

    private fun applyToLocalClipboard(text: String, hash: String, deviceLabel: String = "Paired device") {
        lastRemoteAppliedHash.set(hash)
        lastLocalBroadcastHash.set(hash) // Prevent echo loop when clip listener fires
        val clip = ClipData.newPlainText("tasp-synced", text)
        clipboardManager.setPrimaryClip(clip)
        // Hero vault: surface remote clips in history with peer label
        runCatching {
            val store = com.tasp.keyboard.clipboard.ClipboardHistoryStore.load(context)
            store.addFromPeer(text, deviceLabel)
            store.persistNow()
            com.tasp.keyboard.otp.OtpDetector.rememberFromClipboard(text)
            com.tasp.keyboard.sync.SyncStatusStore.markInbound(context, deviceLabel)
        }
    }

    companion object {

        private const val STALE_CHECK_INTERVAL_MS = 10_000L
        private const val STALE_THRESHOLD_MS = 30_000L
        private const val MAX_CACHED_PAYLOADS = 100
    }
}
