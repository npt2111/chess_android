package com.example.chess.domain.history.model

import com.example.chess.model.Difficulty
import com.example.chess.model.GameEndReason
import com.example.chess.model.GameMode
import com.example.chess.model.PieceColor

data class MatchHistory(
    val id: Long,
    val gameSessionId: String,
    val gameMode: GameMode,
    val result: MatchResult,
    val winnerColor: PieceColor?,
    val endReason: GameEndReason,
    val aiDifficulty: Difficulty?,
    val whitePlayerName: String,
    val blackPlayerName: String,
    val totalMoves: Int,
    val durationSeconds: Long,
    val completedAt: Long
)
