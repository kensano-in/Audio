package com.example.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "eq_presets")
data class EqPresetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val bandCount: Int,
    val gainsJson: String,
    val preampDb: Float,
    val bassBoost: Float,
    val loudnessGainDb: Float,
    val virtualizerStrength: Float,
    val isBuiltIn: Boolean,
    val updatedAt: Long,
)

@Entity(tableName = "audio_profiles")
data class AudioProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val iconKey: String,
    val presetId: String,
    val bassStrength: Float,
    val loudnessGainDb: Float,
    val limiterEnabled: Boolean,
    val isBuiltIn: Boolean,
)

@Entity(tableName = "battery_samples")
data class BatterySampleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deviceAddressHash: String,
    val percent: Int,
    val isCharging: Boolean,
    val source: String,
    val timestamp: Long,
)

@Entity(tableName = "connection_events")
data class ConnectionEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deviceName: String,
    val maskedAddress: String,
    val eventType: String,
    val detail: String,
    val timestamp: Long,
)

@Entity(tableName = "gatt_logs")
data class GattLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val serviceUuid: String,
    val charUuid: String,
    val operation: String,
    val hexPayload: String,
    val utf8Preview: String,
    val timestamp: Long,
)

@Entity(tableName = "automation_rules")
data class AutomationRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val triggerType: String,
    val triggerValue: String,
    val actionProfileId: String,
    val restoreOnStop: Boolean,
    val enabled: Boolean,
)
