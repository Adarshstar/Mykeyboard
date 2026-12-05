package com.tasp.keyboard.transport

import com.tasp.keyboard.protocol.ClipAdvertisement

interface ClipTransport {
    fun start()
    fun stop()

    fun advertise(advertisement: ClipAdvertisement)

    fun fetchPayload(fromDeviceId: String, contentType: String, onResult: (ByteArray?) -> Unit)

    fun setListener(listener: TransportListener)

    interface TransportListener {
        fun onAdvertisementReceived(advertisement: ClipAdvertisement)
    }
}

fun fetchPayloadRequestLine(deviceId: String, contentType: String) = "FETCH_PAYLOAD $deviceId $contentType"

fun parseFetchPayloadRequest(line: String): Pair<String, String>? {
    if (!line.startsWith("FETCH_PAYLOAD")) return null
    val parts = line.substringAfter("FETCH_PAYLOAD").trim().split(" ")
    return parts.getOrElse(0) { "" } to parts.getOrElse(1) { "text" }
}
