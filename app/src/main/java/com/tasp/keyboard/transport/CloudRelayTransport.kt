package com.tasp.keyboard.transport

import android.content.Context
import android.util.Log
import com.tasp.keyboard.pairing.TrustStore
import com.tasp.keyboard.protocol.ClipAdvertisement
import com.tasp.keyboard.protocol.ClipPayload
import com.tasp.keyboard.theme.TaspPreferences
import java.nio.charset.StandardCharsets
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject

class CloudRelayTransport(
    private val context: Context,
    private val localDeviceId: String,
    private val trustStore: TrustStore
) : ClipTransport {

    private var listener: ClipTransport.TransportListener? = null
    private var payloadProvider: ((String, String) -> ClipPayload?)? = null

    private val receivedPayloads = mutableMapOf<Pair<String, String>, ClipPayload>()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var pollJob: Job? = null

    override fun start() {
        val baseUrl = activeRelayUrl(context) ?: return

        pollJob = scope.launch {
            while (isActive) {
                runCatching { pollInbox(baseUrl) }
                    .onFailure { Log.w(TAG, "inbox poll failed (relay unreachable or misconfigured?)", it) }
                delay(POLL_INTERVAL_MS)
            }
        }
    }

    override fun stop() {
        pollJob?.cancel()
        pollJob = null
    }

    override fun setListener(listener: ClipTransport.TransportListener) {
        this.listener = listener
    }

    fun setPayloadProvider(provider: (String, String) -> ClipPayload?) {
        payloadProvider = provider
    }

    override fun advertise(advertisement: ClipAdvertisement) {
        val baseUrl = activeRelayUrl(context) ?: return
        val provider = payloadProvider ?: return

        trustStore.listTrustedDevices().forEach { (recipientId, _) ->
            if (recipientId == localDeviceId) return@forEach
            val payload = provider(recipientId, advertisement.contentType) ?: return@forEach
            scope.launch {
                runCatching {
                    val body = JSONObject().apply {
                        put("toDeviceId", recipientId)
                        put("fromDeviceId", localDeviceId)
                        put("advertisement", JSONObject(advertisement.toJson()))
                        put("payload", JSONObject(payload.toJson()))
                    }
                    postJson("$baseUrl/relay/advertise", body)
                }.onFailure { Log.w(TAG, "advertise POST to relay failed for $recipientId", it) }
            }
        }
    }

    override fun fetchPayload(fromDeviceId: String, contentType: String, onResult: (ByteArray?) -> Unit) {
        // Check cache first
        val cached = receivedPayloads[fromDeviceId to contentType]
        cached?.toJson()?.toByteArray(StandardCharsets.UTF_8)?.let { onResult(it); return }
        // Fall back to fetching from relay server
        val baseUrl = activeRelayUrl(context) ?: return onResult(null)
        scope.launch {
            val result = runCatching {
                val response = getJson("$baseUrl/relay/inbox/$localDeviceId") ?: return@runCatching null
                val array = response.optJSONArray("messages") ?: return@runCatching null
                for (i in 0 until array.length()) {
                    val entry = array.getJSONObject(i)
                    if (entry.getString("fromDeviceId") != fromDeviceId) continue
                    val advertisement = ClipAdvertisement.fromJson(entry.getJSONObject("advertisement").toString())
                    if (advertisement.contentType != contentType) continue
                    val payload = ClipPayload.fromJson(entry.getJSONObject("payload").toString())
                    receivedPayloads[fromDeviceId to payload.contentType] = payload
                    return@runCatching payload.toJson().toByteArray(StandardCharsets.UTF_8)
                }
                null
            }.getOrNull()
            onResult(result)
        }
    }

    private fun pollInbox(baseUrl: String) {
        val response = getJson("$baseUrl/relay/inbox/$localDeviceId") ?: return
        val array = response.optJSONArray("messages") ?: return
        for (i in 0 until array.length()) {
            runCatching {
                val entry = array.getJSONObject(i)
                val fromDeviceId = entry.getString("fromDeviceId")
                if (!trustStore.isTrusted(fromDeviceId)) return@runCatching
                val advertisement = ClipAdvertisement.fromJson(entry.getJSONObject("advertisement").toString())
                val payload = ClipPayload.fromJson(entry.getJSONObject("payload").toString())
                receivedPayloads[fromDeviceId to payload.contentType] = payload
                listener?.onAdvertisementReceived(advertisement)
            }.onFailure { Log.w(TAG, "malformed inbox entry from relay, skipping", it) }
        }
    }

    private fun postJson(urlString: String, body: JSONObject) {
        val connection = URL(urlString).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.outputStream.use { it.write(body.toString().toByteArray(StandardCharsets.UTF_8)) }
            connection.responseCode
        } finally {
            connection.disconnect()
        }
    }

    private fun getJson(urlString: String): JSONObject? {
        val connection = URL(urlString).openConnection() as HttpURLConnection
        return try {
            connection.requestMethod = "GET"
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return null
            JSONObject(connection.inputStream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() })
        } finally {
            connection.disconnect()
        }
    }

    private fun activeRelayUrl(context: Context): String? {
        if (!TaspPreferences.isCloudRelayEnabled(context)) return null
        val url = TaspPreferences.cloudRelayUrl(context)
        return url.ifBlank { null }
    }

    companion object {
        private const val TAG = "CloudRelayTransport"

        private const val POLL_INTERVAL_MS = 15_000L
        private const val TIMEOUT_MS = 10_000
    }
}
