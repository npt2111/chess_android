package com.example.chess.model

enum class GameStatus {
    PLAYING,
    CHECK,
    CHECKMATE,
    STALEMATE,
    DRAW_INSUFFICIENT_MATERIAL,
    DRAW_FIFTY_MOVE,
    DRAW_THREEFOLD_REPETITION,
    RESIGNED;

    fun isGameOver(): Boolean = this in setOf(
        CHECKMATE,
        STALEMATE,
        DRAW_INSUFFICIENT_MATERIAL,
        DRAW_FIFTY_MOVE,
        DRAW_THREEFOLD_REPETITION,
        RESIGNED
    )
}
