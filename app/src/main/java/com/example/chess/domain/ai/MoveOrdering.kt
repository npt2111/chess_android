package com.example.chess.domain.ai

import com.example.chess.domain.engine.BoardEvaluator
import com.example.chess.domain.engine.ChessEngine
import com.example.chess.model.BoardState
import com.example.chess.model.ChessMove
import com.example.chess.model.PieceType

class MoveOrdering(
    private val evaluator: BoardEvaluator = BoardEvaluator(),
    private val engine: ChessEngine = ChessEngine()
) {
    fun order(state: BoardState, moves: List<ChessMove>): List<ChessMove> =
        moves.sortedByDescending { move ->
            val movingPiece = state.pieceAt(move.from)
            val captured = move.capturedPiece ?: state.pieceAt(move.to)
            var score = 0
            if (move.promotion != null) score += 9_000 + evaluator.pieceValue(move.promotion)
            if (captured != null) {
                score += 4_000 + evaluator.pieceValue(captured.type) -
                    (movingPiece?.let { evaluator.pieceValue(it.type) } ?: 0) / 10
            }
            if (move.isCastling) score += 700
            if (movingPiece?.type == PieceType.PAWN && move.to.row in listOf(0, 7)) score += 1_000
            val next = engine.makeMove(state, move)
            if (engine.isKingInCheck(next, state.currentTurn.opposite())) score += 1_200
            if (move.to.column in 2..5 && move.to.row in 2..5) score += 45
            score
        }
}
