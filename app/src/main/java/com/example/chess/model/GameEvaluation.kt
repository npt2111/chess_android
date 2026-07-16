package com.example.chess.model

data class GameEvaluation(
    val status: GameStatus,
    val result: GameResult?,
    val checkedKingPosition: ChessPosition?
)
