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
        val WIDGET_DEFAULT_TOPIC_ID = stringPreferencesKey("widget_default_topic_id")
        val WIDGET_THEME_MODE = stringPreferencesKey("widget_theme_mode") // "Light", "Dark", "Adaptive"
        val WIDGET_SHOW_BADGE = booleanPreferencesKey("widget_show_badge")
        val WIDGET_NOTES_COUNT = intPreferencesKey("widget_notes_count")
        val WIDGET_COMPACT = booleanPreferencesKey("widget_compact")
        val WIDGET_QUICK_ADD = booleanPreferencesKey("widget_quick_add")
    }

    val themeFlow: Flow<String> = context.dataStore.data.map { it[THEME] ?: "System" }
    val dynamicColorFlow: Flow<Boolean> = context.dataStore.data.map { it[DYNAMIC_COLOR] ?: false }
    val fontSizeFlow: Flow<Float> = context.dataStore.data.map { it[FONT_SIZE] ?: 15f }
    val compactModeFlow: Flow<Boolean> = context.dataStore.data.map { it[COMPACT_MODE] ?: false }
    val oppositeSideEnabledFlow: Flow<Boolean> = context.dataStore.data.map { it[OPPOSITE_SIDE_ENABLED] ?: false }
    val languageFlow: Flow<String> = context.dataStore.data.map { it[LANGUAGE_TAG] ?: "" }
    val widgetDefaultTopicIdFlow: Flow<String> = context.dataStore.data.map { it[WIDGET_DEFAULT_TOPIC_ID] ?: "" }
    val widgetThemeModeFlow: Flow<String> = context.dataStore.data.map { it[WIDGET_THEME_MODE] ?: "Adaptive" }
    val widgetShowBadgeFlow: Flow<Boolean> = context.dataStore.data.map { it[WIDGET_SHOW_BADGE] ?: true }
    val widgetNotesCountFlow: Flow<Int> = context.dataStore.data.map { it[WIDGET_NOTES_COUNT] ?: 3 }
    val widgetCompactFlow: Flow<Boolean> = context.dataStore.data.map { it[WIDGET_COMPACT] ?: false }
    val widgetQuickAddFlow: Flow<Boolean> = context.dataStore.data.map { it[WIDGET_QUICK_ADD] ?: true }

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
    suspend fun setWidgetDefaultTopicId(topicId: String) {
        context.dataStore.edit { it[WIDGET_DEFAULT_TOPIC_ID] = topicId }
    }
    suspend fun setWidgetThemeMode(mode: String) {
        context.dataStore.edit { it[WIDGET_THEME_MODE] = mode }
    }
    suspend fun setWidgetShowBadge(enabled: Boolean) {
        context.dataStore.edit { it[WIDGET_SHOW_BADGE] = enabled }
    }
    suspend fun setWidgetNotesCount(count: Int) {
        context.dataStore.edit { it[WIDGET_NOTES_COUNT] = count }
    }
    suspend fun setWidgetCompact(enabled: Boolean) {
        context.dataStore.edit { it[WIDGET_COMPACT] = enabled }
    }
    suspend fun setWidgetQuickAdd(enabled: Boolean) {
        context.dataStore.edit { it[WIDGET_QUICK_ADD] = enabled }
    }
}
