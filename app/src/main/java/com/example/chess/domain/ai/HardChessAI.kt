package com.example.chess.domain.ai

import com.example.chess.model.BoardState
import com.example.chess.model.ChessMove
import com.example.chess.model.Difficulty
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

class HardChessAI(
    private val table: TranspositionTable = TranspositionTable()
) : ChessAI {
    override suspend fun findBestMove(
        boardState: BoardState,
        difficulty: Difficulty,
        previousAiMove: ChessMove?
    ): ChessMove? {
        table.clear()
        table.nextGeneration()
        val search = MinimaxSearch(table = table, adaptiveMemory = AdaptiveAiMemory)
        val pieces = boardState.board.count { it != null }
        val maxDepth = when {
            pieces <= 10 -> 6
            pieces <= 18 -> 5
            pieces <= 26 -> 4
            else -> 3
        }
        val deadline = System.currentTimeMillis() + 2_400L
        var best: ChessMove? = null
        for (depth in 1..maxDepth) {
            currentCoroutineContext().ensureActive()
            if (System.currentTimeMillis() >= deadline) break
            best = search.bestMove(
                boardState,
                boardState.currentTurn,
                depth,
                deadline,
                difficulty,
                previousAiMove
            ) ?: best
        }
        return best
    }
}
