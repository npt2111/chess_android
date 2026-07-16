package com.example.chess.utils

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.example.chess.model.AppLanguage

object LocaleHelper {
    fun applyLanguage(language: AppLanguage) {
        if (currentLanguageTags() == language.languageCode) return

        AppCompatDelegate.setApplicationLocales(
            LocaleListCompat.forLanguageTags(language.languageCode)
        )
    }

    fun currentLanguageTags(): String =
        AppCompatDelegate.getApplicationLocales().toLanguageTags()
}
