package com.example.chess

import com.example.chess.model.AppLanguage
import com.example.chess.model.SettingsUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsStateTest {
    @Test
    fun defaultLanguageIsEnglish() {
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode(null))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("unknown"))
    }

    @Test
    fun languageCodesAreStableForPersistence() {
        assertEquals("en", AppLanguage.ENGLISH.languageCode)
        assertEquals("vi", AppLanguage.VIETNAMESE.languageCode)
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("en"))
        assertEquals(AppLanguage.VIETNAMESE, AppLanguage.fromCode("vi"))
    }

    @Test
    fun settingsStateDefaultsMatchRequirements() {
        val state = SettingsUiState()

        assertTrue(state.soundEnabled)
        assertEquals(AppLanguage.ENGLISH, state.selectedLanguage)
        assertEquals("Chess AI Team", state.developerName)
        assertTrue(state.isLoading)
    }
}
