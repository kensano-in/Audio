package com.example.core.common

import com.example.domain.model.EqPreset
import com.example.domain.model.VerlynPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

object VerlynJsonSerializer {

    fun exportPreset(preset: EqPreset): String {
        val obj = JSONObject()
        obj.put("schema", "verlyn.eq_preset.v1")
        obj.put("name", preset.name)
        obj.put("bandCount", preset.bandCount)
        obj.put("gainsDb", JSONArray(preset.gainsDb.map { it.toDouble() }))
        obj.put("preampDb", preset.preampDb.toDouble())
        obj.put("bassBoost", preset.bassBoost.toDouble())
        obj.put("loudnessGainDb", preset.loudnessGainDb.toDouble())
        obj.put("virtualizerStrength", preset.virtualizerStrength.toDouble())
        return obj.toString(2)
    }

    fun importPreset(rawJson: String): Result<EqPreset> = runCatching {
        val obj = JSONObject(rawJson.trim())
        val name = obj.optString("name", "").trim()
        require(name.isNotEmpty() && name.length <= 40) { "Preset name must be 1-40 characters." }
        val arr = obj.getJSONArray("gainsDb")
        require(arr.length() == 5 || arr.length() == 10) { "Preset must have 5 or 10 EQ bands." }
        val gains = List(arr.length()) { i ->
            arr.getDouble(i).toFloat().coerceIn(-15f, 15f)
        }
        EqPreset(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            name = name,
            bandCount = gains.size,
            gainsDb = gains,
            preampDb = obj.optDouble("preampDb", 0.0).toFloat().coerceIn(-12f, 12f),
            bassBoost = obj.optDouble("bassBoost", 0.0).toFloat().coerceIn(0f, 1f),
            loudnessGainDb = obj.optDouble("loudnessGainDb", 0.0).toFloat().coerceIn(-6f, 6f),
            virtualizerStrength = obj.optDouble("virtualizerStrength", 0.0).toFloat().coerceIn(0f, 1f),
            isBuiltIn = false,
            updatedAt = System.currentTimeMillis(),
        )
    }

    fun exportSettings(prefs: VerlynPreferences): String {
        val obj = JSONObject()
        obj.put("schema", "verlyn.settings.v1")
        obj.put("eqEnabled", prefs.eqEnabled)
        obj.put("preferTenBand", prefs.preferTenBand)
        obj.put("defaultPresetId", prefs.defaultPresetId)
        obj.put("defaultProfileId", prefs.defaultProfileId)
        obj.put("hapticsEnabled", prefs.hapticsEnabled)
        obj.put("smoothAnimations", prefs.smoothAnimations)
        obj.put("autoConnectMonitor", prefs.autoConnectMonitor)
        obj.put("lowBatteryThreshold", prefs.lowBatteryThreshold)
        obj.put("lowBatteryAlertsEnabled", prefs.lowBatteryAlertsEnabled)
        obj.put("redactExports", prefs.redactExports)
        obj.put("eqScrollEnabled", prefs.eqScrollEnabled)
        obj.put("eqScrollCooldownMs", prefs.eqScrollCooldownMs)
        obj.put("commandModeEnabled", prefs.commandModeEnabled)
        obj.put("attachActiveSession", prefs.attachActiveSession)
        obj.put("ancAssumedOnForEstimate", prefs.ancAssumedOnForEstimate)
        return obj.toString(2)
    }

    fun importSettings(rawJson: String, current: VerlynPreferences): Result<VerlynPreferences> = runCatching {
        val obj = JSONObject(rawJson.trim())
        require(obj.optString("schema") == "verlyn.settings.v1") { "Unrecognized settings schema." }
        current.copy(
            eqEnabled = obj.optBoolean("eqEnabled", current.eqEnabled),
            preferTenBand = obj.optBoolean("preferTenBand", current.preferTenBand),
            defaultPresetId = obj.optString("defaultPresetId", current.defaultPresetId),
            defaultProfileId = obj.optString("defaultProfileId", current.defaultProfileId),
            hapticsEnabled = obj.optBoolean("hapticsEnabled", current.hapticsEnabled),
            smoothAnimations = obj.optBoolean("smoothAnimations", current.smoothAnimations),
            autoConnectMonitor = obj.optBoolean("autoConnectMonitor", current.autoConnectMonitor),
            lowBatteryThreshold = obj.optInt("lowBatteryThreshold", current.lowBatteryThreshold).coerceIn(5, 50),
            lowBatteryAlertsEnabled = obj.optBoolean("lowBatteryAlertsEnabled", current.lowBatteryAlertsEnabled),
            redactExports = obj.optBoolean("redactExports", current.redactExports),
            eqScrollEnabled = obj.optBoolean("eqScrollEnabled", current.eqScrollEnabled),
            eqScrollCooldownMs = obj.optLong("eqScrollCooldownMs", current.eqScrollCooldownMs).coerceIn(400L, 4000L),
            commandModeEnabled = obj.optBoolean("commandModeEnabled", current.commandModeEnabled),
            attachActiveSession = obj.optBoolean("attachActiveSession", current.attachActiveSession),
            ancAssumedOnForEstimate = obj.optBoolean("ancAssumedOnForEstimate", current.ancAssumedOnForEstimate),
        )
    }

    fun encodeGains(gains: List<Float>): String = JSONArray(gains.map { it.toDouble() }).toString()

    fun decodeGains(raw: String): List<Float> = runCatching {
        val arr = JSONArray(raw)
        List(arr.length()) { arr.getDouble(it).toFloat() }
    }.getOrDefault(List(10) { 0f })
}
