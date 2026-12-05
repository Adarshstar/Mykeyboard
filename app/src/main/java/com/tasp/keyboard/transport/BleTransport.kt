package com.tasp.keyboard.transport

import android.bluetooth.*
import android.bluetooth.le.*
import android.content.Context
import android.os.ParcelUuid
import android.util.Log
import com.tasp.keyboard.protocol.ClipAdvertisement
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class BleTransport(private val context: Context) : ClipTransport {

    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val adapter: BluetoothAdapter? get() = bluetoothManager.adapter

    private var gattServer: BluetoothGattServer? = null
    private var advertiser: BluetoothLeAdvertiser? = null
    private var scanner: BluetoothLeScanner? = null
    private var listener: ClipTransport.TransportListener? = null

    private var latestAdvertisementCharacteristic: BluetoothGattCharacteristic? = null

    private val connectedServerDevices = ConcurrentHashMap.newKeySet<BluetoothDevice>()

    private val clientConnectionsInProgress = ConcurrentHashMap.newKeySet<String>()

    override fun setListener(listener: ClipTransport.TransportListener) {
        this.listener = listener
    }

    override fun start() {
        val bt = adapter ?: return
        if (!bt.isEnabled) return

        startGattServer()
        startAdvertising()
        startScanning()
    }

    override fun stop() {
        try {
            advertiser?.stopAdvertising(advertiseCallback)
            scanner?.stopScan(scanCallback)
            gattServer?.close()
        } catch (e: SecurityException) {
            Log.w(TAG, "stop() missing permission, ignoring", e)
        }
        connectedServerDevices.clear()
        clientConnectionsInProgress.clear()
    }

    override fun advertise(advertisement: ClipAdvertisement) {
        val characteristic = latestAdvertisementCharacteristic ?: return
        val bytes = advertisement.toJson().toByteArray(StandardCharsets.UTF_8)
        characteristic.value = bytes

        if (connectedServerDevices.isEmpty()) return

        try {
            connectedServerDevices.forEach { device ->
                gattServer?.notifyCharacteristicChanged(device, characteristic, false)
            }
        } catch (e: SecurityException) {
            Log.w(TAG, "advertise() missing permission", e)
        }
    }

    override fun fetchPayload(fromDeviceId: String, contentType: String, onResult: (ByteArray?) -> Unit) {
        val device = connectedServerDevices.firstOrNull { it.address == fromDeviceId }
        if (device == null) {
            // Not connected — try to connect and read
            connectAndRead(fromDeviceId, contentType, onResult)
            return
        }
        readCharacteristic(device, contentType, onResult)
    }

    private fun connectAndRead(address: String, contentType: String, onResult: (ByteArray?) -> Unit) {
        try {
            val device = adapter?.getRemoteDevice(address) ?: return onResult(null)
            device.connectGatt(context, false, object : BluetoothGattCallback() {
                override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
                    if (newState == BluetoothProfile.STATE_CONNECTED) {
                        connectedServerDevices.add(device)
                        gatt.discoverServices()
                    } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                        connectedServerDevices.remove(device)
                        gatt.close()
                        onResult(null)
                    }
                }
                override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
                    val char = gatt.getService(SERVICE_UUID)?.getCharacteristic(CHARACTERISTIC_UUID)
                    if (char != null) {
                        gatt.readCharacteristic(char)
                    } else {
                        gatt.disconnect()
                        onResult(null)
                    }
                }
                override fun onCharacteristicRead(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic, status: Int) {
                    gatt.disconnect()
                    if (status == BluetoothGatt.GATT_SUCCESS) {
                        onResult(characteristic.value)
                    } else {
                        onResult(null)
                    }
                }
            })
        } catch (e: SecurityException) {
            Log.w(TAG, "connectAndRead() missing permission", e)
            onResult(null)
        }
    }

    private fun readCharacteristic(device: BluetoothDevice, contentType: String, onResult: (ByteArray?) -> Unit) {
        // Find existing GATT connection for this device
        // For simplicity, connect fresh each time (GATT client connections are lightweight)
        connectAndRead(device.address, contentType, onResult)
    }

    private fun startGattServer() {
        try {
            gattServer = bluetoothManager.openGattServer(context, gattServerCallback)
            val service = BluetoothGattService(SERVICE_UUID, BluetoothGattService.SERVICE_TYPE_PRIMARY)
            val characteristic = BluetoothGattCharacteristic(
                CHARACTERISTIC_UUID,
                BluetoothGattCharacteristic.PROPERTY_READ or BluetoothGattCharacteristic.PROPERTY_NOTIFY,
                BluetoothGattCharacteristic.PERMISSION_READ
            )
            characteristic.addDescriptor(
                BluetoothGattDescriptor(
                    CLIENT_CONFIG_DESCRIPTOR_UUID,
                    BluetoothGattDescriptor.PERMISSION_READ or BluetoothGattDescriptor.PERMISSION_WRITE
                )
            )
            service.addCharacteristic(characteristic)
            gattServer?.addService(service)
            latestAdvertisementCharacteristic = characteristic
        } catch (e: SecurityException) {
            Log.w(TAG, "startGattServer() missing permission", e)
        }
    }

    private fun startAdvertising() {
        advertiser = adapter?.bluetoothLeAdvertiser
        val settings = AdvertiseSettings.Builder()
            .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
            .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_MEDIUM)
            .setConnectable(true)
            .build()
        val data = AdvertiseData.Builder()
            .addServiceUuid(ParcelUuid(SERVICE_UUID))
            .setIncludeDeviceName(false)
            .build()
        try {
            advertiser?.startAdvertising(settings, data, advertiseCallback)
        } catch (e: SecurityException) {
            Log.w(TAG, "startAdvertising() missing permission", e)
        }
    }

    private fun startScanning() {
        scanner = adapter?.bluetoothLeScanner
        val filter = ScanFilter.Builder().setServiceUuid(ParcelUuid(SERVICE_UUID)).build()
        val settings = ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build()
        try {
            scanner?.startScan(listOf(filter), settings, scanCallback)
        } catch (e: SecurityException) {
            Log.w(TAG, "startScanning() missing permission", e)
        }
    }

    private val advertiseCallback = object : AdvertiseCallback() {
        override fun onStartFailure(errorCode: Int) {
            Log.w(TAG, "Advertise failed: $errorCode")
        }
    }

    private val gattServerCallback = object : BluetoothGattServerCallback() {
        override fun onConnectionStateChange(device: BluetoothDevice, status: Int, newState: Int) {
            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> connectedServerDevices.add(device)
                BluetoothProfile.STATE_DISCONNECTED -> connectedServerDevices.remove(device)
            }
        }

        override fun onCharacteristicReadRequest(
            device: BluetoothDevice,
            requestId: Int,
            offset: Int,
            characteristic: BluetoothGattCharacteristic
        ) {
            try {
                gattServer?.sendResponse(
                    device, requestId, BluetoothGatt.GATT_SUCCESS, offset, characteristic.value
                )
            } catch (e: SecurityException) {
                Log.w(TAG, "onCharacteristicReadRequest missing permission", e)
            }
        }
    }

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val address = result.device.address

            if (!clientConnectionsInProgress.add(address)) return

            try {
                result.device.connectGatt(context, false, object : BluetoothGattCallback() {
                    override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
                        if (newState == BluetoothProfile.STATE_CONNECTED) {
                            gatt.discoverServices()
                        } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                            clientConnectionsInProgress.remove(address)
                            gatt.close()
                        }
                    }

                    override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
                        val char = gatt.getService(SERVICE_UUID)?.getCharacteristic(CHARACTERISTIC_UUID)
                        if (char != null) gatt.readCharacteristic(char) else gatt.disconnect()
                    }

                    override fun onCharacteristicRead(
                        gatt: BluetoothGatt,
                        characteristic: BluetoothGattCharacteristic,
                        status: Int
                    ) {
                        if (status == BluetoothGatt.GATT_SUCCESS) {
                            runCatching {
                                val json = String(characteristic.value, StandardCharsets.UTF_8)
                                listener?.onAdvertisementReceived(ClipAdvertisement.fromJson(json))
                            }
                        }
                        gatt.disconnect()
                    }
                })
            } catch (e: SecurityException) {
                clientConnectionsInProgress.remove(address)
                Log.w(TAG, "connectGatt() missing permission", e)
            }
        }
    }

    companion object {
        private const val TAG = "BleTransport"
        val SERVICE_UUID: UUID = UUID.fromString("7a1b0001-0000-1000-8000-00805f9b34fb")
        val CHARACTERISTIC_UUID: UUID = UUID.fromString("7a1b0002-0000-1000-8000-00805f9b34fb")
        val CLIENT_CONFIG_DESCRIPTOR_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
    }
}
