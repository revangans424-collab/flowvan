package com.example.data.repository

import android.content.Context
import com.example.data.local.AutoClickerProfileEntity
import com.example.data.local.ColorSwatchEntity
import com.example.data.local.FloatingNoteEntity
import com.example.data.local.ScanRecordEntity
import com.example.data.local.VanFlowDatabase
import com.example.data.preferences.OverlaySettings
import com.example.data.preferences.VanFlowPreferences
import kotlinx.coroutines.flow.Flow

class VanFlowRepository(context: Context) {
    private val dao = VanFlowDatabase.getInstance(context).vanFlowDao()
    private val prefs = VanFlowPreferences(context)

    val settings: Flow<OverlaySettings> = prefs.settingsFlow
    val notes: Flow<List<FloatingNoteEntity>> = dao.observeNotes()
    val swatches: Flow<List<ColorSwatchEntity>> = dao.observeSwatches()
    val scans: Flow<List<ScanRecordEntity>> = dao.observeScans()
    val clickerProfiles: Flow<List<AutoClickerProfileEntity>> = dao.observeClickerProfiles()

    suspend fun saveNote(note: FloatingNoteEntity): Long = dao.upsertNote(note)
    suspend fun deleteNote(id: Long) = dao.deleteNote(id)

    suspend fun saveSwatch(hex: String, rgb: String, label: String): Long =
        dao.insertSwatch(ColorSwatchEntity(hex = hex, rgb = rgb, label = label))
    suspend fun deleteSwatch(id: Long) = dao.deleteSwatch(id)

    suspend fun saveScan(record: ScanRecordEntity): Long = dao.insertScan(record)
    suspend fun updateScanSummary(id: Long, summary: String) = dao.updateScanSummary(id, summary)
    suspend fun deleteScan(id: Long) = dao.deleteScan(id)

    suspend fun saveClickerProfile(profile: AutoClickerProfileEntity): Long =
        dao.upsertClickerProfile(profile)
    suspend fun deleteClickerProfile(id: Long) = dao.deleteClickerProfile(id)

    suspend fun setBubbleSize(sizeDp: Float) = prefs.updateBubbleSize(sizeDp)
    suspend fun setBubbleOpacity(opacity: Float) = prefs.updateBubbleOpacity(opacity)
    suspend fun setSnapToEdge(enabled: Boolean) = prefs.updateSnapToEdge(enabled)
    suspend fun setAccentHex(hex: String) = prefs.updateAccentHex(hex)
    suspend fun setTargetLanguage(lang: String) = prefs.updateTargetLanguage(lang)
    suspend fun togglePinnedPackage(pkg: String) = prefs.togglePinnedPackage(pkg)
    suspend fun setClickInterval(ms: Long) = prefs.updateClickInterval(ms)
    suspend fun setDarkTheme(dark: Boolean) = prefs.updateDarkTheme(dark)
    suspend fun setBubbleStyle(style: String) = prefs.updateBubbleStyle(style)
    suspend fun setEdgeWidth(widthDp: Float) = prefs.updateEdgeWidth(widthDp)
    suspend fun setEdgeHeight(heightDp: Float) = prefs.updateEdgeHeight(heightDp)
    suspend fun setBubbleDoubleTapAction(action: String) = prefs.updateBubbleDoubleTapAction(action)
    suspend fun setBubbleLongPressAction(action: String) = prefs.updateBubbleLongPressAction(action)
    suspend fun toggleCustomBookmark(title: String, url: String) = prefs.toggleCustomBookmark(title, url)
}
