package com.example.chess.model

data class SettingsUiState(
    val soundEnabled: Boolean = true,
    val selectedLanguage: AppLanguage = AppLanguage.ENGLISH,
    val appVersion: String = "",
    val developerName: String = "Thun",
    val isLoading: Boolean = true
)
