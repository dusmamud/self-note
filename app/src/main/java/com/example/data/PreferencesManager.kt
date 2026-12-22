package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "selfnotes_preferences")

class PreferencesManager(private val context: Context) {
    companion object {
        val THEME = stringPreferencesKey("theme") // "System", "Light", "Dark"
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val FONT_SIZE = floatPreferencesKey("font_size")
        val COMPACT_MODE = booleanPreferencesKey("compact_mode")
        val OPPOSITE_SIDE_ENABLED = booleanPreferencesKey("opposite_side_enabled")
        val LANGUAGE_TAG = stringPreferencesKey("language_tag")
    }

    val themeFlow: Flow<String> = context.dataStore.data.map { it[THEME] ?: "System" }
    val dynamicColorFlow: Flow<Boolean> = context.dataStore.data.map { it[DYNAMIC_COLOR] ?: false }
    val fontSizeFlow: Flow<Float> = context.dataStore.data.map { it[FONT_SIZE] ?: 15f }
    val compactModeFlow: Flow<Boolean> = context.dataStore.data.map { it[COMPACT_MODE] ?: false }
    val oppositeSideEnabledFlow: Flow<Boolean> = context.dataStore.data.map { it[OPPOSITE_SIDE_ENABLED] ?: false }
    val languageFlow: Flow<String> = context.dataStore.data.map { it[LANGUAGE_TAG] ?: "" }

    suspend fun setTheme(theme: String) {
        context.dataStore.edit { it[THEME] = theme }
    }
    suspend fun setDynamicColor(enabled: Boolean) {
        context.dataStore.edit { it[DYNAMIC_COLOR] = enabled }
    }
    suspend fun setFontSize(size: Float) {
        context.dataStore.edit { it[FONT_SIZE] = size }
    }
    suspend fun setCompactMode(enabled: Boolean) {
        context.dataStore.edit { it[COMPACT_MODE] = enabled }
    }
    suspend fun setOppositeSideEnabled(enabled: Boolean) {
        context.dataStore.edit { it[OPPOSITE_SIDE_ENABLED] = enabled }
    }
    suspend fun setLanguage(tag: String) {
        context.dataStore.edit { it[LANGUAGE_TAG] = tag }
    }
}
