package com.example.chess.data.settings

import com.example.chess.model.AppLanguage
import kotlinx.coroutines.flow.Flow

class SettingsRepository(
    private val preferences: SettingsPreferences
) {
    val soundEnabled: Flow<Boolean> = preferences.soundEnabled
    val selectedLanguage: Flow<AppLanguage> = preferences.selectedLanguage

    suspend fun setSoundEnabled(enabled: Boolean) {
        preferences.setSoundEnabled(enabled)
    }

    suspend fun setLanguage(language: AppLanguage) {
        preferences.setLanguage(language)
    }
}
