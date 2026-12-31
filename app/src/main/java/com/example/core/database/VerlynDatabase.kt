package com.example.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        EqPresetEntity::class,
        AudioProfileEntity::class,
        BatterySampleEntity::class,
        ConnectionEventEntity::class,
        GattLogEntity::class,
        AutomationRuleEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class VerlynDatabase : RoomDatabase() {
    abstract fun eqPresetDao(): EqPresetDao
    abstract fun audioProfileDao(): AudioProfileDao
    abstract fun batterySampleDao(): BatterySampleDao
    abstract fun connectionEventDao(): ConnectionEventDao
    abstract fun gattLogDao(): GattLogDao
    abstract fun automationRuleDao(): AutomationRuleDao

    companion object {
        @Volatile
        private var instance: VerlynDatabase? = null

        fun getInstance(context: Context): VerlynDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    VerlynDatabase::class.java,
                    "verlyn_audio.db",
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
    }
}
