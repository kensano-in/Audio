package com.example.domain.model

enum class ConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
}

enum class AudioEngineMode(val label: String, val bandCount: Int) {
    DYNAMICS_PROCESSING_10("DynamicsProcessing 10-Band", 10),
    EQUALIZER_5("Native Equalizer 5-Band", 5),
    UNAVAILABLE("No Attachable Effect", 5),
}

enum class BatterySource(val label: String) {
    SYSTEM_ACTION("System Reported"),
    GATT_BAS("BLE Battery Service (0x180F)"),
    HFP("Hands-Free Profile"),
    NONE("Not Exposed"),
}

enum class ButtonAction(val label: String) {
    SYSTEM_DEFAULT("System Default"),
    CYCLE_EQ_PRESET("Cycle EQ Preset (EQ Scroll)"),
    TOGGLE_DSP("Toggle Audio Processing"),
    ACTIVATE_GAMING("Toggle Gaming Profile"),
    ACTIVATE_NIGHT("Toggle Night Profile"),
    VOLUME_STEP("Adjust Volume"),
}

enum class AutomationTrigger(val label: String) {
    ON_CONNECT("When Headphones Connect"),
    ON_APP_PLAYBACK("When App Starts Playback"),
    ON_LOW_BATTERY("When Battery Drops Low"),
}

data class HeadphoneDevice(
    val name: String,
    val address: String,
    val isJblTune770Nc: Boolean,
    val isLeAudioHint: Boolean,
    val bondStateLabel: String,
    val transportLabel: String,
    val isConnected: Boolean,
)

data class BluetoothSnapshot(
    val adapterEnabled: Boolean = false,
    val hasPermissions: Boolean = false,
    val connectionState: ConnectionState = ConnectionState.DISCONNECTED,
    val activeDevice: HeadphoneDevice? = null,
    val pairedDevices: List<HeadphoneDevice> = emptyList(),
    val batteryPercent: Int? = null,
    val batteryIsCharging: Boolean? = null,
    val batterySource: BatterySource = BatterySource.NONE,
    val batteryUpdatedAt: Long = 0L,
    val lastConnectedAt: Long = 0L,
    val activeProfiles: Set<String> = emptySet(),
    val rssiDbm: Int? = null,
    val mtuBytes: Int? = null,
    val statusMessage: String = "No headset connected",
)

data class EqBand(
    val index: Int,
    val frequencyHz: Int,
    val gainDb: Float,
)

data class EqPreset(
    val id: String,
    val name: String,
    val bandCount: Int,
    val gainsDb: List<Float>,
    val preampDb: Float = 0f,
    val bassBoost: Float = 0f,
    val loudnessGainDb: Float = 0f,
    val virtualizerStrength: Float = 0f,
    val isBuiltIn: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
)

data class AudioProfile(
    val id: String,
    val name: String,
    val description: String,
    val iconKey: String,
    val presetId: String,
    val bassStrength: Float,
    val loudnessGainDb: Float,
    val limiterEnabled: Boolean,
    val isBuiltIn: Boolean = true,
)

data class DspCapabilities(
    val engineMode: AudioEngineMode = AudioEngineMode.EQUALIZER_5,
    val minGainDb: Float = -12f,
    val maxGainDb: Float = 12f,
    val hasDynamicsProcessing: Boolean = false,
    val hasEqualizer: Boolean = false,
    val hasBassBoost: Boolean = false,
    val hasVirtualizer: Boolean = false,
    val hasLoudnessEnhancer: Boolean = false,
    val supportsLimiter: Boolean = false,
    val supportsChannelBalance: Boolean = false,
    val attachedSessionId: Int = 0,
    val sessionLabel: String = "Global Output Mix (Session 0)",
    val statusNote: String = "Ready",
)

data class MediaSnapshot(
    val hasNotificationAccess: Boolean = false,
    val isPlaying: Boolean = false,
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val appPackage: String = "",
    val appLabel: String = "",
    val activeSessionCount: Int = 0,
    val musicVolume: Int = 0,
    val musicMaxVolume: Int = 15,
    val artBytes: ByteArray? = null,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is MediaSnapshot) return false
        return hasNotificationAccess == other.hasNotificationAccess &&
            isPlaying == other.isPlaying &&
            title == other.title &&
            artist == other.artist &&
            album == other.album &&
            appPackage == other.appPackage &&
            appLabel == other.appLabel &&
            activeSessionCount == other.activeSessionCount &&
            musicVolume == other.musicVolume &&
            musicMaxVolume == other.musicMaxVolume &&
            artBytes.contentEquals(other.artBytes)
    }

    override fun hashCode(): Int {
        var result = hasNotificationAccess.hashCode()
        result = 31 * result + isPlaying.hashCode()
        result = 31 * result + title.hashCode()
        result = 31 * result + artist.hashCode()
        result = 31 * result + album.hashCode()
        result = 31 * result + appPackage.hashCode()
        result = 31 * result + appLabel.hashCode()
        result = 31 * result + activeSessionCount
        result = 31 * result + musicVolume
        result = 31 * result + musicMaxVolume
        result = 31 * result + (artBytes?.contentHashCode() ?: 0)
        return result
    }
}

data class GattCharacteristicInfo(
    val serviceUuid: String,
    val uuid: String,
    val name: String,
    val properties: List<String>,
    val isReadable: Boolean,
    val isWritable: Boolean,
    val isNotifiable: Boolean,
    val descriptors: List<String>,
    val lastValueHex: String? = null,
    val lastValueUtf8: String? = null,
    val isSubscribed: Boolean = false,
    val isReadSafe: Boolean = false,
)

data class GattServiceInfo(
    val uuid: String,
    val name: String,
    val isPrimary: Boolean,
    val characteristics: List<GattCharacteristicInfo>,
)

data class GattDeviceInfo(
    val manufacturer: String? = null,
    val modelNumber: String? = null,
    val firmwareRevision: String? = null,
    val hardwareRevision: String? = null,
    val serialNumberMasked: String? = null,
)

data class GattSnapshot(
    val state: ConnectionState = ConnectionState.DISCONNECTED,
    val connectedAddress: String? = null,
    val mtuBytes: Int? = null,
    val rssiDbm: Int? = null,
    val services: List<GattServiceInfo> = emptyList(),
    val deviceInfo: GattDeviceInfo = GattDeviceInfo(),
    val lastError: String? = null,
    val isBusy: Boolean = false,
)

data class DiscoveredBleDevice(
    val name: String,
    val address: String,
    val rssiDbm: Int,
    val isJblTune770Nc: Boolean,
    val isLeAudioHint: Boolean,
    val isConnectable: Boolean,
    val advertisedUuids: List<String>,
    val lastSeenAt: Long,
)

data class DiscoverySnapshot(
    val isScanning: Boolean = false,
    val devices: List<DiscoveredBleDevice> = emptyList(),
    val lastError: String? = null,
    val scanElapsedSec: Int = 0,
)

data class CompanionAssociationInfo(
    val associationId: Int,
    val displayName: String,
    val macAddressUpper: String,
    val isPresent: Boolean,
)

data class CompanionSnapshot(
    val isSupported: Boolean = false,
    val associations: List<CompanionAssociationInfo> = emptyList(),
    val isObservingPresence: Boolean = false,
    val lastPresenceEvent: String = "Not observing",
    val lastEventAt: Long = 0L,
    val lastError: String? = null,
)

data class ParametricBand(
    val id: Int,
    val label: String,
    val freqHz: Float,
    val gainDb: Float,
    val minFreqHz: Float,
    val maxFreqHz: Float,
)

data class VerlynPreferences(
    val eqEnabled: Boolean = true,
    val preferTenBand: Boolean = true,
    val activePresetId: String = "balanced",
    val activeProfileId: String = "music",
    val preampDb: Float = 0f,
    val bassBoost: Float = 0.15f,
    val trebleTilt: Float = 0f,
    val vocalClarity: Float = 0f,
    val loudnessGainDb: Float = 0f,
    val virtualizerStrength: Float = 0f,
    val limiterEnabled: Boolean = true,
    val channelBalance: Float = 0f,
    val hapticsEnabled: Boolean = true,
    val smoothAnimations: Boolean = true,
    val autoConnectMonitor: Boolean = false,
    val foregroundServiceEnabled: Boolean = false,
    val lowBatteryThreshold: Int = 20,
    val lowBatteryAlertsEnabled: Boolean = true,
    val redactExports: Boolean = true,
    val eqScrollEnabled: Boolean = false,
    val eqScrollCooldownMs: Long = 1200L,
    val commandModeEnabled: Boolean = false,
    val longPressAction: ButtonAction = ButtonAction.SYSTEM_DEFAULT,
    val doublePressAction: ButtonAction = ButtonAction.SYSTEM_DEFAULT,
    val triplePressAction: ButtonAction = ButtonAction.SYSTEM_DEFAULT,
    val defaultPresetId: String = "balanced",
    val defaultProfileId: String = "music",
    val associatedDeviceAddress: String? = null,
    val associatedDeviceName: String? = null,
    val attachActiveSession: Boolean = true,
    val ancAssumedOnForEstimate: Boolean = true,
)

data class BatterySample(
    val id: Long = 0,
    val deviceAddressHash: String,
    val percent: Int,
    val isCharging: Boolean,
    val source: String,
    val timestamp: Long,
)

data class ConnectionEvent(
    val id: Long = 0,
    val deviceName: String,
    val maskedAddress: String,
    val eventType: String,
    val detail: String,
    val timestamp: Long,
)

data class GattLogEntry(
    val id: Long = 0,
    val serviceUuid: String,
    val charUuid: String,
    val operation: String,
    val hexPayload: String,
    val utf8Preview: String,
    val timestamp: Long,
)

data class AutomationRule(
    val id: Long = 0,
    val name: String,
    val triggerType: AutomationTrigger,
    val triggerValue: String,
    val actionProfileId: String,
    val restoreOnStop: Boolean,
    val enabled: Boolean,
)
