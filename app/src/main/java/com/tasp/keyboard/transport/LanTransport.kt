package com.tasp.keyboard.transport

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.util.Log
import com.tasp.keyboard.protocol.ClipAdvertisement
import com.tasp.keyboard.protocol.ClipPayload
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap

class LanTransport(
    private val context: Context,
    private val deviceId: String
) : ClipTransport {

    private val nsdManager = context.getSystemService(Context.NSD_SERVICE) as NsdManager
    private var registrationListener: NsdManager.RegistrationListener? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null
    private var serverSocket: ServerSocket? = null
    private var listener: ClipTransport.TransportListener? = null

    private val knownPeers = ConcurrentHashMap<String, Pair<String, Int>>()

    @Volatile private var latestAdvertisement: ClipAdvertisement? = null
    @Volatile private var latestPayloadProvider: ((String, String) -> ClipPayload?)? = null

    override fun setListener(listener: ClipTransport.TransportListener) {
        this.listener = listener
    }

    fun setPayloadProvider(provider: (String, String) -> ClipPayload?) {
        latestPayloadProvider = provider
    }

    override fun start() {
        startServer()
        startDiscovery()
    }

    override fun stop() {
        registrationListener?.let { runCatching { nsdManager.unregisterService(it) } }
        discoveryListener?.let { runCatching { nsdManager.stopServiceDiscovery(it) } }
        serverSocket?.close()
    }

    override fun advertise(advertisement: ClipAdvertisement) {
        latestAdvertisement = advertisement
        val bytes = advertisement.toJson().toByteArray(StandardCharsets.UTF_8)
        knownPeers.values.forEach { (host, port) ->
            CoroutineScope(Dispatchers.IO).launch {
                runCatching {
                    Socket(host, port).use { socket ->
                        PrintWriter(socket.getOutputStream(), true).println("ADVERTISEMENT ${advertisement.toJson()}")
                        socket.soTimeout = 3000
                    }
                }
            }
        }
    }

    override fun fetchPayload(fromDeviceId: String, contentType: String, onResult: (ByteArray?) -> Unit) {
        // knownPeers is keyed by peerId from NSD service name, which should match advertisement deviceId
        // If direct lookup fails, try finding by matching deviceId in known values
        val entry = knownPeers[fromDeviceId] ?: knownPeers.entries.firstOrNull { it.value.first == fromDeviceId }?.value
        val (host, port) = entry ?: return onResult(null)
        CoroutineScope(Dispatchers.IO).launch {
            val result = runCatching {
                Socket(host, port).use { socket ->
                    PrintWriter(socket.getOutputStream(), true).println(fetchPayloadRequestLine(deviceId, contentType))
                    val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
                    reader.readLine()
                }
            }.getOrNull()
            onResult(result?.toByteArray(StandardCharsets.UTF_8))
        }
    }

    private fun startServer() {
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val socket = ServerSocket(0)
                serverSocket = socket
                registerService(socket.localPort)
                while (!socket.isClosed) {
                    val client = socket.accept()
                    handleClient(client)
                }
            }.onFailure { Log.w(TAG, "server loop ended", it) }
        }
    }

    private fun handleClient(socket: Socket) {
        CoroutineScope(Dispatchers.IO).launch {
            socket.use {
                val reader = BufferedReader(InputStreamReader(it.getInputStream()))
                val writer = PrintWriter(it.getOutputStream(), true)
                val request = reader.readLine() ?: return@launch
                when {
                    request.startsWith("ADVERTISEMENT ") -> {
                        val json = request.substringAfter("ADVERTISEMENT ")
                        runCatching {
                            val advertisement = ClipAdvertisement.fromJson(json)
                            // Track the peer so we can fetch payloads from them directly
                            knownPeers[advertisement.deviceId] = it.inetAddress.hostAddress to it.port
                            listener?.onAdvertisementReceived(advertisement)
                        }
                    }
                    else -> {
                        val parsed = request.let { parseFetchPayloadRequest(it) }
                        if (parsed != null) {
                            val (requesterId, contentType) = parsed
                            val payload = latestPayloadProvider?.invoke(requesterId, contentType)
                            writer.println(payload?.toJson() ?: "")
                        }
                    }
                }
            }
        }
    }

    private fun registerService(port: Int) {
        val serviceInfo = NsdServiceInfo().apply {
            serviceName = "tasp-clip-$deviceId"
            serviceType = SERVICE_TYPE
            setPort(port)
        }
        registrationListener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(info: NsdServiceInfo) {}
            override fun onRegistrationFailed(info: NsdServiceInfo, errorCode: Int) {
                Log.w(TAG, "NSD registration failed: $errorCode")
            }
            override fun onServiceUnregistered(info: NsdServiceInfo) {}
            override fun onUnregistrationFailed(info: NsdServiceInfo, errorCode: Int) {}
        }
        nsdManager.registerService(serviceInfo, NsdManager.PROTOCOL_DNS_SD, registrationListener)
    }

    private fun startDiscovery() {
        discoveryListener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(serviceType: String) {}
            override fun onServiceFound(service: NsdServiceInfo) {
                if (service.serviceName.startsWith("tasp-clip-") && !service.serviceName.endsWith(deviceId)) {
                    resolveService(service)
                }
            }
            override fun onServiceLost(service: NsdServiceInfo) {
                knownPeers.remove(peerIdFromServiceName(service.serviceName))
            }
            override fun onDiscoveryStopped(serviceType: String) {}
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                Log.w(TAG, "NSD discovery start failed: $errorCode")
            }
            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
        }
        nsdManager.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, discoveryListener)
    }

    private fun resolveService(service: NsdServiceInfo) {
        nsdManager.resolveService(service, object : NsdManager.ResolveListener {
            override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {}
            override fun onServiceResolved(info: NsdServiceInfo) {
                val peerId = peerIdFromServiceName(info.serviceName)
                knownPeers[peerId] = info.host.hostAddress!! to info.port
            }
        })
    }

    private fun peerIdFromServiceName(serviceName: String) = serviceName.removePrefix("tasp-clip-")

    companion object {
        private const val TAG = "LanTransport"
        private const val SERVICE_TYPE = "_tasp-clip._tcp."
    }
}
