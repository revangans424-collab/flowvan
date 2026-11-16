package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.vanFlowDataStore: DataStore<Preferences> by preferencesDataStore(name = "vanflow_prefs")

data class BrowserBookmark(
    val title: String,
    val url: String
)

data class OverlaySettings(
    val bubbleSizeDp: Float = 56f,
    val bubbleOpacity: Float = 0.92f,
    val snapToEdge: Boolean = true,
    val accentHex: String = "#38BDF8",
    val targetLanguage: String = "Indonesian",
    val pinnedPackages: List<String> = emptyList(),
    val clickIntervalMs: Long = 350L,
    val darkTheme: Boolean = true,
    val bubbleStyle: String = "BUBBLE",
    val edgeWidthDp: Float = 8f,
    val edgeHeightDp: Float = 68f,
    val bubbleDoubleTapAction: String = "CROP_TO_AI",
    val bubbleLongPressAction: String = "HIDE_BUBBLE",
    val customBookmarks: List<BrowserBookmark> = emptyList()
)

class VanFlowPreferences(context: Context) {
    private val dataStore = context.applicationContext.vanFlowDataStore

    private object Keys {
        val BUBBLE_SIZE = floatPreferencesKey("bubble_size_dp")
        val BUBBLE_OPACITY = floatPreferencesKey("bubble_opacity")
        val SNAP_TO_EDGE = booleanPreferencesKey("snap_to_edge")
        val ACCENT_HEX = stringPreferencesKey("accent_hex")
        val TARGET_LANG = stringPreferencesKey("target_language")
        val PINNED_PACKAGES = stringPreferencesKey("pinned_packages_csv")
        val CLICK_INTERVAL_MS = longPreferencesKey("click_interval_ms")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val BUBBLE_STYLE = stringPreferencesKey("bubble_style")
        val EDGE_WIDTH = floatPreferencesKey("edge_width_dp")
        val EDGE_HEIGHT = floatPreferencesKey("edge_height_dp")
        val DOUBLE_TAP_ACTION = stringPreferencesKey("bubble_double_tap_action")
        val LONG_PRESS_ACTION = stringPreferencesKey("bubble_long_press_action")
        val CUSTOM_BOOKMARKS = stringPreferencesKey("custom_bookmarks_csv")
    }

    val settingsFlow: Flow<OverlaySettings> = dataStore.data.map { prefs ->
        val rawPins = prefs[Keys.PINNED_PACKAGES].orEmpty()
        val rawBookmarks = prefs[Keys.CUSTOM_BOOKMARKS].orEmpty()
        val parsedBookmarks = rawBookmarks.split(";;").mapNotNull { entry ->
            val parts = entry.split("|", limit = 2)
            if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                BrowserBookmark(parts[0], parts[1])
            } else null
        }
        OverlaySettings(
            bubbleSizeDp = prefs[Keys.BUBBLE_SIZE] ?: 56f,
            bubbleOpacity = prefs[Keys.BUBBLE_OPACITY] ?: 0.92f,
            snapToEdge = prefs[Keys.SNAP_TO_EDGE] ?: true,
            accentHex = prefs[Keys.ACCENT_HEX] ?: "#38BDF8",
            targetLanguage = prefs[Keys.TARGET_LANG] ?: "Indonesian",
            pinnedPackages = rawPins.split(",").filter { it.isNotBlank() },
            clickIntervalMs = prefs[Keys.CLICK_INTERVAL_MS] ?: 350L,
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            bubbleStyle = prefs[Keys.BUBBLE_STYLE] ?: "BUBBLE",
            edgeWidthDp = prefs[Keys.EDGE_WIDTH] ?: 8f,
            edgeHeightDp = prefs[Keys.EDGE_HEIGHT] ?: 68f,
            bubbleDoubleTapAction = prefs[Keys.DOUBLE_TAP_ACTION] ?: "CROP_TO_AI",
            bubbleLongPressAction = prefs[Keys.LONG_PRESS_ACTION] ?: "HIDE_BUBBLE",
            customBookmarks = parsedBookmarks
        )
    }

    suspend fun updateBubbleSize(sizeDp: Float) {
        dataStore.edit { it[Keys.BUBBLE_SIZE] = sizeDp.coerceIn(42f, 76f) }
    }

    suspend fun updateBubbleOpacity(opacity: Float) {
        dataStore.edit { it[Keys.BUBBLE_OPACITY] = opacity.coerceIn(0.35f, 1.0f) }
    }

    suspend fun updateSnapToEdge(enabled: Boolean) {
        dataStore.edit { it[Keys.SNAP_TO_EDGE] = enabled }
    }

    suspend fun updateAccentHex(hex: String) {
        dataStore.edit { it[Keys.ACCENT_HEX] = hex }
    }

    suspend fun updateTargetLanguage(lang: String) {
        dataStore.edit { it[Keys.TARGET_LANG] = lang }
    }

    suspend fun togglePinnedPackage(packageName: String) {
        dataStore.edit { prefs ->
            val current = prefs[Keys.PINNED_PACKAGES]
                .orEmpty()
                .split(",")
                .filter { it.isNotBlank() }
                .toMutableList()
            if (current.contains(packageName)) {
                current.remove(packageName)
            } else {
                current.add(packageName)
            }
            prefs[Keys.PINNED_PACKAGES] = current.joinToString(",")
        }
    }

    suspend fun updateClickInterval(ms: Long) {
        dataStore.edit { it[Keys.CLICK_INTERVAL_MS] = ms.coerceIn(50L, 10_000L) }
    }

    suspend fun updateDarkTheme(dark: Boolean) {
        dataStore.edit { it[Keys.DARK_THEME] = dark }
    }

    suspend fun updateBubbleStyle(style: String) {
        dataStore.edit { it[Keys.BUBBLE_STYLE] = style }
    }

    suspend fun updateEdgeWidth(widthDp: Float) {
        dataStore.edit { it[Keys.EDGE_WIDTH] = widthDp.coerceIn(4f, 20f) }
    }

    suspend fun updateEdgeHeight(heightDp: Float) {
        dataStore.edit { it[Keys.EDGE_HEIGHT] = heightDp.coerceIn(36f, 140f) }
    }

    suspend fun updateBubbleDoubleTapAction(action: String) {
        dataStore.edit { it[Keys.DOUBLE_TAP_ACTION] = action }
    }

    suspend fun updateBubbleLongPressAction(action: String) {
        dataStore.edit { it[Keys.LONG_PRESS_ACTION] = action }
    }

    suspend fun toggleCustomBookmark(title: String, url: String) {
        dataStore.edit { prefs ->
            val cleanTitle = title.replace("|", " ").replace(";;", " ").trim().take(20).ifEmpty { "Bookmark" }
            val cleanUrl = url.replace("|", "").replace(";;", "").trim()
            if (cleanUrl.isBlank()) return@edit
            val existing = prefs[Keys.CUSTOM_BOOKMARKS].orEmpty()
                .split(";;")
                .mapNotNull { entry ->
                    val parts = entry.split("|", limit = 2)
                    if (parts.size == 2 && parts[1].isNotBlank()) parts[0] to parts[1] else null
                }
                .toMutableList()
            val matchIdx = existing.indexOfFirst { it.second.equals(cleanUrl, ignoreCase = true) }
            if (matchIdx >= 0) {
                existing.removeAt(matchIdx)
            } else {
                existing.add(0, cleanTitle to cleanUrl)
            }
            prefs[Keys.CUSTOM_BOOKMARKS] = existing.take(12).joinToString(";;") { "${it.first}|${it.second}" }
        }
    }
}
