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

data class OverlaySettings(
    val bubbleSizeDp: Float = 56f,
    val bubbleOpacity: Float = 0.92f,
    val snapToEdge: Boolean = true,
    val accentHex: String = "#38BDF8",
    val targetLanguage: String = "Indonesian",
    val pinnedPackages: List<String> = emptyList(),
    val clickIntervalMs: Long = 350L,
    val darkTheme: Boolean = true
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
    }

    val settingsFlow: Flow<OverlaySettings> = dataStore.data.map { prefs ->
        val rawPins = prefs[Keys.PINNED_PACKAGES].orEmpty()
        OverlaySettings(
            bubbleSizeDp = prefs[Keys.BUBBLE_SIZE] ?: 56f,
            bubbleOpacity = prefs[Keys.BUBBLE_OPACITY] ?: 0.92f,
            snapToEdge = prefs[Keys.SNAP_TO_EDGE] ?: true,
            accentHex = prefs[Keys.ACCENT_HEX] ?: "#38BDF8",
            targetLanguage = prefs[Keys.TARGET_LANG] ?: "Indonesian",
            pinnedPackages = rawPins.split(",").filter { it.isNotBlank() },
            clickIntervalMs = prefs[Keys.CLICK_INTERVAL_MS] ?: 350L,
            darkTheme = prefs[Keys.DARK_THEME] ?: true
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
}
