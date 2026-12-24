package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.qibrooSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "qibroo_settings"
)

class SettingsStore(private val context: Context) {

    private object Keys {
        val GLASS_ENABLED = booleanPreferencesKey("glass_enabled")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val SEARCH_ENGINE_ID = stringPreferencesKey("search_engine_id")
        val UI_STYLE_ID = stringPreferencesKey("ui_style_id")
    }

    val settingsFlow: Flow<BrowserSettings> = context.qibrooSettingsDataStore.data.map { prefs ->
        BrowserSettings(
            glassEnabled = prefs[Keys.GLASS_ENABLED] ?: true,
            darkMode = prefs[Keys.DARK_MODE] ?: false,
            searchEngineId = prefs[Keys.SEARCH_ENGINE_ID] ?: SearchEngineOption.GOOGLE.id,
            uiStyleId = prefs[Keys.UI_STYLE_ID] ?: QibrooUiStyle.PRISM.id
        )
    }

    suspend fun setGlassEnabled(enabled: Boolean) {
        context.qibrooSettingsDataStore.edit { it[Keys.GLASS_ENABLED] = enabled }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.qibrooSettingsDataStore.edit { prefs ->
            prefs[Keys.DARK_MODE] = enabled
        }
    }

    suspend fun setSearchEngine(engineId: String) {
        context.qibrooSettingsDataStore.edit { it[Keys.SEARCH_ENGINE_ID] = engineId }
    }

    suspend fun setUiStyle(styleId: String) {
        context.qibrooSettingsDataStore.edit { it[Keys.UI_STYLE_ID] = styleId }
    }
}
