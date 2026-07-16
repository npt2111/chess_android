package com.example.chess.model

enum class Difficulty {
    EASY,
    MEDIUM,
    HARD;

    companion object {
        fun fromHomeLevel(level: String): Difficulty = when (level.uppercase()) {
            "PRO", "MEDIUM" -> MEDIUM
            "GM", "HARD" -> HARD
            else -> EASY
        }
    }
}
