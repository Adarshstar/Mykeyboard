package com.tasp.relay

import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.calllogging.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.plugins.statuspages.*
import io.ktor.server.plugins.ratelimit.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

// ─────────────────────────────────────────────────────────────────────────────
// ZERO-TRUST CLOUD RELAY
//
// This server is a *blind router*. It never sees plaintext, never stores or
// derives any keys, and only ever persists opaque ciphertext blobs (as
// base64 strings) plus routing metadata (fromDeviceId, toDeviceId, timestamp).
//
// The encryption is done entirely client-side (AES-GCM-256 via the Android
// CryptoManager). The relay holds:
//   - NO private keys
//   - NO plaintext payloads
//   - NO ability to decrypt, inspect, or correlate content across devices
//
// Security model: the relay is a dumb mailbox. If it is fully compromised,
// an attacker learns only WHO sent a message to WHOM and WHEN — never WHAT.
// This is the architectural moat: Big Tech cannot offer this because their
// business model depends on reading user data.
// ─────────────────────────────────────────────────────────────────────────────

@Serializable
data class RelayMessage(
    val id: String,
    val fromDeviceId: String,
    val toDeviceId: String,
    val contentType: String,
    val ciphertextB64: String, // opaque AES-GCM-256 payload, base64-encoded
    val createdAtEpochMs: Long,
    val advertisementJson: String? = null
)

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

@Serializable
data class InboxResponse(
    val messages: List<RelayMessage>
)

/**
 * In-memory mailbox store. Messages are time-boxed (TTL) and capped per inbox.
 * No persistence by default — restarting the server clears all messages,
 * which is the correct zero-retention posture for a blind relay.
 *
 * If persistence is required for multi-node deployments, swap this for a
 * Redis/DB store that still only ever sees the same opaque fields.
 */
class MailboxStore(
    private val ttlMillis: Long = DEFAULT_TTL_MS,
    private val maxPerInbox: Int = MAX_PER_INBOX
) {
    private val inboxes = mutableMapOf<String, MutableList<RelayMessage>>()
    @Synchronized fun add(message: RelayMessage) {
        val inbox = inboxes.getOrPut(message.toDeviceId) { mutableListOf() }
        inbox.add(message)
        if (inbox.size > maxPerInbox) {
            inbox.removeAt(0)
        }
    }

    @Synchronized fun take(toDeviceId: String): List<RelayMessage> {
        val now = System.currentTimeMillis()
        val inbox = inboxes[toDeviceId] ?: return emptyList()
        // Destructive read: drain the whole fresh inbox and clear it immediately,
        // so each message is delivered at most once (at-most-once semantics).
        val fresh = inbox.filter { now - it.createdAtEpochMs <= ttlMillis }
        inboxes[toDeviceId] = mutableListOf()
        return fresh
    }

    @Synchronized fun remove(id: String, toDeviceId: String) {
        inboxes[toDeviceId]?.removeAll { it.id == id }
    }

    companion object {
        const val DEFAULT_TTL_MS = 24L * 60 * 60 * 1000 // 24 hours
        const val MAX_PER_INBOX = 200
    }
}

fun Application.module() {
    val store = MailboxStore()

    install(ContentNegotiation) {
        json(Json {
            prettyPrint = true
            ignoreUnknownKeys = true
        })
    }

    install(CallLogging) {
        filter { call -> !call.request.uri.contains("/health") }
        // IMPORTANT: never log request/response bodies. The whole point of
        // this server is that it must not touch ciphertext content.
    }

    install(StatusPages) {
        exception<Throwable> { call, cause ->
            call.application.log.warn("Unhandled error", cause)
            call.respond(HttpStatusCode.InternalServerError, mapOf("error" to "internal_error"))
        }
    }

    install(RateLimit) {
        register(RateLimitName("relay")) {
            rateLimiter(limit = 60, refillPeriod = 60.seconds)
            requestKey { call -> call.request.local.remoteHost }
        }
    }

    routing {
        get("/health") {
            call.respond(mapOf("status" to "ok", "service" to "tasp-relay", "version" to "0.1.0"))
        }

        // Drop a ciphertext message into a recipient's inbox.
        post("/relay/advertise") {
            val req = call.receive<AdvertiseRequest>()
            if (req.toDeviceId.isBlank() || req.fromDeviceId.isBlank()) {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to "missing_device_id"))
                return@post
            }
            // Could be either a pure advertisement (no payload yet) or a full
            // payload envelope. We only route what we're given; we never
            // inspect the ciphertext.
            val payload = req.payload
            val msg = RelayMessage(
                id = java.util.UUID.randomUUID().toString(),
                fromDeviceId = req.fromDeviceId,
                toDeviceId = req.toDeviceId,
                contentType = payload?.contentType ?: "advertisement",
                ciphertextB64 = payload?.ciphertextB64 ?: "",
                createdAtEpochMs = System.currentTimeMillis(),
                advertisementJson = req.advertisement
            )
            store.add(msg)
            call.respond(mapOf("ok" to true, "messageId" to msg.id))
        }

        // Poll the inbox for this device (destructive read — messages are
        // delivered at most once).
        get("/relay/inbox/{deviceId}") {
            val deviceId = call.parameters["deviceId"] ?: return@get call.respond(
                HttpStatusCode.BadRequest, mapOf("error" to "missing_device_id")
            )
            val messages = withContext(Dispatchers.IO) { store.take(deviceId) }
            call.respond(InboxResponse(messages))
        }

        // Acknowledge (delete) a specific message.
        post("/relay/ack") {
            val body = call.receive<Map<String, String>>()
            val id = body["messageId"] ?: return@post call.respond(
                HttpStatusCode.BadRequest, mapOf("error" to "missing_message_id")
            )
            val toDeviceId = body["toDeviceId"] ?: return@post call.respond(
                HttpStatusCode.BadRequest, mapOf("error" to "missing_device_id")
            )
            store.remove(id, toDeviceId)
            call.respond(mapOf("ok" to true))
        }
    }
}

fun main() {
    val port = System.getenv("PORT")?.toIntOrNull() ?: 8080
    embeddedServer(Netty, port = port, host = "0.0.0.0", module = Application::module)
        .start(wait = true)
}
