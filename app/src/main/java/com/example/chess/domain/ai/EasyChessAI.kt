package com.example.chess.domain.ai

import com.example.chess.domain.engine.ChessEngine
import com.example.chess.model.BoardState
import com.example.chess.model.ChessMove
import com.example.chess.model.Difficulty
import kotlinx.coroutines.delay
import kotlin.random.Random

class EasyChessAI(
    private val engine: ChessEngine = ChessEngine(),
    private val search: MinimaxSearch = MinimaxSearch()
) : ChessAI {
    override suspend fun findBestMove(
        boardState: BoardState,
        difficulty: Difficulty,
        previousAiMove: ChessMove?
    ): ChessMove? {
        delay(Random.nextLong(180L, 360L))
        val legal = engine.legalMoves(boardState)
        if (legal.isEmpty()) return null
        val repetition = RepetitionHeuristics(engine = engine)
        val nonBacktracking = legal.filterNot { repetition.isUnproductiveBacktrack(boardState, it, previousAiMove) }
        val candidates = nonBacktracking.ifEmpty { legal }
        val roll = Random.nextInt(100)
        val ordered = MoveOrdering().order(boardState, candidates)
        val captures = ordered.filter { it.capturedPiece != null || boardState.pieceAt(it.to) != null }
        return when {
            roll < 35 && captures.isNotEmpty() -> captures.take(3).random()
            roll < 55 -> search.bestMove(boardState, boardState.currentTurn, 1, difficulty = difficulty, previousAiMove = previousAiMove)
            roll < 75 -> ordered.take(6).random()
            else -> candidates.random()
        }
    }
}
