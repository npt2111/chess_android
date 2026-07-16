package com.example.chess

import com.example.chess.data.local.entity.MatchHistoryEntity
import com.example.chess.data.local.entity.toDomain
import com.example.chess.data.local.entity.toEntity
import com.example.chess.domain.history.model.MatchHistory
import com.example.chess.domain.history.model.MatchResult
import com.example.chess.model.Difficulty
import com.example.chess.model.GameEndReason
import com.example.chess.model.GameMode
import com.example.chess.model.PieceColor
import com.example.chess.ui.history.formatDuration
import com.example.chess.ui.history.formatGameNumber
import com.example.chess.ui.history.formatPerformance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MatchHistoryMapperTest {
    @Test
    fun domainToEntityStoresStableStrings() {
        val domain = match()
        val entity = domain.toEntity()
        assertEquals("PLAYER_VS_AI", entity.gameMode)
        assertEquals("WHITE_WIN", entity.result)
        assertEquals("WHITE", entity.winnerColor)
        assertEquals("HARD", entity.aiDifficulty)
    }

    @Test
    fun entityToDomainMapsKnownValues() {
        val domain = match().toEntity().toDomain()
        assertEquals(GameMode.PLAYER_VS_AI, domain.gameMode)
        assertEquals(MatchResult.WHITE_WIN, domain.result)
        assertEquals(PieceColor.WHITE, domain.winnerColor)
        assertEquals(Difficulty.HARD, domain.aiDifficulty)
    }

    @Test
    fun entityToDomainHandlesUnknownValuesSafely() {
        val domain = MatchHistoryEntity(
            gameSessionId = "broken",
            gameMode = "UNKNOWN",
            result = "UNKNOWN",
            winnerColor = "UNKNOWN",
            endReason = "UNKNOWN",
            aiDifficulty = "UNKNOWN",
            whitePlayerName = "Player",
            blackPlayerName = "AI",
            totalMoves = -1,
            durationSeconds = -1,
            completedAt = -1
        ).toDomain()
        assertEquals(GameMode.PLAYER_VS_AI, domain.gameMode)
        assertEquals(MatchResult.DRAW, domain.result)
        assertNull(domain.winnerColor)
        assertNull(domain.aiDifficulty)
        assertEquals(0, domain.totalMoves)
        assertEquals(0L, domain.durationSeconds)
        assertEquals(0L, domain.completedAt)
    }

    @Test
    fun durationFormattingWorks() {
        assertEquals("01:05", formatDuration(65))
        assertEquals("08:31", formatDuration(511))
        assertEquals("1:01:09", formatDuration(3669))
        assertEquals("00:00", formatDuration(-1))
    }

    @Test
    fun gameNumberFormattingUsesFourDigits() {
        assertEquals("GAME #0001", formatGameNumber(1))
        assertEquals("GAME #8492", formatGameNumber(8492))
        assertEquals("GAME #0005", formatGameNumber(10005))
    }

    @Test
    fun performanceFormattingIncludesMovesAndDuration() {
        assertEquals("42 moves · 08:31", formatPerformance(42, 511))
        assertEquals("0 moves · 00:00", formatPerformance(-1, -1))
    }

    private fun match(): MatchHistory =
        MatchHistory(
            id = 1L,
            gameSessionId = "session",
            gameMode = GameMode.PLAYER_VS_AI,
            result = MatchResult.WHITE_WIN,
            winnerColor = PieceColor.WHITE,
            endReason = GameEndReason.CHECKMATE,
            aiDifficulty = Difficulty.HARD,
            whitePlayerName = "Player",
            blackPlayerName = "Chess AI",
            totalMoves = 42,
            durationSeconds = 511,
            completedAt = 1_000L
        )
}
