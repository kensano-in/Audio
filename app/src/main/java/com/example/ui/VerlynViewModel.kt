package com.example.ui

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.core.audio.ParametricEqHelper
import com.example.core.bluetooth.CompanionDeviceHub
import com.example.core.common.VerlynFormatters
import com.example.core.common.VerlynJsonSerializer
import com.example.core.permissions.VerlynPermissions
import com.example.domain.model.AudioProfile
import com.example.domain.model.AutomationRule
import com.example.domain.model.AutomationTrigger
import com.example.domain.model.BatterySample
import com.example.domain.model.BluetoothSnapshot
import com.example.domain.model.ButtonAction
import com.example.domain.model.CompanionSnapshot
import com.example.domain.model.ConnectionEvent
import com.example.domain.model.DiscoverySnapshot
import com.example.domain.model.DspCapabilities
import com.example.domain.model.EqPreset
import com.example.domain.model.GattLogEntry
import com.example.domain.model.GattSnapshot
import com.example.domain.model.MediaSnapshot
import com.example.domain.model.ParametricBand
import com.example.domain.model.PresetCatalog
import com.example.domain.model.VerlynPreferences
import com.example.service.foreground.HeadphoneMonitorService
import com.example.service.media.MediaSessionHub
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PermissionSnapshot(
    val bluetoothConnect: Boolean = false,
    val bluetoothScan: Boolean = false,
    val postNotifications: Boolean = false,
    val notificationListener: Boolean = false,
    val bluetoothEnabled: Boolean = false,
)

class VerlynViewModel(
    private val container: AppContainer,
) : ViewModel() {

    private val ctx: Context = container.appContext
    private val repo = container.repository
    private val prefsStore = container.preferencesStore
    private val bt = container.bluetoothEngine
    private val gatt = container.gattInspector
    private val dsp = container.audioEngine

    val preferences: StateFlow<VerlynPreferences> = prefsStore.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), VerlynPreferences())

    val presets: StateFlow<List<EqPreset>> = repo.presets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PresetCatalog.builtInPresets)

    val profiles: StateFlow<List<AudioProfile>> = repo.profiles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PresetCatalog.builtInProfiles)

    val batteryHistory: StateFlow<List<BatterySample>> = repo.batteryHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val connectionEvents: StateFlow<List<ConnectionEvent>> = repo.connectionEvents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val gattLogs: StateFlow<List<GattLogEntry>> = repo.gattLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val automationRules: StateFlow<List<AutomationRule>> = repo.automationRules
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bluetoothState: StateFlow<BluetoothSnapshot> = bt.state
    val discoveryState: StateFlow<DiscoverySnapshot> = container.bleScanner.state
    val companionState: StateFlow<CompanionSnapshot> = CompanionDeviceHub.state
    val gattState: StateFlow<GattSnapshot> = gatt.state
    val dspCapabilities: StateFlow<DspCapabilities> = dsp.capabilities
    val activeFrequencies: StateFlow<List<Int>> = dsp.activeFrequencies
    val dspError: StateFlow<String?> = dsp.lastError
    val mediaState: StateFlow<MediaSnapshot> = MediaSessionHub.state

    private val _permissions = MutableStateFlow(readPermissions())
    val permissions: StateFlow<PermissionSnapshot> = _permissions.asStateFlow()

    private val _currentGains = MutableStateFlow(
        PresetCatalog.builtInPresets.first { it.id == "balanced" }.gainsDb,
    )
    val currentGains: StateFlow<List<Float>> = _currentGains.asStateFlow()

    private val _parametricBands = MutableStateFlow(ParametricEqHelper.defaultBands())
    val parametricBands: StateFlow<List<ParametricBand>> = _parametricBands.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var lastEqScrollMs = 0L

    init {
        bt.startMonitoring()
        MediaSessionHub.refresh(ctx)

        // Sync stored preset gains into the DSP engine on startup & changes
        viewModelScope.launch {
            combine(presets, preferences, activeFrequencies) { allPresets, prefs, freqs ->
                Triple(allPresets, prefs, freqs)
            }.collect { (allPresets, prefs, freqs) ->
                val active = allPresets.firstOrNull { it.id == prefs.activePresetId }
                if (active != null && active.id != "custom") {
                    _currentGains.value = PresetCatalog.resampleGains(active.gainsDb, freqs.size)
                }
                dsp.applyDsp(
                    enabled = prefs.eqEnabled,
                    gainsDb = _currentGains.value,
                    preampDb = prefs.preampDb,
                    bassBoost = prefs.bassBoost,
                    trebleTilt = prefs.trebleTilt,
                    vocalClarity = prefs.vocalClarity,
                    loudnessGainDb = prefs.loudnessGainDb,
                    virtualizerStrength = prefs.virtualizerStrength,
                    limiterEnabled = prefs.limiterEnabled,
                )
            }
        }
        viewModelScope.launch {
            gatt.state.collect { gs ->
                if (gs.rssiDbm != null || gs.mtuBytes != null) {
                    bt.updateRssiAndMtu(gs.rssiDbm, gs.mtuBytes)
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        container.bleScanner.stopScan()
        bt.stopMonitoring()
        gatt.disconnect()
        dsp.release()
    }

    fun refreshSystemState() {
        _permissions.value = readPermissions()
        bt.refresh()
        CompanionDeviceHub.refresh(ctx)
        MediaSessionHub.refresh(ctx)
    }

    // --- BLE Discovery & CompanionDeviceManager ---
    fun startBleScan() {
        container.bleScanner.startScan(durationSec = 12)
    }

    fun stopBleScan() {
        container.bleScanner.stopScan()
    }

    fun startCompanionAssociation(onLauncher: (android.content.IntentSender) -> Unit) {
        CompanionDeviceHub.requestAssociation(
            context = ctx,
            targetNamePattern = ".*(770NC|JBL|Tune).*",
            onLauncherReady = onLauncher,
            onError = { msg -> emitMessage(msg) },
        )
    }

    fun startObservingPresence(associationId: Int, macAddress: String) {
        CompanionDeviceHub.startObserving(ctx, associationId, macAddress)
        emitMessage("Monitoring device presence")
    }

    fun removeCompanionAssociation(associationId: Int, macAddress: String) {
        CompanionDeviceHub.disassociate(ctx, associationId, macAddress)
        emitMessage("Companion association removed")
    }

    // --- Parametric 4-Node EQ ---
    fun updateParametricBand(id: Int, freqHz: Float? = null, gainDb: Float? = null) {
        val cap = dspCapabilities.value
        val updated = _parametricBands.value.map { band ->
            if (band.id != id) band else band.copy(
                freqHz = (freqHz ?: band.freqHz).coerceIn(band.minFreqHz, band.maxFreqHz),
                gainDb = (gainDb ?: band.gainDb).coerceIn(cap.minGainDb, cap.maxGainDb),
            )
        }
        _parametricBands.value = updated
        val mapped = ParametricEqHelper.nodesToBandGains(
            nodes = updated,
            targetFrequenciesHz = activeFrequencies.value,
            minGainDb = cap.minGainDb,
            maxGainDb = cap.maxGainDb,
        )
        _currentGains.value = mapped
        pushCurrentDsp()
        viewModelScope.launch {
            if (preferences.value.activePresetId != "custom") {
                prefsStore.update { it.copy(activePresetId = "custom") }
            }
        }
    }

    private fun readPermissions(): PermissionSnapshot = PermissionSnapshot(
        bluetoothConnect = VerlynPermissions.hasBluetoothConnect(ctx),
        bluetoothScan = VerlynPermissions.hasBluetoothScan(ctx),
        postNotifications = VerlynPermissions.hasPostNotifications(ctx),
        notificationListener = VerlynPermissions.hasNotificationListenerAccess(ctx),
        bluetoothEnabled = VerlynPermissions.isBluetoothEnabled(ctx),
    )

    fun pulseHaptic() {
        if (!preferences.value.hapticsEnabled) return
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                ctx.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                ctx.getSystemService(Vibrator::class.java)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(14L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(14L)
            }
        }
    }

    // --- Audio & EQ Actions ---
    fun toggleEqEnabled(enabled: Boolean) = viewModelScope.launch {
        prefsStore.update { it.copy(eqEnabled = enabled) }
        pulseHaptic()
    }

    fun setPreferTenBand(tenBand: Boolean) = viewModelScope.launch {
        prefsStore.update { it.copy(preferTenBand = tenBand) }
        dsp.attachToSession(0, tenBand)
        val freqs = dsp.activeFrequencies.value
        _currentGains.value = PresetCatalog.resampleGains(_currentGains.value, freqs.size)
        pushCurrentDsp()
        emitMessage(if (tenBand) "Switched to 10-band DynamicsProcessing" else "Switched to 5-band Equalizer")
    }

    fun selectPreset(preset: EqPreset) = viewModelScope.launch {
        val freqs = activeFrequencies.value
        _currentGains.value = PresetCatalog.resampleGains(preset.gainsDb, freqs.size)
        prefsStore.update {
            it.copy(
                activePresetId = preset.id,
                preampDb = preset.preampDb,
                bassBoost = preset.bassBoost,
                loudnessGainDb = preset.loudnessGainDb,
                virtualizerStrength = preset.virtualizerStrength,
            )
        }
        pulseHaptic()
    }

    fun updateBandGain(index: Int, gainDb: Float) {
        val cap = dspCapabilities.value
        val clamped = gainDb.coerceIn(cap.minGainDb, cap.maxGainDb)
        val updated = _currentGains.value.toMutableList()
        if (index !in updated.indices) return
        updated[index] = clamped
        _currentGains.value = updated
        pushCurrentDsp()
        viewModelScope.launch {
            if (preferences.value.activePresetId != "custom") {
                prefsStore.update { it.copy(activePresetId = "custom") }
            }
        }
    }

    fun resetEqFlat() = viewModelScope.launch {
        val flat = presets.value.firstOrNull { it.id == "flat" } ?: PresetCatalog.builtInPresets.first()
        selectPreset(flat)
        prefsStore.update {
            it.copy(
                trebleTilt = 0f,
                vocalClarity = 0f,
                preampDb = 0f,
                bassBoost = 0f,
                loudnessGainDb = 0f,
                virtualizerStrength = 0f,
                channelBalance = 0f,
            )
        }
        emitMessage("Equalizer reset to Flat")
    }

    fun updateDspParameters(transform: (VerlynPreferences) -> VerlynPreferences) = viewModelScope.launch {
        prefsStore.update(transform)
        pushCurrentDsp()
    }

    private fun pushCurrentDsp() {
        val prefs = preferences.value
        dsp.applyDsp(
            enabled = prefs.eqEnabled,
            gainsDb = _currentGains.value,
            preampDb = prefs.preampDb,
            bassBoost = prefs.bassBoost,
            trebleTilt = prefs.trebleTilt,
            vocalClarity = prefs.vocalClarity,
            loudnessGainDb = prefs.loudnessGainDb,
            virtualizerStrength = prefs.virtualizerStrength,
            limiterEnabled = prefs.limiterEnabled,
        )
    }

    fun saveCustomPreset(name: String) = viewModelScope.launch {
        if (name.isBlank()) {
            emitMessage("Enter a preset name")
            return@launch
        }
        val prefs = preferences.value
        val created = repo.createCustomPreset(
            name = name,
            gains = _currentGains.value,
            preampDb = prefs.preampDb,
            bass = prefs.bassBoost,
            loudness = prefs.loudnessGainDb,
            virt = prefs.virtualizerStrength,
        )
        prefsStore.update { it.copy(activePresetId = created.id) }
        pulseHaptic()
        emitMessage("Saved custom preset \"${created.name}\"")
    }

    fun renameCustomPreset(preset: EqPreset, newName: String) = viewModelScope.launch {
        if (newName.isBlank()) return@launch
        repo.renameCustomPreset(preset, newName)
        emitMessage("Renamed to \"$newName\"")
    }

    fun duplicatePreset(preset: EqPreset) = viewModelScope.launch {
        val copy = repo.duplicatePreset(preset)
        emitMessage("Created \"${copy.name}\"")
    }

    fun deleteCustomPreset(preset: EqPreset) = viewModelScope.launch {
        if (preset.isBuiltIn) return@launch
        repo.deleteCustomPreset(preset.id)
        if (preferences.value.activePresetId == preset.id) {
            prefsStore.update { it.copy(activePresetId = "balanced") }
        }
        emitMessage("Deleted \"${preset.name}\"")
    }

    fun buildPresetExportJson(preset: EqPreset): String = VerlynJsonSerializer.exportPreset(preset)

    fun importPresetJson(raw: String) = viewModelScope.launch {
        VerlynJsonSerializer.importPreset(raw)
            .onSuccess { imported ->
                repo.savePreset(imported)
                selectPreset(imported)
                emitMessage("Imported preset \"${imported.name}\"")
            }
            .onFailure { e ->
                emitMessage("Import failed: ${e.message ?: "invalid JSON"}")
            }
    }

    // --- Profiles & Quick Actions ---
    fun activateProfile(profile: AudioProfile) = viewModelScope.launch {
        val targetPreset = presets.value.firstOrNull { it.id == profile.presetId }
            ?: PresetCatalog.builtInPresets.firstOrNull { it.id == profile.presetId }
        if (targetPreset != null) {
            _currentGains.value = PresetCatalog.resampleGains(targetPreset.gainsDb, activeFrequencies.value.size)
        }
        prefsStore.update {
            it.copy(
                activeProfileId = profile.id,
                activePresetId = profile.presetId,
                bassBoost = profile.bassStrength,
                loudnessGainDb = profile.loudnessGainDb,
                limiterEnabled = profile.limiterEnabled,
            )
        }
        pulseHaptic()
        emitMessage("Activated ${profile.name}")
    }

    fun toggleGamingQuickMode() = viewModelScope.launch {
        val currentId = preferences.value.activeProfileId
        val nextId = if (currentId == "gaming") "music" else "gaming"
        profiles.value.firstOrNull { it.id == nextId }?.let { activateProfile(it) }
    }

    // --- Media & EQ Scroll Mode ---
    fun mediaTogglePlayPause() {
        MediaSessionHub.togglePlayPause()
        pulseHaptic()
    }

    fun mediaNext() {
        MediaSessionHub.skipNext()
        pulseHaptic()
    }

    fun mediaPrevious() {
        MediaSessionHub.skipPrevious()
        pulseHaptic()
    }

    fun setMusicVolume(level: Int) {
        MediaSessionHub.setMusicVolume(ctx, level)
    }

    fun triggerEqScrollCycle() = viewModelScope.launch {
        val prefs = preferences.value
        val now = System.currentTimeMillis()
        if (now - lastEqScrollMs < prefs.eqScrollCooldownMs) {
            emitMessage("EQ Scroll cooldown guard active")
            return@launch
        }
        lastEqScrollMs = now
        val list = presets.value
        if (list.isEmpty()) return@launch
        val idx = list.indexOfFirst { it.id == prefs.activePresetId }
        val next = list[(idx + 1) % list.size]
        selectPreset(next)
        emitMessage("EQ Scroll → ${next.name}")
    }

    fun performButtonAction(action: ButtonAction) = viewModelScope.launch {
        when (action) {
            ButtonAction.CYCLE_EQ_PRESET -> triggerEqScrollCycle()
            ButtonAction.TOGGLE_DSP -> toggleEqEnabled(!preferences.value.eqEnabled)
            ButtonAction.ACTIVATE_GAMING -> toggleGamingQuickMode()
            ButtonAction.ACTIVATE_NIGHT -> {
                val target = if (preferences.value.activeProfileId == "night") "music" else "night"
                profiles.value.firstOrNull { it.id == target }?.let { activateProfile(it) }
            }
            ButtonAction.VOLUME_STEP -> MediaSessionHub.stepMusicVolume(ctx, 1)
            ButtonAction.SYSTEM_DEFAULT -> emitMessage("Action delegated to Android / headset firmware")
        }
    }

    // --- Bluetooth, GATT & Device Management ---
    fun connectGattToDevice(address: String) {
        gatt.connect(address)
        emitMessage("Opening read-only GATT session…")
    }

    fun disconnectGatt() {
        gatt.disconnect()
        emitMessage("GATT session closed")
    }

    fun readGattCharacteristic(serviceUuid: String, charUuid: String) {
        gatt.readCharacteristic(serviceUuid, charUuid)
    }

    fun toggleGattNotify(serviceUuid: String, charUuid: String, enable: Boolean) {
        gatt.toggleNotification(serviceUuid, charUuid, enable)
    }

    fun refreshRssi() {
        gatt.requestRssi()
    }

    fun associateDevice(name: String, address: String) = viewModelScope.launch {
        prefsStore.update {
            it.copy(associatedDeviceName = name, associatedDeviceAddress = address)
        }
        repo.recordConnectionEvent(name, address, "ASSOCIATED", "Saved as primary VERLYN headset", preferences.value.redactExports)
        emitMessage("Remembered $name")
    }

    fun forgetAssociatedDevice() = viewModelScope.launch {
        val old = preferences.value.associatedDeviceName ?: "Headset"
        gatt.disconnect()
        prefsStore.update {
            it.copy(associatedDeviceName = null, associatedDeviceAddress = null)
        }
        emitMessage("Forgot $old association")
    }

    fun clearCachedTelemetry() = viewModelScope.launch {
        repo.clearTelemetryHistory()
        emitMessage("Cleared cached battery, connection, and GATT logs")
    }

    fun buildDeviceReport(): String {
        val btSnap = bluetoothState.value
        val gattSnap = gattState.value
        val prefs = preferences.value
        val cap = dspCapabilities.value
        val active = btSnap.activeDevice
        return buildString {
            appendLine("VERLYN 0.5.0 — Device Diagnostic Report")
            appendLine("Generated: ${VerlynFormatters.formatTimestamp(System.currentTimeMillis())}")
            appendLine("Device: ${active?.name ?: prefs.associatedDeviceName ?: "None connected"}")
            appendLine("Address: ${VerlynFormatters.maskMacAddress(active?.address ?: prefs.associatedDeviceAddress, prefs.redactExports)}")
            appendLine("Transport: ${active?.transportLabel ?: "N/A"}")
            appendLine("State: ${btSnap.connectionState}")
            appendLine("Profiles: ${btSnap.activeProfiles.joinToString().ifBlank { "None" }}")
            appendLine("Battery: ${btSnap.batteryPercent?.let { "$it% (${btSnap.batterySource.label})" } ?: "Not exposed"}")
            appendLine("MTU: ${gattSnap.mtuBytes?.let { "$it bytes" } ?: "N/A"}")
            appendLine("RSSI: ${gattSnap.rssiDbm?.let { "$it dBm" } ?: "N/A"}")
            appendLine("DSP Engine: ${cap.engineMode.label} (${cap.sessionLabel})")
            appendLine("GATT Services Discovered: ${gattSnap.services.size}")
        }
    }

    fun buildGattLogExport(): String = buildString {
        appendLine("VERLYN 0.5.0 — Protocol Research Log (Read-Only)")
        gattLogs.value.forEach { entry ->
            appendLine("[${VerlynFormatters.formatShortTime(entry.timestamp)}] ${entry.operation} svc=${entry.serviceUuid} char=${entry.charUuid} hex=${entry.hexPayload} utf8=${entry.utf8Preview}")
        }
    }

    // --- Automation Rules ---
    fun addAutomationRule(name: String, trigger: AutomationTrigger, value: String, profileId: String, restoreOnStop: Boolean) =
        viewModelScope.launch {
            if (name.isBlank()) return@launch
            repo.addAutomationRule(name, trigger, value, profileId, restoreOnStop)
            emitMessage("Added automation rule \"$name\"")
        }

    fun toggleAutomationRule(id: Long, enabled: Boolean) = viewModelScope.launch {
        repo.toggleAutomationRule(id, enabled)
    }

    fun deleteAutomationRule(id: Long) = viewModelScope.launch {
        repo.deleteAutomationRule(id)
    }

    // --- Settings & Foreground Service ---
    fun updateSettings(transform: (VerlynPreferences) -> VerlynPreferences) = viewModelScope.launch {
        prefsStore.update(transform)
    }

    fun setForegroundServiceEnabled(enabled: Boolean) = viewModelScope.launch {
        if (enabled && !VerlynPermissions.hasBluetoothConnect(ctx)) {
            emitMessage("Grant Bluetooth Connect permission first")
            return@launch
        }
        prefsStore.update { it.copy(foregroundServiceEnabled = enabled) }
        if (enabled) {
            HeadphoneMonitorService.startIfPermitted(ctx, bluetoothState.value.statusMessage)
            emitMessage("Background monitor service started")
        } else {
            HeadphoneMonitorService.stop(ctx)
            emitMessage("Background monitor service stopped")
        }
    }

    fun exportSettingsJson(): String = VerlynJsonSerializer.exportSettings(preferences.value)

    fun importSettingsJson(raw: String) = viewModelScope.launch {
        val current = preferences.value
        VerlynJsonSerializer.importSettings(raw, current)
            .onSuccess { imported ->
                prefsStore.update { imported }
                emitMessage("Settings imported")
            }
            .onFailure { e ->
                emitMessage("Settings import failed: ${e.message}")
            }
    }

    fun resetAllSettings() = viewModelScope.launch {
        HeadphoneMonitorService.stop(ctx)
        prefsStore.resetAll()
        val flat = PresetCatalog.builtInPresets.first { it.id == "balanced" }
        _currentGains.value = PresetCatalog.resampleGains(flat.gainsDb, activeFrequencies.value.size)
        emitMessage("All VERLYN settings reset to defaults")
    }

    fun emitMessage(text: String) {
        _messages.tryEmit(text)
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val prefs = runCatching { kotlinx.coroutines.runBlocking { container.preferencesStore.preferences.first() } }.getOrNull()
            val vm = VerlynViewModel(container)
            if (prefs != null && prefs.foregroundServiceEnabled) {
                runCatching { HeadphoneMonitorService.startIfPermitted(container.appContext, "Monitoring headset") }
            }
            return vm as T
        }
    }
}
