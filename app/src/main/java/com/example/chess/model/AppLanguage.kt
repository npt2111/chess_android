package com.example.chess.model

enum class AppLanguage(
    val languageCode: String
) {
    ENGLISH("en"),
    VIETNAMESE("vi");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.languageCode == code } ?: ENGLISH
    }
}
