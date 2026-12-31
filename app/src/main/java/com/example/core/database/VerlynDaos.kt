package com.example.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface EqPresetDao {
    @Query("SELECT * FROM eq_presets ORDER BY isBuiltIn DESC, updatedAt DESC")
    fun observeAll(): Flow<List<EqPresetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(presets: List<EqPresetEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(preset: EqPresetEntity)

    @Query("DELETE FROM eq_presets WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteCustom(id: String)

    @Query("SELECT COUNT(*) FROM eq_presets")
    suspend fun count(): Int
}

@Dao
interface AudioProfileDao {
    @Query("SELECT * FROM audio_profiles ORDER BY isBuiltIn DESC, name ASC")
    fun observeAll(): Flow<List<AudioProfileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(profiles: List<AudioProfileEntity>)

    @Query("SELECT COUNT(*) FROM audio_profiles")
    suspend fun count(): Int
}

@Dao
interface BatterySampleDao {
    @Query("SELECT * FROM battery_samples ORDER BY timestamp DESC LIMIT 120")
    fun observeRecent(): Flow<List<BatterySampleEntity>>

    @Insert
    suspend fun insert(sample: BatterySampleEntity)

    @Query("DELETE FROM battery_samples")
    suspend fun clearAll()
}

@Dao
interface ConnectionEventDao {
    @Query("SELECT * FROM connection_events ORDER BY timestamp DESC LIMIT 100")
    fun observeRecent(): Flow<List<ConnectionEventEntity>>

    @Insert
    suspend fun insert(event: ConnectionEventEntity)

    @Query("DELETE FROM connection_events")
    suspend fun clearAll()
}

@Dao
interface GattLogDao {
    @Query("SELECT * FROM gatt_logs ORDER BY timestamp DESC LIMIT 200")
    fun observeRecent(): Flow<List<GattLogEntity>>

    @Insert
    suspend fun insert(entry: GattLogEntity)

    @Query("DELETE FROM gatt_logs")
    suspend fun clearAll()
}

@Dao
interface AutomationRuleDao {
    @Query("SELECT * FROM automation_rules ORDER BY id DESC")
    fun observeAll(): Flow<List<AutomationRuleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rule: AutomationRuleEntity)

    @Query("UPDATE automation_rules SET enabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean)

    @Query("DELETE FROM automation_rules WHERE id = :id")
    suspend fun deleteById(id: Long)
}
