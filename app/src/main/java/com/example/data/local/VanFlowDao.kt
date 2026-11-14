package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VanFlowDao {

    // Floating Notes
    @Query("SELECT * FROM floating_notes ORDER BY isPinned DESC, updatedAt DESC")
    fun observeNotes(): Flow<List<FloatingNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: FloatingNoteEntity): Long

    @Query("DELETE FROM floating_notes WHERE id = :id")
    suspend fun deleteNote(id: Long)

    // Color Swatches
    @Query("SELECT * FROM color_swatches ORDER BY createdAt DESC")
    fun observeSwatches(): Flow<List<ColorSwatchEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSwatch(swatch: ColorSwatchEntity): Long

    @Query("DELETE FROM color_swatches WHERE id = :id")
    suspend fun deleteSwatch(id: Long)

    // Scan Records
    @Query("SELECT * FROM scan_records ORDER BY createdAt DESC")
    fun observeScans(): Flow<List<ScanRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScan(record: ScanRecordEntity): Long

    @Query("UPDATE scan_records SET aiSummary = :summary WHERE id = :id")
    suspend fun updateScanSummary(id: Long, summary: String)

    @Query("DELETE FROM scan_records WHERE id = :id")
    suspend fun deleteScan(id: Long)

    // Auto Clicker Profiles
    @Query("SELECT * FROM auto_clicker_profiles ORDER BY updatedAt DESC")
    fun observeClickerProfiles(): Flow<List<AutoClickerProfileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertClickerProfile(profile: AutoClickerProfileEntity): Long

    @Query("DELETE FROM auto_clicker_profiles WHERE id = :id")
    suspend fun deleteClickerProfile(id: Long)
}
