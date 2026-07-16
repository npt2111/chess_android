package com.example.chess.domain.ai

import com.example.chess.domain.engine.BoardEvaluator
import com.example.chess.domain.engine.ChessEngine
import com.example.chess.model.BoardState
import com.example.chess.model.ChessMove

class RepetitionHeuristics(
    private val engine: ChessEngine = ChessEngine(),
    private val evaluator: BoardEvaluator = BoardEvaluator()
) {
    fun rootPenalty(
        before: BoardState,
        after: BoardState,
        candidate: ChessMove,
        previousAiMove: ChessMove?
    ): Int {
        val materialScore = evaluator.evaluate(before, before.currentTurn)
        val isLosing = materialScore < -250
        val priorCount = before.repetition[after.positionHash()] ?: 0
        val repetitionPenalty = repetitionAdjustment(priorCount, isLosing)
        val backtrackPenalty = if (isUnproductiveBacktrack(before, candidate, previousAiMove)) {
            IMMEDIATE_BACKTRACK_PENALTY
        } else {
            0
        }
        return repetitionPenalty + backtrackPenalty
    }

    fun repetitionAdjustment(repetitionCount: Int, isLosing: Boolean): Int = when {
        repetitionCount >= 3 -> if (isLosing) THREEFOLD_DRAW_SCORE else SECOND_REPETITION_PENALTY
        repetitionCount == 2 && !isLosing -> SECOND_REPETITION_PENALTY
        repetitionCount == 1 && !isLosing -> FIRST_REPETITION_PENALTY
        else -> 0
    }

    fun isUnproductiveBacktrack(
        state: BoardState,
        candidate: ChessMove,
        previousAiMove: ChessMove?
    ): Boolean {
        if (previousAiMove == null) return false
        val reversesPreviousMove = candidate.from == previousAiMove.to && candidate.to == previousAiMove.from
        if (!reversesPreviousMove) return false
        if (candidate.capturedPiece != null || state.pieceAt(candidate.to) != null) return false
        val next = engine.makeMove(state, candidate)
        val givesCheck = engine.evaluateGameState(next).status == com.example.chess.model.GameStatus.CHECK
        val materialGain = candidate.capturedPiece?.let { evaluator.pieceValue(it.type) } ?: 0
        return !givesCheck && materialGain <= 0
    }

    companion object {
        const val FIRST_REPETITION_PENALTY = 30
        const val SECOND_REPETITION_PENALTY = 100
        const val IMMEDIATE_BACKTRACK_PENALTY = 45
        const val THREEFOLD_DRAW_SCORE = 0
    }
}
