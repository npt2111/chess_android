package com.example.chess.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.chess.BuildConfig
import com.example.chess.R
import com.example.chess.data.settings.SettingsPreferences
import com.example.chess.data.settings.SettingsRepository
import com.example.chess.model.AppLanguage
import com.example.chess.model.SettingsUiState
import com.example.chess.utils.LocaleHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = SettingsRepository(SettingsPreferences(application))
    private val _uiState = MutableStateFlow(
        SettingsUiState(
            appVersion = "v${BuildConfig.VERSION_NAME}",
            developerName = application.getString(R.string.settings_developer_name)
        )
    )
    val uiState = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(repository.soundEnabled, repository.selectedLanguage) { soundEnabled, language ->
                SettingsUiState(
                    soundEnabled = soundEnabled,
                    selectedLanguage = language,
                    appVersion = "v${BuildConfig.VERSION_NAME}",
                    developerName = getApplication<Application>().getString(R.string.settings_developer_name),
                    isLoading = false
                )
            }.collect { state ->
                _uiState.value = state
            }
        }
    }

    fun onSoundEnabledChanged(enabled: Boolean) {
        viewModelScope.launch {
            repository.setSoundEnabled(enabled)
        }
    }

    fun onLanguageSelected(language: AppLanguage) {
        viewModelScope.launch {
            repository.setLanguage(language)
            LocaleHelper.applyLanguage(language)
        }
    }
}
