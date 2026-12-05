package com.tasp.desktop

import io.ktor.client.*
import io.ktor.client.engine.cio.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString

@Serializable
data class AdvertiseRequest(
    val toDeviceId: String,
    val fromDeviceId: String,
    val advertisement: String? = null,
    val payload: PayloadEnvelope? = null
)

@Serializable
data class PayloadEnvelope(
    val contentType: String,
    val ciphertextB64: String
)

/**
 * Minimal client for the TASP Zero-Trust Relay.
 * Only ever sends ciphertext — the server never sees plaintext.
 */
object RelayClient {

    private val client = HttpClient(CIO)
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun post(
        relayUrl: String,
        fromDeviceId: String,
        toDeviceId: String,
        ciphertextB64: String,
        contentType: String = "clipboard"
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val body = AdvertiseRequest(
                toDeviceId = toDeviceId,
                fromDeviceId = fromDeviceId,
                payload = PayloadEnvelope(contentType, ciphertextB64)
            )
            val response = client.post("${relayUrl.trimEnd('/')}/relay/advertise") {
                contentType(ContentType.Application.Json)
                setBody(json.encodeToString(body))
            }
            response.status.isSuccess()
        }.getOrDefault(false)
    }

    suspend fun fetchInbox(
        relayUrl: String,
        deviceId: String
    ): List<RelayMessageDto> = withContext(Dispatchers.IO) {
        runCatching {
            val response = client.get("${relayUrl.trimEnd('/')}/relay/inbox/$deviceId")
            if (!response.status.isSuccess()) emptyList()
            else {
                val text = response.bodyAsText()
                json.decodeFromString<InboxDto>(text).messages
            }
        }.getOrDefault(emptyList())
    }
}

@Serializable
data class RelayMessageDto(
    val id: String,
    val fromDeviceId: String,
    val toDeviceId: String,
    val contentType: String,
    val ciphertextB64: String,
    val createdAtEpochMs: Long
)

@Serializable
data class InboxDto(val messages: List<RelayMessageDto>)
