package com.aikeychat.app.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.preferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

object SettingsDataStore {
    private val Context.dataStore by preferencesDataStore(name = "aikeychat_settings")

    private val THEME_KEY = stringPreferencesKey("theme_mode")
    private val FONT_SIZE_KEY = stringPreferencesKey("font_size")

    suspend fun Context.saveTheme(mode: String) {
        dataStore.edit { it[THEME_KEY] = mode }
    }

    fun Context.themeMode(): Flow<String> =
        dataStore.data.map { it[THEME_KEY] ?: "system" }

    suspend fun Context.saveFontSize(size: String) {
        dataStore.edit { it[FONT_SIZE_KEY] = size }
    }

    fun Context.fontSize(): Flow<String> =
        dataStore.data.map { it[FONT_SIZE_KEY] ?: "medium" }
}
