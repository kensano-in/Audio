package com.example.data.repository

import com.example.core.common.VerlynFormatters
import com.example.core.common.VerlynJsonSerializer
import com.example.core.database.AudioProfileEntity
import com.example.core.database.AutomationRuleEntity
import com.example.core.database.BatterySampleEntity
import com.example.core.database.ConnectionEventEntity
import com.example.core.database.EqPresetEntity
import com.example.core.database.GattLogEntity
import com.example.core.database.VerlynDatabase
import com.example.domain.model.AudioProfile
import com.example.domain.model.AutomationRule
import com.example.domain.model.AutomationTrigger
import com.example.domain.model.BatterySample
import com.example.domain.model.ConnectionEvent
import com.example.domain.model.EqPreset
import com.example.domain.model.GattLogEntry
import com.example.domain.model.PresetCatalog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class VerlynDataRepository(private val db: VerlynDatabase) {

    val presets: Flow<List<EqPreset>> = db.eqPresetDao().observeAll().map { rows ->
        rows.map { row ->
            EqPreset(
                id = row.id,
                name = row.name,
                bandCount = row.bandCount,
                gainsDb = VerlynJsonSerializer.decodeGains(row.gainsJson),
                preampDb = row.preampDb,
                bassBoost = row.bassBoost,
                loudnessGainDb = row.loudnessGainDb,
                virtualizerStrength = row.virtualizerStrength,
                isBuiltIn = row.isBuiltIn,
                updatedAt = row.updatedAt,
            )
        }
    }

    val profiles: Flow<List<AudioProfile>> = db.audioProfileDao().observeAll().map { rows ->
        rows.map { row ->
            AudioProfile(
                id = row.id,
                name = row.name,
                description = row.description,
                iconKey = row.iconKey,
                presetId = row.presetId,
                bassStrength = row.bassStrength,
                loudnessGainDb = row.loudnessGainDb,
                limiterEnabled = row.limiterEnabled,
                isBuiltIn = row.isBuiltIn,
            )
        }
    }

    val batteryHistory: Flow<List<BatterySample>> = db.batterySampleDao().observeRecent().map { rows ->
        rows.map { BatterySample(it.id, it.deviceAddressHash, it.percent, it.isCharging, it.source, it.timestamp) }
    }

    val connectionEvents: Flow<List<ConnectionEvent>> = db.connectionEventDao().observeRecent().map { rows ->
        rows.map { ConnectionEvent(it.id, it.deviceName, it.maskedAddress, it.eventType, it.detail, it.timestamp) }
    }

    val gattLogs: Flow<List<GattLogEntry>> = db.gattLogDao().observeRecent().map { rows ->
        rows.map { GattLogEntry(it.id, it.serviceUuid, it.charUuid, it.operation, it.hexPayload, it.utf8Preview, it.timestamp) }
    }

    val automationRules: Flow<List<AutomationRule>> = db.automationRuleDao().observeAll().map { rows ->
        rows.map { row ->
            AutomationRule(
                id = row.id,
                name = row.name,
                triggerType = AutomationTrigger.entries.firstOrNull { it.name == row.triggerType }
                    ?: AutomationTrigger.ON_CONNECT,
                triggerValue = row.triggerValue,
                actionProfileId = row.actionProfileId,
                restoreOnStop = row.restoreOnStop,
                enabled = row.enabled,
            )
        }
    }

    suspend fun ensureSeeded() {
        if (db.eqPresetDao().count() == 0) {
            db.eqPresetDao().upsertAll(
                PresetCatalog.builtInPresets.map { it.toEntity() },
            )
        }
        if (db.audioProfileDao().count() == 0) {
            db.audioProfileDao().upsertAll(
                PresetCatalog.builtInProfiles.map {
                    AudioProfileEntity(
                        id = it.id,
                        name = it.name,
                        description = it.description,
                        iconKey = it.iconKey,
                        presetId = it.presetId,
                        bassStrength = it.bassStrength,
                        loudnessGainDb = it.loudnessGainDb,
                        limiterEnabled = it.limiterEnabled,
                        isBuiltIn = it.isBuiltIn,
                    )
                },
            )
        }
    }

    suspend fun savePreset(preset: EqPreset) {
        db.eqPresetDao().upsert(preset.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    suspend fun createCustomPreset(name: String, gains: List<Float>, preampDb: Float, bass: Float, loudness: Float, virt: Float): EqPreset {
        val created = EqPreset(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            name = name.trim().take(40),
            bandCount = gains.size,
            gainsDb = gains,
            preampDb = preampDb,
            bassBoost = bass,
            loudnessGainDb = loudness,
            virtualizerStrength = virt,
            isBuiltIn = false,
            updatedAt = System.currentTimeMillis(),
        )
        db.eqPresetDao().upsert(created.toEntity())
        return created
    }

    suspend fun renameCustomPreset(preset: EqPreset, newName: String) {
        if (preset.isBuiltIn) return
        savePreset(preset.copy(name = newName.trim().take(40)))
    }

    suspend fun duplicatePreset(preset: EqPreset): EqPreset =
        createCustomPreset(
            name = "${preset.name} Copy".take(40),
            gains = preset.gainsDb,
            preampDb = preset.preampDb,
            bass = preset.bassBoost,
            loudness = preset.loudnessGainDb,
            virt = preset.virtualizerStrength,
        )

    suspend fun deleteCustomPreset(id: String) {
        db.eqPresetDao().deleteCustom(id)
    }

    suspend fun recordBatterySample(address: String, percent: Int, isCharging: Boolean, source: String) {
        if (percent !in 0..100) return
        val hash = if (address.isBlank()) "unknown" else VerlynFormatters.hashAddress(address)
        db.batterySampleDao().insert(
            BatterySampleEntity(
                deviceAddressHash = hash,
                percent = percent,
                isCharging = isCharging,
                source = source,
                timestamp = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun recordConnectionEvent(deviceName: String, address: String, eventType: String, detail: String, redact: Boolean) {
        db.connectionEventDao().insert(
            ConnectionEventEntity(
                deviceName = deviceName,
                maskedAddress = VerlynFormatters.maskMacAddress(address, redact),
                eventType = eventType,
                detail = detail,
                timestamp = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun recordGattLog(serviceUuid: String, charUuid: String, operation: String, hex: String, utf8: String) {
        db.gattLogDao().insert(
            GattLogEntity(
                serviceUuid = serviceUuid,
                charUuid = charUuid,
                operation = operation,
                hexPayload = hex,
                utf8Preview = utf8,
                timestamp = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun addAutomationRule(
        name: String,
        trigger: AutomationTrigger,
        triggerValue: String,
        profileId: String,
        restoreOnStop: Boolean,
    ) {
        db.automationRuleDao().upsert(
            AutomationRuleEntity(
                name = name.trim().take(48),
                triggerType = trigger.name,
                triggerValue = triggerValue.trim(),
                actionProfileId = profileId,
                restoreOnStop = restoreOnStop,
                enabled = true,
            ),
        )
    }

    suspend fun toggleAutomationRule(id: Long, enabled: Boolean) {
        db.automationRuleDao().setEnabled(id, enabled)
    }

    suspend fun deleteAutomationRule(id: Long) {
        db.automationRuleDao().deleteById(id)
    }

    suspend fun clearTelemetryHistory() {
        db.batterySampleDao().clearAll()
        db.connectionEventDao().clearAll()
        db.gattLogDao().clearAll()
    }

    private fun EqPreset.toEntity(): EqPresetEntity = EqPresetEntity(
        id = id,
        name = name,
        bandCount = bandCount,
        gainsJson = VerlynJsonSerializer.encodeGains(gainsDb),
        preampDb = preampDb,
        bassBoost = bassBoost,
        loudnessGainDb = loudnessGainDb,
        virtualizerStrength = virtualizerStrength,
        isBuiltIn = isBuiltIn,
        updatedAt = updatedAt,
    )
}
