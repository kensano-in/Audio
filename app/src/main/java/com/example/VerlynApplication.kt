package com.example

import android.app.Application
import android.content.Context
import com.example.core.audio.AndroidAudioDspEngine
import com.example.core.audio.AudioDspEngine
import com.example.core.bluetooth.AndroidBluetoothEngine
import com.example.core.bluetooth.AndroidGattInspector
import com.example.core.bluetooth.BleDiscoveryScanner
import com.example.core.bluetooth.BluetoothEngine
import com.example.core.bluetooth.CompanionDeviceHub
import com.example.core.bluetooth.GattInspector
import com.example.core.database.VerlynDatabase
import com.example.core.notifications.VerlynNotifications
import com.example.data.preferences.VerlynPreferencesStore
import com.example.data.repository.VerlynDataRepository
import com.example.domain.model.BatterySource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val database: VerlynDatabase = VerlynDatabase.getInstance(appContext)
    val repository: VerlynDataRepository = VerlynDataRepository(database)
    val preferencesStore: VerlynPreferencesStore = VerlynPreferencesStore(appContext)

    val bluetoothEngine: BluetoothEngine = AndroidBluetoothEngine(appContext)
    val bleScanner: BleDiscoveryScanner = BleDiscoveryScanner(appContext, appScope)
    val gattInspector: GattInspector = AndroidGattInspector(appContext, appScope)
    val audioEngine: AudioDspEngine = AndroidAudioDspEngine()

    init {
        VerlynNotifications.ensureChannels(appContext)
        CompanionDeviceHub.refresh(appContext)
        CompanionDeviceHub.setPresenceCallback { addr, present, detail ->
            appScope.launch {
                val prefs = preferencesStore.preferences.first()
                repository.recordConnectionEvent(
                    deviceName = prefs.associatedDeviceName ?: "Companion Headset",
                    address = addr,
                    eventType = if (present) "CDM_PRESENT" else "CDM_AWAY",
                    detail = detail,
                    redact = prefs.redactExports,
                )
                bluetoothEngine.refresh()
            }
        }
        appScope.launch {
            repository.ensureSeeded()
            val prefs = preferencesStore.preferences.first()
            audioEngine.attachToSession(0, prefs.preferTenBand)
        }
        bluetoothEngine.onEventCallback { eventType, name, address, detail ->
            appScope.launch {
                val prefs = preferencesStore.preferences.first()
                repository.recordConnectionEvent(name, address, eventType, detail, prefs.redactExports)
                if (eventType == "BATTERY") {
                    val pct = bluetoothEngine.state.value.batteryPercent
                    if (pct != null) {
                        repository.recordBatterySample(address, pct, false, BatterySource.SYSTEM_ACTION.name)
                        if (prefs.lowBatteryAlertsEnabled && pct <= prefs.lowBatteryThreshold) {
                            VerlynNotifications.notifyLowBattery(appContext, name, pct)
                        }
                    }
                }
            }
        }
        gattInspector.onLog { svc, ch, op, hex, utf8 ->
            appScope.launch {
                repository.recordGattLog(svc, ch, op, hex, utf8)
            }
        }
        gattInspector.onBatteryRead { pct, addr ->
            bluetoothEngine.updateBatteryFromGatt(pct, addr)
            appScope.launch {
                val prefs = preferencesStore.preferences.first()
                repository.recordBatterySample(addr, pct, false, BatterySource.GATT_BAS.name)
                if (prefs.lowBatteryAlertsEnabled && pct <= prefs.lowBatteryThreshold) {
                    val name = bluetoothEngine.state.value.activeDevice?.name ?: "Headset"
                    VerlynNotifications.notifyLowBattery(appContext, name, pct)
                }
            }
        }
    }
}

class VerlynApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
