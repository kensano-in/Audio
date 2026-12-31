package com.example.core.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.core.permissions.VerlynPermissions
import com.example.domain.model.BatterySource
import com.example.domain.model.BluetoothSnapshot
import com.example.domain.model.ConnectionState
import com.example.domain.model.HeadphoneDevice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale

interface BluetoothEngine {
    val state: StateFlow<BluetoothSnapshot>
    fun startMonitoring()
    fun stopMonitoring()
    fun refresh()
    fun updateBatteryFromGatt(percent: Int, address: String)
    fun updateRssiAndMtu(rssi: Int?, mtu: Int?)
    fun onEventCallback(listener: (eventType: String, deviceName: String, address: String, detail: String) -> Unit)
}

/**
 * Real Android Bluetooth Classic / Profile state monitor.
 * Never fabricates battery %, RSSI, or connection state.
 */
class AndroidBluetoothEngine(private val context: Context) : BluetoothEngine {

    private val tag = "VerlynBt"
    private val bluetoothManager: BluetoothManager? = context.getSystemService(BluetoothManager::class.java)
    private val adapter: BluetoothAdapter? = bluetoothManager?.adapter

    private val _state = MutableStateFlow(BluetoothSnapshot())
    override val state: StateFlow<BluetoothSnapshot> = _state.asStateFlow()

    private var eventListener: ((String, String, String, String) -> Unit)? = null
    private var receiverRegistered = false
    private var a2dpProxy: BluetoothProfile? = null
    private var headsetProxy: BluetoothProfile? = null

    private val profileListener = object : BluetoothProfile.ServiceListener {
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
            when (profile) {
                BluetoothProfile.A2DP -> a2dpProxy = proxy
                BluetoothProfile.HEADSET -> headsetProxy = proxy
            }
            refresh()
        }

        override fun onServiceDisconnected(profile: Int) {
            when (profile) {
                BluetoothProfile.A2DP -> a2dpProxy = null
                BluetoothProfile.HEADSET -> headsetProxy = null
            }
            refresh()
        }
    }

    private val receiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(ctx: Context, intent: Intent) {
            when (intent.action) {
                BluetoothAdapter.ACTION_STATE_CHANGED -> refresh()
                BluetoothDevice.ACTION_ACL_CONNECTED -> {
                    val device = intent.parcelableDevice()
                    val name = safeDeviceName(device)
                    val addr = safeDeviceAddress(device)
                    eventListener?.invoke("CONNECTED", name, addr, "Bluetooth ACL link established")
                    refresh()
                }
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                    val device = intent.parcelableDevice()
                    val name = safeDeviceName(device)
                    val addr = safeDeviceAddress(device)
                    eventListener?.invoke("DISCONNECTED", name, addr, "Bluetooth ACL link closed")
                    _state.update {
                        it.copy(
                            batteryPercent = null,
                            batteryIsCharging = null,
                            batterySource = BatterySource.NONE,
                            rssiDbm = null,
                            mtuBytes = null,
                        )
                    }
                    refresh()
                }
                "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED" -> {
                    val level = intent.getIntExtra("android.bluetooth.device.extra.BATTERY_LEVEL", -1)
                    if (level in 0..100) {
                        val device = intent.parcelableDevice()
                        _state.update {
                            it.copy(
                                batteryPercent = level,
                                batterySource = BatterySource.SYSTEM_ACTION,
                                batteryUpdatedAt = System.currentTimeMillis(),
                            )
                        }
                        eventListener?.invoke(
                            "BATTERY",
                            safeDeviceName(device),
                            safeDeviceAddress(device),
                            "System reported $level%",
                        )
                    }
                }
            }
        }
    }

    override fun onEventCallback(listener: (String, String, String, String) -> Unit) {
        eventListener = listener
    }

    override fun startMonitoring() {
        if (!receiverRegistered) {
            val filter = IntentFilter().apply {
                addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
                addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
                addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
                addAction("android.bluetooth.device.action.BATTERY_LEVEL_CHANGED")
            }
            ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
            receiverRegistered = true
        }
        runCatching {
            adapter?.getProfileProxy(context, profileListener, BluetoothProfile.A2DP)
            adapter?.getProfileProxy(context, profileListener, BluetoothProfile.HEADSET)
        }.onFailure { Log.w(tag, "Profile proxy bind failed", it) }
        refresh()
    }

    override fun stopMonitoring() {
        if (receiverRegistered) {
            runCatching { context.unregisterReceiver(receiver) }
            receiverRegistered = false
        }
        runCatching {
            a2dpProxy?.let { adapter?.closeProfileProxy(BluetoothProfile.A2DP, it) }
            headsetProxy?.let { adapter?.closeProfileProxy(BluetoothProfile.HEADSET, it) }
        }
        a2dpProxy = null
        headsetProxy = null
    }

    @SuppressLint("MissingPermission")
    override fun refresh() {
        val hasPerm = VerlynPermissions.hasBluetoothConnect(context)
        val enabled = adapter?.isEnabled == true
        if (!hasPerm || !enabled) {
            _state.update {
                it.copy(
                    adapterEnabled = enabled,
                    hasPermissions = hasPerm,
                    connectionState = ConnectionState.DISCONNECTED,
                    activeDevice = null,
                    pairedDevices = emptyList(),
                    activeProfiles = emptySet(),
                    statusMessage = when {
                        !hasPerm -> "Grant Bluetooth permission to inspect paired headsets"
                        else -> "Bluetooth is turned off"
                    },
                )
            }
            return
        }

        val bonded = runCatching { adapter?.bondedDevices.orEmpty() }.getOrDefault(emptySet())
        val a2dpConnected = runCatching { a2dpProxy?.connectedDevices.orEmpty() }.getOrDefault(emptyList())
        val hfpConnected = runCatching { headsetProxy?.connectedDevices.orEmpty() }.getOrDefault(emptyList())

        val connectedAddresses = (a2dpConnected.map { it.address } + hfpConnected.map { it.address }).toSet()

        val mapped = bonded.map { device ->
            val name = safeDeviceName(device)
            val lower = name.lowercase(Locale.US)
            val isJbl = lower.contains("770nc") || lower.contains("jbl tune")
            val isLeHint = lower.contains("-le") || lower.contains("le audio")
            HeadphoneDevice(
                name = name,
                address = device.address.orEmpty(),
                isJblTune770Nc = isJbl,
                isLeAudioHint = isLeHint,
                bondStateLabel = when (device.bondState) {
                    BluetoothDevice.BOND_BONDED -> "Bonded"
                    BluetoothDevice.BOND_BONDING -> "Bonding"
                    else -> "None"
                },
                transportLabel = when {
                    isLeHint -> "BLE / LE Audio"
                    device.type == BluetoothDevice.DEVICE_TYPE_DUAL -> "Dual Mode (Classic + LE)"
                    device.type == BluetoothDevice.DEVICE_TYPE_LE -> "BLE"
                    else -> "Bluetooth Classic"
                },
                isConnected = connectedAddresses.contains(device.address),
            )
        }.sortedWith(
            compareByDescending<HeadphoneDevice> { it.isConnected }
                .thenByDescending { it.isJblTune770Nc }
                .thenBy { it.name },
        )

        val active = mapped.firstOrNull { it.isConnected && it.isJblTune770Nc }
            ?: mapped.firstOrNull { it.isConnected }

        val profiles = buildSet {
            if (active != null && a2dpConnected.any { it.address == active.address }) {
                add("A2DP")
                add("AVRCP")
            }
            if (active != null && hfpConnected.any { it.address == active.address }) {
                add("HFP")
            }
            if (active != null && active.transportLabel.contains("LE")) {
                add("BLE GATT")
            }
        }

        _state.update { prev ->
            prev.copy(
                adapterEnabled = true,
                hasPermissions = true,
                connectionState = if (active != null) ConnectionState.CONNECTED else ConnectionState.DISCONNECTED,
                activeDevice = active,
                pairedDevices = mapped,
                activeProfiles = profiles,
                lastConnectedAt = if (active != null) System.currentTimeMillis() else prev.lastConnectedAt,
                statusMessage = when {
                    active != null -> "Connected to ${active.name}"
                    mapped.any { it.isJblTune770Nc } -> "JBL Tune 770NC paired — waiting for connection"
                    mapped.isNotEmpty() -> "${mapped.size} paired device(s) — none connected"
                    else -> "No paired headphones found"
                },
            )
        }
    }

    override fun updateBatteryFromGatt(percent: Int, address: String) {
        if (percent !in 0..100) return
        _state.update {
            it.copy(
                batteryPercent = percent,
                batterySource = BatterySource.GATT_BAS,
                batteryUpdatedAt = System.currentTimeMillis(),
            )
        }
        eventListener?.invoke("BATTERY", _state.value.activeDevice?.name ?: "Headset", address, "GATT BAS reported $percent%")
    }

    override fun updateRssiAndMtu(rssi: Int?, mtu: Int?) {
        _state.update {
            it.copy(
                rssiDbm = rssi ?: it.rssiDbm,
                mtuBytes = mtu ?: it.mtuBytes,
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun safeDeviceName(device: BluetoothDevice?): String =
        if (device == null) "Unknown" else runCatching { device.name }.getOrNull().takeUnless { it.isNullOrBlank() } ?: "Bluetooth Device"

    private fun safeDeviceAddress(device: BluetoothDevice?): String =
        device?.address.orEmpty()

    @Suppress("DEPRECATION")
    private fun Intent.parcelableDevice(): BluetoothDevice? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }
}
