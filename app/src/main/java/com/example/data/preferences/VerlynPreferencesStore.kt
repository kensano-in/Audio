package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.ButtonAction
import com.example.domain.model.VerlynPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.verlynDataStore: DataStore<Preferences> by preferencesDataStore(name = "verlyn_prefs")

class VerlynPreferencesStore(private val context: Context) {

    private object Keys {
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val PREFER_TEN_BAND = booleanPreferencesKey("prefer_ten_band")
        val ACTIVE_PRESET_ID = stringPreferencesKey("active_preset_id")
        val ACTIVE_PROFILE_ID = stringPreferencesKey("active_profile_id")
        val PREAMP_DB = floatPreferencesKey("preamp_db")
        val BASS_BOOST = floatPreferencesKey("bass_boost")
        val TREBLE_TILT = floatPreferencesKey("treble_tilt")
        val VOCAL_CLARITY = floatPreferencesKey("vocal_clarity")
        val LOUDNESS_GAIN_DB = floatPreferencesKey("loudness_gain_db")
        val VIRTUALIZER_STRENGTH = floatPreferencesKey("virtualizer_strength")
        val LIMITER_ENABLED = booleanPreferencesKey("limiter_enabled")
        val CHANNEL_BALANCE = floatPreferencesKey("channel_balance")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val SMOOTH_ANIMATIONS = booleanPreferencesKey("smooth_animations")
        val AUTO_CONNECT_MONITOR = booleanPreferencesKey("auto_connect_monitor")
        val FOREGROUND_SERVICE_ENABLED = booleanPreferencesKey("foreground_service_enabled")
        val LOW_BATTERY_THRESHOLD = intPreferencesKey("low_battery_threshold")
        val LOW_BATTERY_ALERTS_ENABLED = booleanPreferencesKey("low_battery_alerts_enabled")
        val REDACT_EXPORTS = booleanPreferencesKey("redact_exports")
        val EQ_SCROLL_ENABLED = booleanPreferencesKey("eq_scroll_enabled")
        val EQ_SCROLL_COOLDOWN_MS = longPreferencesKey("eq_scroll_cooldown_ms")
        val COMMAND_MODE_ENABLED = booleanPreferencesKey("command_mode_enabled")
        val LONG_PRESS_ACTION = stringPreferencesKey("long_press_action")
        val DOUBLE_PRESS_ACTION = stringPreferencesKey("double_press_action")
        val TRIPLE_PRESS_ACTION = stringPreferencesKey("triple_press_action")
        val DEFAULT_PRESET_ID = stringPreferencesKey("default_preset_id")
        val DEFAULT_PROFILE_ID = stringPreferencesKey("default_profile_id")
        val ASSOCIATED_DEVICE_ADDRESS = stringPreferencesKey("associated_device_address")
        val ASSOCIATED_DEVICE_NAME = stringPreferencesKey("associated_device_name")
        val ATTACH_ACTIVE_SESSION = booleanPreferencesKey("attach_active_session")
        val ANC_ASSUMED_ON = booleanPreferencesKey("anc_assumed_on_for_estimate")
    }

    val preferences: Flow<VerlynPreferences> = context.verlynDataStore.data
        .catch { e ->
            if (e is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw e
        }
        .map { prefs ->
            VerlynPreferences(
                eqEnabled = prefs[Keys.EQ_ENABLED] ?: true,
                preferTenBand = prefs[Keys.PREFER_TEN_BAND] ?: true,
                activePresetId = prefs[Keys.ACTIVE_PRESET_ID] ?: "balanced",
                activeProfileId = prefs[Keys.ACTIVE_PROFILE_ID] ?: "music",
                preampDb = prefs[Keys.PREAMP_DB] ?: 0f,
                bassBoost = prefs[Keys.BASS_BOOST] ?: 0.15f,
                trebleTilt = prefs[Keys.TREBLE_TILT] ?: 0f,
                vocalClarity = prefs[Keys.VOCAL_CLARITY] ?: 0f,
                loudnessGainDb = prefs[Keys.LOUDNESS_GAIN_DB] ?: 0f,
                virtualizerStrength = prefs[Keys.VIRTUALIZER_STRENGTH] ?: 0f,
                limiterEnabled = prefs[Keys.LIMITER_ENABLED] ?: true,
                channelBalance = prefs[Keys.CHANNEL_BALANCE] ?: 0f,
                hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
                smoothAnimations = prefs[Keys.SMOOTH_ANIMATIONS] ?: true,
                autoConnectMonitor = prefs[Keys.AUTO_CONNECT_MONITOR] ?: false,
                foregroundServiceEnabled = prefs[Keys.FOREGROUND_SERVICE_ENABLED] ?: false,
                lowBatteryThreshold = prefs[Keys.LOW_BATTERY_THRESHOLD] ?: 20,
                lowBatteryAlertsEnabled = prefs[Keys.LOW_BATTERY_ALERTS_ENABLED] ?: true,
                redactExports = prefs[Keys.REDACT_EXPORTS] ?: true,
                eqScrollEnabled = prefs[Keys.EQ_SCROLL_ENABLED] ?: false,
                eqScrollCooldownMs = prefs[Keys.EQ_SCROLL_COOLDOWN_MS] ?: 1200L,
                commandModeEnabled = prefs[Keys.COMMAND_MODE_ENABLED] ?: false,
                longPressAction = parseAction(prefs[Keys.LONG_PRESS_ACTION]),
                doublePressAction = parseAction(prefs[Keys.DOUBLE_PRESS_ACTION]),
                triplePressAction = parseAction(prefs[Keys.TRIPLE_PRESS_ACTION]),
                defaultPresetId = prefs[Keys.DEFAULT_PRESET_ID] ?: "balanced",
                defaultProfileId = prefs[Keys.DEFAULT_PROFILE_ID] ?: "music",
                associatedDeviceAddress = prefs[Keys.ASSOCIATED_DEVICE_ADDRESS],
                associatedDeviceName = prefs[Keys.ASSOCIATED_DEVICE_NAME],
                attachActiveSession = prefs[Keys.ATTACH_ACTIVE_SESSION] ?: true,
                ancAssumedOnForEstimate = prefs[Keys.ANC_ASSUMED_ON] ?: true,
            )
        }

    suspend fun update(transform: (VerlynPreferences) -> VerlynPreferences) {
        context.verlynDataStore.edit { prefs ->
            val current = VerlynPreferences(
                eqEnabled = prefs[Keys.EQ_ENABLED] ?: true,
                preferTenBand = prefs[Keys.PREFER_TEN_BAND] ?: true,
                activePresetId = prefs[Keys.ACTIVE_PRESET_ID] ?: "balanced",
                activeProfileId = prefs[Keys.ACTIVE_PROFILE_ID] ?: "music",
                preampDb = prefs[Keys.PREAMP_DB] ?: 0f,
                bassBoost = prefs[Keys.BASS_BOOST] ?: 0.15f,
                trebleTilt = prefs[Keys.TREBLE_TILT] ?: 0f,
                vocalClarity = prefs[Keys.VOCAL_CLARITY] ?: 0f,
                loudnessGainDb = prefs[Keys.LOUDNESS_GAIN_DB] ?: 0f,
                virtualizerStrength = prefs[Keys.VIRTUALIZER_STRENGTH] ?: 0f,
                limiterEnabled = prefs[Keys.LIMITER_ENABLED] ?: true,
                channelBalance = prefs[Keys.CHANNEL_BALANCE] ?: 0f,
                hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
                smoothAnimations = prefs[Keys.SMOOTH_ANIMATIONS] ?: true,
                autoConnectMonitor = prefs[Keys.AUTO_CONNECT_MONITOR] ?: false,
                foregroundServiceEnabled = prefs[Keys.FOREGROUND_SERVICE_ENABLED] ?: false,
                lowBatteryThreshold = prefs[Keys.LOW_BATTERY_THRESHOLD] ?: 20,
                lowBatteryAlertsEnabled = prefs[Keys.LOW_BATTERY_ALERTS_ENABLED] ?: true,
                redactExports = prefs[Keys.REDACT_EXPORTS] ?: true,
                eqScrollEnabled = prefs[Keys.EQ_SCROLL_ENABLED] ?: false,
                eqScrollCooldownMs = prefs[Keys.EQ_SCROLL_COOLDOWN_MS] ?: 1200L,
                commandModeEnabled = prefs[Keys.COMMAND_MODE_ENABLED] ?: false,
                longPressAction = parseAction(prefs[Keys.LONG_PRESS_ACTION]),
                doublePressAction = parseAction(prefs[Keys.DOUBLE_PRESS_ACTION]),
                triplePressAction = parseAction(prefs[Keys.TRIPLE_PRESS_ACTION]),
                defaultPresetId = prefs[Keys.DEFAULT_PRESET_ID] ?: "balanced",
                defaultProfileId = prefs[Keys.DEFAULT_PROFILE_ID] ?: "music",
                associatedDeviceAddress = prefs[Keys.ASSOCIATED_DEVICE_ADDRESS],
                associatedDeviceName = prefs[Keys.ASSOCIATED_DEVICE_NAME],
                attachActiveSession = prefs[Keys.ATTACH_ACTIVE_SESSION] ?: true,
                ancAssumedOnForEstimate = prefs[Keys.ANC_ASSUMED_ON] ?: true,
            )
            val next = transform(current)
            prefs[Keys.EQ_ENABLED] = next.eqEnabled
            prefs[Keys.PREFER_TEN_BAND] = next.preferTenBand
            prefs[Keys.ACTIVE_PRESET_ID] = next.activePresetId
            prefs[Keys.ACTIVE_PROFILE_ID] = next.activeProfileId
            prefs[Keys.PREAMP_DB] = next.preampDb
            prefs[Keys.BASS_BOOST] = next.bassBoost
            prefs[Keys.TREBLE_TILT] = next.trebleTilt
            prefs[Keys.VOCAL_CLARITY] = next.vocalClarity
            prefs[Keys.LOUDNESS_GAIN_DB] = next.loudnessGainDb
            prefs[Keys.VIRTUALIZER_STRENGTH] = next.virtualizerStrength
            prefs[Keys.LIMITER_ENABLED] = next.limiterEnabled
            prefs[Keys.CHANNEL_BALANCE] = next.channelBalance
            prefs[Keys.HAPTICS_ENABLED] = next.hapticsEnabled
            prefs[Keys.SMOOTH_ANIMATIONS] = next.smoothAnimations
            prefs[Keys.AUTO_CONNECT_MONITOR] = next.autoConnectMonitor
            prefs[Keys.FOREGROUND_SERVICE_ENABLED] = next.foregroundServiceEnabled
            prefs[Keys.LOW_BATTERY_THRESHOLD] = next.lowBatteryThreshold
            prefs[Keys.LOW_BATTERY_ALERTS_ENABLED] = next.lowBatteryAlertsEnabled
            prefs[Keys.REDACT_EXPORTS] = next.redactExports
            prefs[Keys.EQ_SCROLL_ENABLED] = next.eqScrollEnabled
            prefs[Keys.EQ_SCROLL_COOLDOWN_MS] = next.eqScrollCooldownMs
            prefs[Keys.COMMAND_MODE_ENABLED] = next.commandModeEnabled
            prefs[Keys.LONG_PRESS_ACTION] = next.longPressAction.name
            prefs[Keys.DOUBLE_PRESS_ACTION] = next.doublePressAction.name
            prefs[Keys.TRIPLE_PRESS_ACTION] = next.triplePressAction.name
            prefs[Keys.DEFAULT_PRESET_ID] = next.defaultPresetId
            prefs[Keys.DEFAULT_PROFILE_ID] = next.defaultProfileId
            if (next.associatedDeviceAddress != null) {
                prefs[Keys.ASSOCIATED_DEVICE_ADDRESS] = next.associatedDeviceAddress
            } else {
                prefs.remove(Keys.ASSOCIATED_DEVICE_ADDRESS)
            }
            if (next.associatedDeviceName != null) {
                prefs[Keys.ASSOCIATED_DEVICE_NAME] = next.associatedDeviceName
            } else {
                prefs.remove(Keys.ASSOCIATED_DEVICE_NAME)
            }
            prefs[Keys.ATTACH_ACTIVE_SESSION] = next.attachActiveSession
            prefs[Keys.ANC_ASSUMED_ON] = next.ancAssumedOnForEstimate
        }
    }

    suspend fun resetAll() {
        context.verlynDataStore.edit { it.clear() }
    }

    private fun parseAction(raw: String?): ButtonAction =
        raw?.let { name -> ButtonAction.entries.firstOrNull { it.name == name } } ?: ButtonAction.SYSTEM_DEFAULT
}
