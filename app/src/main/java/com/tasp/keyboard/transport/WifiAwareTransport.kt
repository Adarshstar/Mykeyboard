package com.tasp.keyboard.transport

import android.content.Context
import android.content.pm.PackageManager
import android.annotation.SuppressLint
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.aware.AttachCallback
import android.net.wifi.aware.DiscoverySession
import android.net.wifi.aware.DiscoverySessionCallback
import android.net.wifi.aware.PeerHandle
import android.net.wifi.aware.PublishConfig
import android.net.wifi.aware.PublishDiscoverySession
import android.net.wifi.aware.SubscribeConfig
import android.net.wifi.aware.SubscribeDiscoverySession
import android.net.wifi.aware.WifiAwareManager
import android.net.wifi.aware.WifiAwareNetworkSpecifier
import android.net.wifi.aware.WifiAwareSession
import android.os.Build
import android.util.Log
import com.tasp.keyboard.protocol.ClipAdvertisement
import com.tasp.keyboard.protocol.ClipPayload
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.SocketException
import java.nio.charset.StandardCharsets
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap

class WifiAwareTransport(private val context: Context, private val localDeviceId: String) : ClipTransport {

    private data class Peer(val handle: PeerHandle, val viaPublish: Boolean, val port: Int, val inetAddress: InetAddress? = null)

    private val isSupported: Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_WIFI_AWARE)

    private val awareManager: WifiAwareManager? =
        if (isSupported) context.getSystemService(Context.WIFI_AWARE_SERVICE) as? WifiAwareManager else null
    private val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private var session: WifiAwareSession? = null
    private var publishSession: PublishDiscoverySession? = null
    private var subscribeSession: SubscribeDiscoverySession? = null
    private var listener: ClipTransport.TransportListener? = null
    private var serverSocket: ServerSocket? = null

    private val peers = ConcurrentHashMap<String, Peer>()

    @Volatile private var latestAdvertisement: ClipAdvertisement? = null
    private var payloadProvider: ((String, String) -> ClipPayload?)? = null

    /**
     * Wi-Fi Aware calls require NEARBY_WIFI_DEVICES (API 33+) or
     * ACCESS_FINE_LOCATION (API 29-32) at runtime. The user can revoke
     * either at any time, so every call site after attach must tolerate
     * SecurityException instead of crashing the transport.
     */
    private inline fun safeAware(block: () -> Unit) {
        try {
            block()
        } catch (e: SecurityException) {
            Log.w(TAG, "Wi-Fi Aware call blocked (permission revoked)", e)
        }
    }

    override fun setListener(listener: ClipTransport.TransportListener) {
        this.listener = listener
    }

    fun setPayloadProvider(provider: (String, String) -> ClipPayload?) {
        payloadProvider = provider
    }

    override fun start() {
        val manager = awareManager ?: return
        if (!manager.isAvailable) return

        val socket = runCatching { ServerSocket(0) }.getOrNull() ?: return
        serverSocket = socket
        startAcceptLoop(socket)

        try {
            manager.attach(object : AttachCallback() {
                override fun onAttached(session: WifiAwareSession) {
                    this@WifiAwareTransport.session = session
                    publish(session)
                    subscribe(session)
                }

                override fun onAttachFailed() {
                    Log.w(TAG, "Wi-Fi Aware attach failed — LanTransport remains the fallback")
                }
            }, null)
        } catch (e: SecurityException) {
            Log.w(TAG, "start() missing permission", e)
        }
    }

    override fun stop() {
        publishSession?.close()
        subscribeSession?.close()
        session?.close()
        serverSocket?.close()
        peers.clear()
    }

    @SuppressLint("MissingPermission")
    override fun advertise(advertisement: ClipAdvertisement) {
        latestAdvertisement = advertisement
        val bytes = wrapWithPort(advertisement.toJson())

        peers.values.forEach { peer ->
            val session = if (peer.viaPublish) publishSession else subscribeSession
            safeAware { session?.sendMessage(peer.handle, 0, bytes) }
        }
    }

    @SuppressLint("MissingPermission")
    override fun fetchPayload(fromDeviceId: String, contentType: String, onResult: (ByteArray?) -> Unit) {
        val peer = peers[fromDeviceId] ?: return onResult(null)
        val discoverySession: DiscoverySession = (if (peer.viaPublish) publishSession else subscribeSession)
            ?: return onResult(null)

        // WifiAwareNetworkSpecifier (the data-transfer path) is API 29+.
        // On API 26-28 the transport can still advertise/discover, but
        // payload fetch over Wi-Fi Aware is unavailable — degrade to null.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return onResult(null)

        val specifier = WifiAwareNetworkSpecifier.Builder(discoverySession, peer.handle).build()
        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI_AWARE)
            .setNetworkSpecifier(specifier)
            .build()

        lateinit var callback: ConnectivityManager.NetworkCallback
        callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                CoroutineScope(Dispatchers.IO).launch {
                    val result = runCatching {
                        val socket = Socket()
                        network.bindSocket(socket)
                        val targetAddr = peers[fromDeviceId]?.inetAddress
                            ?: throw SocketException("no peer IP for $fromDeviceId")
                        socket.connect(InetSocketAddress(targetAddr, peer.port), 3000)
                        socket.use {
                            PrintWriter(it.getOutputStream(), true).println(fetchPayloadRequestLine(localDeviceId, contentType))
                            BufferedReader(InputStreamReader(it.getInputStream())).readLine()
                        }
                    }.getOrNull()
                    onResult(result?.toByteArray(StandardCharsets.UTF_8))
                    connectivityManager.unregisterNetworkCallback(callback)
                }
            }

            override fun onUnavailable() {
                onResult(null)
            }
        }
        safeAware { connectivityManager.requestNetwork(request, callback) }
    }

    private fun startAcceptLoop(socket: ServerSocket) {
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                while (!socket.isClosed) {
                    val client = socket.accept()
                    handleClient(client)
                }
            }.onFailure { Log.w(TAG, "aware server loop ended", it) }
        }
    }

    private fun handleClient(socket: Socket) {
        CoroutineScope(Dispatchers.IO).launch {
            socket.use {
                val reader = BufferedReader(InputStreamReader(it.getInputStream()))
                val writer = PrintWriter(it.getOutputStream(), true)
                val request = reader.readLine()
                val parsed = request?.let { parseFetchPayloadRequest(it) }
                if (parsed != null) {
                    val (requesterId, contentType) = parsed
                    writer.println(payloadProvider?.invoke(requesterId, contentType)?.toJson() ?: "")
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun publish(session: WifiAwareSession) {
        val config = PublishConfig.Builder().setServiceName(SERVICE_NAME).build()
        safeAware {
        session.publish(config, object : DiscoverySessionCallback() {
            override fun onPublishStarted(discoverySession: PublishDiscoverySession) {
                publishSession = discoverySession
            }
            override fun onMessageReceived(peerHandle: PeerHandle, message: ByteArray) {
                handleIncoming(peerHandle, message, viaPublish = true)
            }
        }, null)
        }
    }

    @SuppressLint("MissingPermission")
    private fun subscribe(session: WifiAwareSession) {
        val config = SubscribeConfig.Builder().setServiceName(SERVICE_NAME).build()
        safeAware {
        session.subscribe(config, object : DiscoverySessionCallback() {
            override fun onSubscribeStarted(discoverySession: SubscribeDiscoverySession) {
                subscribeSession = discoverySession
            }
            override fun onServiceDiscovered(peerHandle: PeerHandle, serviceSpecificInfo: ByteArray?, matchFilter: MutableList<ByteArray>?) {

                latestAdvertisement?.let { ad ->
                    safeAware { subscribeSession?.sendMessage(peerHandle, 0, wrapWithPort(ad.toJson())) }
                }
            }
            override fun onMessageReceived(peerHandle: PeerHandle, message: ByteArray) {
                handleIncoming(peerHandle, message, viaPublish = false)
            }
        }, null)
        }
    }

    private fun handleIncoming(peerHandle: PeerHandle, message: ByteArray, viaPublish: Boolean) {
        runCatching {
            val (port, json) = parsePortPrefixed(String(message, StandardCharsets.UTF_8))
            val advertisement = ClipAdvertisement.fromJson(json)
            peers[advertisement.deviceId] = Peer(peerHandle, viaPublish, port)
            listener?.onAdvertisementReceived(advertisement)
        }
    }

    private fun wrapWithPort(json: String): ByteArray =
        "${serverSocket?.localPort ?: -1}|$json".toByteArray(StandardCharsets.UTF_8)

    private fun parsePortPrefixed(raw: String): Pair<Int, String> {
        val parts = raw.split("|", limit = 2)
        val port = parts[0].toIntOrNull() ?: -1
        return port to parts.getOrElse(1) { "" }
    }

    companion object {
        private const val TAG = "WifiAwareTransport"
        private const val SERVICE_NAME = "tasp.clip"
    }
}
