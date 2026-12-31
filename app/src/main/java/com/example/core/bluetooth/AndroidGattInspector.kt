package com.example.core.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.os.Build
import android.util.Log
import com.example.core.common.StandardBleUuids
import com.example.core.common.VerlynFormatters
import com.example.core.permissions.VerlynPermissions
import com.example.domain.model.ConnectionState
import com.example.domain.model.GattCharacteristicInfo
import com.example.domain.model.GattServiceInfo
import com.example.domain.model.GattSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.ArrayDeque
import java.util.Locale
import java.util.UUID

interface GattInspector {
    val state: StateFlow<GattSnapshot>
    fun connect(address: String)
    fun disconnect()
    fun readCharacteristic(serviceUuid: String, charUuid: String)
    fun toggleNotification(serviceUuid: String, charUuid: String, enable: Boolean)
    fun requestRssi()
    fun onLog(listener: (serviceUuid: String, charUuid: String, operation: String, hex: String, utf8: String) -> Unit)
    fun onBatteryRead(listener: (percent: Int, address: String) -> Unit)
}

/**
 * Single-connection-locked BLE GATT Explorer (Read-Only Research Mode).
 * Blocks arbitrary/undocumented writes to protect headphone firmware.
 */
class AndroidGattInspector(
    private val context: Context,
    private val scope: CoroutineScope,
) : GattInspector {

    private val tag = "VerlynGatt"
    private val manager = context.getSystemService(BluetoothManager::class.java)
    private val _state = MutableStateFlow(GattSnapshot())
    override val state: StateFlow<GattSnapshot> = _state.asStateFlow()

    private var activeGatt: BluetoothGatt? = null
    private var timeoutJob: Job? = null
    private val autoReadQueue = ArrayDeque<Pair<String, String>>()
    private var logListener: ((String, String, String, String, String) -> Unit)? = null
    private var batteryListener: ((Int, String) -> Unit)? = null

    override fun onLog(listener: (String, String, String, String, String) -> Unit) {
        logListener = listener
    }

    override fun onBatteryRead(listener: (Int, String) -> Unit) {
        batteryListener = listener
    }

    @SuppressLint("MissingPermission")
    override fun connect(address: String) {
        if (!VerlynPermissions.hasBluetoothConnect(context)) {
            _state.update { it.copy(lastError = "Bluetooth Connect permission required") }
            return
        }
        val adapter = manager?.adapter ?: run {
            _state.update { it.copy(lastError = "Bluetooth adapter unavailable") }
            return
        }
        disconnect()
        _state.update {
            it.copy(
                state = ConnectionState.CONNECTING,
                connectedAddress = address,
                services = emptyList(),
                lastError = null,
                isBusy = true,
            )
        }
        val normalizedAddr = CompanionDeviceHub.normalizeMacUppercase(address)
        val device = runCatching { adapter.getRemoteDevice(normalizedAddr) }.getOrNull() ?: run {
            _state.update { it.copy(state = ConnectionState.DISCONNECTED, isBusy = false, lastError = "Invalid device address") }
            return
        }
        timeoutJob?.cancel()
        timeoutJob = scope.launch(Dispatchers.Main) {
            delay(12_000L)
            if (_state.value.state == ConnectionState.CONNECTING) {
                logListener?.invoke("-", "-", "ERROR", "TIMEOUT", "GATT connection timed out after 12s")
                disconnect()
                _state.update { it.copy(lastError = "GATT connection timed out after 12s") }
            }
        }
        activeGatt = runCatching {
            device.connectGatt(context, false, gattCallback, android.bluetooth.BluetoothDevice.TRANSPORT_LE)
        }.onFailure { e ->
            Log.w(tag, "connectGatt failed", e)
            timeoutJob?.cancel()
            _state.update { it.copy(state = ConnectionState.DISCONNECTED, isBusy = false, lastError = e.message) }
        }.getOrNull()
    }

    @SuppressLint("MissingPermission")
    override fun disconnect() {
        timeoutJob?.cancel()
        timeoutJob = null
        val gatt = activeGatt
        activeGatt = null
        if (gatt != null) {
            runCatching {
                gatt.disconnect()
                gatt.close()
            }
        }
        _state.update {
            it.copy(
                state = ConnectionState.DISCONNECTED,
                isBusy = false,
            )
        }
    }

    @SuppressLint("MissingPermission")
    override fun readCharacteristic(serviceUuid: String, charUuid: String) {
        val gatt = activeGatt ?: return
        val char = gatt.getService(UUID.fromString(serviceUuid))?.getCharacteristic(UUID.fromString(charUuid)) ?: return
        val ok = runCatching { gatt.readCharacteristic(char) }.getOrDefault(false)
        if (!ok) {
            _state.update { it.copy(lastError = "Read rejected by Android GATT stack") }
        }
    }

    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    override fun toggleNotification(serviceUuid: String, charUuid: String, enable: Boolean) {
        val gatt = activeGatt ?: return
        val char = gatt.getService(UUID.fromString(serviceUuid))?.getCharacteristic(UUID.fromString(charUuid)) ?: return
        val setLocal = runCatching { gatt.setCharacteristicNotification(char, enable) }.getOrDefault(false)
        val cccd = char.getDescriptor(UUID.fromString(StandardBleUuids.CCCD_DESCRIPTOR))
        if (setLocal && cccd != null) {
            val value = if (enable) BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE else BluetoothGattDescriptor.DISABLE_NOTIFICATION_VALUE
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                gatt.writeDescriptor(cccd, value)
            } else {
                cccd.value = value
                gatt.writeDescriptor(cccd)
            }
        }
        _state.update { snapshot ->
            snapshot.copy(
                services = snapshot.services.map { svc ->
                    if (svc.uuid != serviceUuid) svc else svc.copy(
                        characteristics = svc.characteristics.map { ch ->
                            if (ch.uuid != charUuid) ch else ch.copy(isSubscribed = enable && setLocal)
                        },
                    )
                },
            )
        }
        logListener?.invoke(serviceUuid, charUuid, "NOTIFY", if (enable) "SUB ON" else "SUB OFF", "CCCD update")
    }

    @SuppressLint("MissingPermission")
    override fun requestRssi() {
        runCatching { activeGatt?.readRemoteRssi() }
    }

    private val gattCallback = object : BluetoothGattCallback() {
        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            timeoutJob?.cancel()
            if (status != BluetoothGatt.GATT_SUCCESS && newState != BluetoothProfile.STATE_DISCONNECTED) {
                logListener?.invoke("-", "-", "ERROR", "STATUS=$status", "GATT connection error")
                _state.update {
                    it.copy(state = ConnectionState.DISCONNECTED, isBusy = false, lastError = "GATT status error $status")
                }
                return
            }
            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> {
                    _state.update { it.copy(state = ConnectionState.CONNECTED, isBusy = true, lastError = null) }
                    logListener?.invoke("-", "-", "DISCOVER", "CONNECTED", "Starting service discovery")
                    runCatching { gatt.requestMtu(247) }
                    runCatching { gatt.readRemoteRssi() }
                    runCatching { gatt.discoverServices() }
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    _state.update { it.copy(state = ConnectionState.DISCONNECTED, isBusy = false) }
                    logListener?.invoke("-", "-", "DISCOVER", "DISCONNECTED", "GATT closed")
                }
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                _state.update { it.copy(isBusy = false, lastError = "Service discovery failed ($status)") }
                return
            }
            val parsed = gatt.services.map { svc ->
                val svcUuid = svc.uuid.toString()
                GattServiceInfo(
                    uuid = svcUuid,
                    name = StandardBleUuids.lookupName(svcUuid),
                    isPrimary = svc.type == android.bluetooth.BluetoothGattService.SERVICE_TYPE_PRIMARY,
                    characteristics = svc.characteristics.map { ch ->
                        val chUuid = ch.uuid.toString()
                        val props = ch.properties
                        val propLabels = buildList {
                            if (props and BluetoothGattCharacteristic.PROPERTY_READ != 0) add("READ")
                            if (props and BluetoothGattCharacteristic.PROPERTY_WRITE != 0) add("WRITE")
                            if (props and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE != 0) add("WRITE_NR")
                            if (props and BluetoothGattCharacteristic.PROPERTY_NOTIFY != 0) add("NOTIFY")
                            if (props and BluetoothGattCharacteristic.PROPERTY_INDICATE != 0) add("INDICATE")
                        }
                        GattCharacteristicInfo(
                            serviceUuid = svcUuid,
                            uuid = chUuid,
                            name = StandardBleUuids.lookupName(chUuid),
                            properties = propLabels,
                            isReadable = props and BluetoothGattCharacteristic.PROPERTY_READ != 0,
                            isWritable = (props and BluetoothGattCharacteristic.PROPERTY_WRITE != 0) ||
                                (props and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE != 0),
                            isNotifiable = (props and BluetoothGattCharacteristic.PROPERTY_NOTIFY != 0) ||
                                (props and BluetoothGattCharacteristic.PROPERTY_INDICATE != 0),
                            descriptors = ch.descriptors.map { StandardBleUuids.lookupName(it.uuid.toString()) },
                            isReadSafe = StandardBleUuids.isStandardReadSafe(chUuid),
                        )
                    },
                )
            }
            _state.update { it.copy(services = parsed, isBusy = false) }
            logListener?.invoke("-", "-", "DISCOVER", "${parsed.size} SVC", "Discovered ${parsed.sumOf { it.characteristics.size }} characteristics")

            // Queue safe standard read-only queries for BAS (0x180F) & DIS (0x180A)
            autoReadQueue.clear()
            listOf(
                StandardBleUuids.BATTERY_SERVICE to StandardBleUuids.BATTERY_LEVEL_CHAR,
                "0000180a-0000-1000-8000-00805f9b34fb" to "00002a29-0000-1000-8000-00805f9b34fb",
                "0000180a-0000-1000-8000-00805f9b34fb" to "00002a24-0000-1000-8000-00805f9b34fb",
                "0000180a-0000-1000-8000-00805f9b34fb" to "00002a26-0000-1000-8000-00805f9b34fb",
                "0000180a-0000-1000-8000-00805f9b34fb" to "00002a27-0000-1000-8000-00805f9b34fb",
            ).forEach { (sUuid, cUuid) ->
                val svc = gatt.getService(UUID.fromString(sUuid))
                val ch = svc?.getCharacteristic(UUID.fromString(cUuid))
                if (ch != null && (ch.properties and BluetoothGattCharacteristic.PROPERTY_READ != 0)) {
                    autoReadQueue.addLast(sUuid to cUuid)
                }
            }
            drainNextAutoRead(gatt)
        }

        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
            status: Int,
        ) {
            handleCharData(characteristic, value, "READ", status)
        }

        @Deprecated("Legacy API < 33")
        @Suppress("DEPRECATION")
        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int,
        ) {
            handleCharData(characteristic, characteristic.value ?: ByteArray(0), "READ", status)
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
        ) {
            handleCharData(characteristic, value, "NOTIFY", BluetoothGatt.GATT_SUCCESS)
        }

        override fun onMtuChanged(gatt: BluetoothGatt, mtu: Int, status: Int) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                _state.update { it.copy(mtuBytes = mtu) }
                logListener?.invoke("-", "-", "MTU", "$mtu B", "Negotiated ATT MTU")
            }
        }

        override fun onReadRemoteRssi(gatt: BluetoothGatt, rssi: Int, status: Int) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                _state.update { it.copy(rssiDbm = rssi) }
                logListener?.invoke("-", "-", "RSSI", "$rssi dBm", "Link signal strength")
            }
        }
    }

    private fun handleCharData(
        characteristic: BluetoothGattCharacteristic,
        value: ByteArray,
        operation: String,
        status: Int,
    ) {
        val chUuid = characteristic.uuid.toString()
        val svcUuid = characteristic.service?.uuid?.toString().orEmpty()
        if (status != BluetoothGatt.GATT_SUCCESS) {
            logListener?.invoke(svcUuid, chUuid, "ERROR", "STATUS=$status", "$operation failed")
            return
        }
        val hex = VerlynFormatters.toHexString(value)
        val utf8 = VerlynFormatters.toPrintableUtf8(value)
        logListener?.invoke(svcUuid, chUuid, operation, hex, utf8)

        _state.update { snapshot ->
            snapshot.copy(
                services = snapshot.services.map { svc ->
                    if (!svc.uuid.equals(svcUuid, true)) svc else svc.copy(
                        characteristics = svc.characteristics.map { ch ->
                            if (!ch.uuid.equals(chUuid, true)) ch else ch.copy(
                                lastValueHex = hex,
                                lastValueUtf8 = utf8,
                            )
                        },
                    )
                },
            )
        }

        if (chUuid.equals(StandardBleUuids.BATTERY_LEVEL_CHAR, true) && value.isNotEmpty()) {
            val pct = value[0].toInt() and 0xFF
            if (pct in 0..100) {
                batteryListener?.invoke(pct, _state.value.connectedAddress.orEmpty())
            }
        }
        val cleanText = utf8.trim().takeIf { it.isNotEmpty() && !it.all { ch -> ch == '.' } }
        if (cleanText != null) {
            _state.update { snap ->
                val info = snap.deviceInfo
                val nextInfo = when (chUuid.lowercase(Locale.ROOT)) {
                    "00002a29-0000-1000-8000-00805f9b34fb" -> info.copy(manufacturer = cleanText)
                    "00002a24-0000-1000-8000-00805f9b34fb" -> info.copy(modelNumber = cleanText)
                    "00002a26-0000-1000-8000-00805f9b34fb" -> info.copy(firmwareRevision = cleanText)
                    "00002a27-0000-1000-8000-00805f9b34fb" -> info.copy(hardwareRevision = cleanText)
                    else -> info
                }
                snap.copy(deviceInfo = nextInfo)
            }
        }
        if (operation == "READ") {
            activeGatt?.let { drainNextAutoRead(it) }
        }
    }

    @SuppressLint("MissingPermission")
    private fun drainNextAutoRead(gatt: BluetoothGatt) {
        if (!VerlynPermissions.hasBluetoothConnect(context)) return
        val next = autoReadQueue.pollFirst() ?: return
        val ch = gatt.getService(UUID.fromString(next.first))?.getCharacteristic(UUID.fromString(next.second))
        if (ch != null) {
            val started = runCatching { gatt.readCharacteristic(ch) }.getOrDefault(false)
            if (!started) drainNextAutoRead(gatt)
        } else {
            drainNextAutoRead(gatt)
        }
    }
}
