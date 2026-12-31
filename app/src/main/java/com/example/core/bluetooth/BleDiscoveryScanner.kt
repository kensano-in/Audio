package com.example.core.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.Build
import com.example.core.permissions.VerlynPermissions
import com.example.domain.model.DiscoveredBleDevice
import com.example.domain.model.DiscoverySnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

object BleScanSorter {
    fun upsertAndSort(
        current: List<DiscoveredBleDevice>,
        incoming: DiscoveredBleDevice,
    ): List<DiscoveredBleDevice> {
        val map = current.associateBy { it.address.uppercase(Locale.ROOT) }.toMutableMap()
        val key = incoming.address.uppercase(Locale.ROOT)
        val existing = map[key]
        map[key] = if (existing != null && incoming.name == "Unknown BLE Device" && existing.name != "Unknown BLE Device") {
            incoming.copy(name = existing.name, isJblTune770Nc = existing.isJblTune770Nc, isLeAudioHint = existing.isLeAudioHint)
        } else {
            incoming
        }
        return map.values.sortedWith(
            compareByDescending<DiscoveredBleDevice> { it.isJblTune770Nc }
                .thenByDescending { it.name != "Unknown BLE Device" }
                .thenByDescending { it.rssiDbm },
        ).take(40)
    }

    fun isJblTune770NcName(name: String): Boolean {
        val lower = name.lowercase(Locale.ROOT)
        return lower.contains("770nc") || lower.contains("jbl tune") || lower.contains("jbl")
    }
}

/**
 * Bounded 12-second BLE discovery scanner prioritizing JBL Tune 770NC / 770NC-LE devices.
 * Stops automatically to protect battery life.
 */
class BleDiscoveryScanner(
    private val context: Context,
    private val scope: CoroutineScope,
) {
    private val manager = context.getSystemService(BluetoothManager::class.java)
    private val _state = MutableStateFlow(DiscoverySnapshot())
    val state: StateFlow<DiscoverySnapshot> = _state.asStateFlow()

    private var scanner: BluetoothLeScanner? = null
    private var timerJob: Job? = null

    private val callback = object : ScanCallback() {
        @SuppressLint("MissingPermission")
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device ?: return
            val addr = CompanionDeviceHub.normalizeMacUppercase(device.address)
            if (addr.isBlank()) return
            val rawName = result.scanRecord?.deviceName
                ?: runCatching { device.name }.getOrNull()
                ?: "Unknown BLE Device"
            val uuids = result.scanRecord?.serviceUuids?.map { it.uuid.toString() }.orEmpty()
            val isJbl = BleScanSorter.isJblTune770NcName(rawName)
            val isLeHint = rawName.lowercase(Locale.ROOT).contains("-le") ||
                uuids.any { it.contains("184e", true) || it.contains("1853", true) || it.contains("1844", true) }
            val connectable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) result.isConnectable else true

            val item = DiscoveredBleDevice(
                name = rawName,
                address = addr,
                rssiDbm = result.rssi,
                isJblTune770Nc = isJbl,
                isLeAudioHint = isLeHint,
                isConnectable = connectable,
                advertisedUuids = uuids,
                lastSeenAt = System.currentTimeMillis(),
            )
            _state.update { snap ->
                snap.copy(devices = BleScanSorter.upsertAndSort(snap.devices, item))
            }
        }

        override fun onScanFailed(errorCode: Int) {
            _state.update {
                it.copy(isScanning = false, lastError = "BLE scan error code $errorCode")
            }
            timerJob?.cancel()
        }
    }

    @SuppressLint("MissingPermission")
    fun startScan(durationSec: Int = 12) {
        if (!VerlynPermissions.hasBluetoothScan(context)) {
            _state.update { it.copy(lastError = "Grant Nearby Devices scan permission first") }
            return
        }
        val adapter = manager?.adapter
        if (adapter == null || !adapter.isEnabled) {
            _state.update { it.copy(lastError = "Bluetooth adapter is turned off") }
            return
        }
        stopScan()
        val bleScanner = adapter.bluetoothLeScanner ?: run {
            _state.update { it.copy(lastError = "BLE scanner unavailable") }
            return
        }
        scanner = bleScanner
        _state.value = DiscoverySnapshot(isScanning = true, devices = emptyList(), lastError = null, scanElapsedSec = 0)
        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()
        runCatching {
            bleScanner.startScan(null, settings, callback)
        }.onFailure { e ->
            _state.update { it.copy(isScanning = false, lastError = e.message ?: "Scan failed") }
            return
        }
        timerJob = scope.launch(Dispatchers.Main) {
            for (sec in 1..durationSec) {
                delay(1000L)
                _state.update { it.copy(scanElapsedSec = sec) }
            }
            stopScan()
        }
    }

    @SuppressLint("MissingPermission")
    fun stopScan() {
        timerJob?.cancel()
        timerJob = null
        val s = scanner
        scanner = null
        if (s != null && VerlynPermissions.hasBluetoothScan(context)) {
            runCatching { s.stopScan(callback) }
        }
        _state.update { it.copy(isScanning = false) }
    }
}
