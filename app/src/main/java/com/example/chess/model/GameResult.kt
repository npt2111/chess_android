package com.example.chess.model

enum class GameResultType {
    PLAYER_WIN,
    AI_WIN,
    WHITE_WIN,
    BLACK_WIN,
    DRAW
}

enum class GameEndReason {
    CHECKMATE,
    STALEMATE,
    INSUFFICIENT_MATERIAL,
    FIFTY_MOVE_RULE,
    THREEFOLD_REPETITION,
    PLAYER_RESIGNED,
    AI_RESIGNED
}

data class GameResult(
    val type: GameResultType,
    val reason: GameEndReason,
    val winner: PieceColor?,
    val title: String,
    val message: String
)
