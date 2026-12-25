package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "daruyad_settings")

data class AppPreferences(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val defaultSnoozeMinutes: Int = 10,
    val lowStockNotifications: Boolean = true,
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DEFAULT_SNOOZE = intPreferencesKey("default_snooze_minutes")
        val LOW_STOCK_NOTIFY = booleanPreferencesKey("low_stock_notifications")
    }

    val preferences: Flow<AppPreferences> = context.settingsDataStore.data.map { prefs ->
        val mode = prefs[Keys.THEME_MODE]?.let { name ->
            runCatching { AppThemeMode.valueOf(name) }.getOrNull()
        } ?: AppThemeMode.SYSTEM
        AppPreferences(
            themeMode = mode,
            defaultSnoozeMinutes = prefs[Keys.DEFAULT_SNOOZE] ?: 10,
            lowStockNotifications = prefs[Keys.LOW_STOCK_NOTIFY] ?: true,
        )
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDefaultSnoozeMinutes(minutes: Int) {
        context.settingsDataStore.edit { it[Keys.DEFAULT_SNOOZE] = minutes.coerceIn(1, 60) }
    }

    suspend fun setLowStockNotifications(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.LOW_STOCK_NOTIFY] = enabled }
    }
}
