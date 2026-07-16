package com.example.chess.domain.ai

import com.example.chess.domain.engine.ChessEngine
import com.example.chess.model.BoardState
import com.example.chess.model.ChessMove
import com.example.chess.model.Difficulty

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

class MediumChessAI(
    private val engine: ChessEngine = ChessEngine(),
    private val table: TranspositionTable = TranspositionTable()
) : ChessAI {
    override suspend fun findBestMove(
        boardState: BoardState,
        difficulty: Difficulty,
        previousAiMove: ChessMove?
    ): ChessMove? {
        table.clear()
        table.nextGeneration()
        val search = MinimaxSearch(table = table)
        val legalCount = engine.legalMoves(boardState).size
        val maxDepth = if (legalCount > 30) 2 else 3
        val deadline = System.currentTimeMillis() + 950L
        var best: ChessMove? = null
        for (depth in 1..maxDepth) {
            currentCoroutineContext().ensureActive()
            if (System.currentTimeMillis() >= deadline) break
            best = search.bestMove(boardState, boardState.currentTurn, depth, deadline, difficulty, previousAiMove) ?: best
        }
        return best
    }
}
