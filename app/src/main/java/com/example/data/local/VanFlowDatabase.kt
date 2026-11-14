package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        FloatingNoteEntity::class,
        ColorSwatchEntity::class,
        ScanRecordEntity::class,
        AutoClickerProfileEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class VanFlowDatabase : RoomDatabase() {
    abstract fun vanFlowDao(): VanFlowDao

    companion object {
        @Volatile
        private var INSTANCE: VanFlowDatabase? = null

        fun getInstance(context: Context): VanFlowDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    VanFlowDatabase::class.java,
                    "vanflow_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
