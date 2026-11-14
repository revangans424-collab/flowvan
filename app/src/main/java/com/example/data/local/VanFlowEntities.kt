package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "floating_notes")
data class FloatingNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val colorHex: String = "#1E293B",
    val isPinned: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "color_swatches")
data class ColorSwatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val hex: String,
    val rgb: String,
    val label: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "scan_records")
data class ScanRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // "QR", "DOC_PDF", "DOC_JPG"
    val title: String,
    val contentOrPath: String,
    val aiSummary: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "auto_clicker_profiles")
data class AutoClickerProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val mode: String, // "SINGLE", "MULTI", "SWIPE"
    val intervalMs: Long = 350L,
    val holdMs: Long = 50L,
    val repeatCount: Int = 0, // 0 = infinite until stopped
    val pointsJson: String = "[]",
    val updatedAt: Long = System.currentTimeMillis()
)
