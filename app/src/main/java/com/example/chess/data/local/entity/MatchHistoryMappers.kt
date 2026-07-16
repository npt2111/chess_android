package com.example.chess.data.local.entity

import com.example.chess.domain.history.model.MatchHistory
import com.example.chess.domain.history.model.MatchResult
import com.example.chess.model.Difficulty
import com.example.chess.model.GameEndReason
import com.example.chess.model.GameMode
import com.example.chess.model.PieceColor

fun MatchHistoryEntity.toDomain(): MatchHistory =
    MatchHistory(
        id = id,
        gameSessionId = gameSessionId,
        gameMode = enumValueOrDefault(gameMode, GameMode.PLAYER_VS_AI),
        result = enumValueOrDefault(result, MatchResult.DRAW),
        winnerColor = winnerColor?.let { enumValueOrNull<PieceColor>(it) },
        endReason = enumValueOrDefault(endReason, GameEndReason.STALEMATE),
        aiDifficulty = aiDifficulty?.let { enumValueOrNull<Difficulty>(it) },
        whitePlayerName = whitePlayerName,
        blackPlayerName = blackPlayerName,
        totalMoves = totalMoves.coerceAtLeast(0),
        durationSeconds = durationSeconds.coerceAtLeast(0L),
        completedAt = completedAt.coerceAtLeast(0L)
    )

fun MatchHistory.toEntity(): MatchHistoryEntity =
    MatchHistoryEntity(
        id = id,
        gameSessionId = gameSessionId,
        gameMode = gameMode.name,
        result = result.name,
        winnerColor = winnerColor?.name,
        endReason = endReason.name,
        aiDifficulty = aiDifficulty?.name,
        whitePlayerName = whitePlayerName,
        blackPlayerName = blackPlayerName,
        totalMoves = totalMoves.coerceAtLeast(0),
        durationSeconds = durationSeconds.coerceAtLeast(0L),
        completedAt = completedAt.coerceAtLeast(0L)
    )

private inline fun <reified T : Enum<T>> enumValueOrNull(value: String): T? =
    runCatching { enumValueOf<T>(value) }.getOrNull()

private inline fun <reified T : Enum<T>> enumValueOrDefault(value: String, default: T): T =
    enumValueOrNull<T>(value) ?: default
