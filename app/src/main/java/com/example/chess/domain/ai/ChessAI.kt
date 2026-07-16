package com.example.chess.domain.ai

import com.example.chess.model.BoardState
import com.example.chess.model.ChessMove
import com.example.chess.model.Difficulty

interface ChessAI {
    suspend fun findBestMove(
        boardState: BoardState,
        difficulty: Difficulty,
        previousAiMove: ChessMove? = null
    ): ChessMove?
}
