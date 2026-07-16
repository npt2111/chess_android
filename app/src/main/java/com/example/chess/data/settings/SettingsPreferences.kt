package com.example.chess.data.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.chess.model.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "settings_preferences")

class SettingsPreferences(
    context: Context
) {
    private val dataStore = context.applicationContext.settingsDataStore

    val soundEnabled: Flow<Boolean> =
        dataStore.data.map { preferences -> preferences[SOUND_ENABLED_KEY] ?: true }

    val selectedLanguage: Flow<AppLanguage> =
        dataStore.data.map { preferences ->
            AppLanguage.fromCode(preferences[APP_LANGUAGE_KEY])
        }

    suspend fun setSoundEnabled(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[SOUND_ENABLED_KEY] = enabled }
    }

    suspend fun setLanguage(language: AppLanguage) {
        dataStore.edit { preferences -> preferences[APP_LANGUAGE_KEY] = language.languageCode }
    }

    companion object {
        private val SOUND_ENABLED_KEY = booleanPreferencesKey("sound_enabled")
        private val APP_LANGUAGE_KEY = stringPreferencesKey("app_language")
    }
}
