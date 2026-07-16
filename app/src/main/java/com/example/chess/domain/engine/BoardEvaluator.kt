package com.example.chess.domain.engine

import com.example.chess.model.BoardState
import com.example.chess.model.ChessMove
import com.example.chess.model.ChessPosition
import com.example.chess.model.PieceColor
import com.example.chess.model.PieceType
import kotlin.math.abs

class BoardEvaluator(
    private val moveGenerator: MoveGenerator = MoveGenerator(),
    private val rules: ChessRules = ChessRules()
) {
    private val engine = ChessEngine(moveGenerator, rules)

    fun evaluate(state: BoardState, perspective: PieceColor): Int {
        var score = 0
        state.board.forEachIndexed { index, piece ->
            if (piece == null) return@forEachIndexed
            val row = index / 8
            val column = index % 8
            val value = pieceValue(piece.type) +
                positionalBonus(piece.type, piece.color, row, column) +
                pawnStructureBonus(state, piece.type, piece.color, row, column) +
                kingSafetyBonus(state, piece.type, piece.color, row, column)
            score += if (piece.color == perspective) value else -value
        }
        val ownMoves = moveGenerator.generateLegalMoves(state, perspective)
        val enemyMoves = moveGenerator.generateLegalMoves(state.copy(currentTurn = perspective.opposite()), perspective.opposite())
        score += (ownMoves.size - enemyMoves.size) * MOBILITY_WEIGHT
        score += tacticalPressure(state, perspective, ownMoves)
        score -= tacticalPressure(state, perspective.opposite(), enemyMoves)
        return score
    }

    fun pieceValue(type: PieceType): Int = when (type) {
        PieceType.PAWN -> 100
        PieceType.KNIGHT -> 320
        PieceType.BISHOP -> 330
        PieceType.ROOK -> 500
        PieceType.QUEEN -> 900
        PieceType.KING -> 20_000
    }

    private fun positionalBonus(type: PieceType, color: PieceColor, row: Int, column: Int): Int {
        val effectiveRow = if (color == PieceColor.WHITE) 7 - row else row
        val centerDistance = abs(3 - column) + abs(3 - row)
        val advancedCenterDistance = abs(3 - column) + abs(3 - effectiveRow)
        return when (type) {
            PieceType.PAWN -> effectiveRow * 9 + if (column in 2..5) 8 else 0
            PieceType.KNIGHT -> 32 - centerDistance * 5
            PieceType.BISHOP -> 24 - centerDistance * 3
            PieceType.ROOK -> if (effectiveRow >= 5) 18 else 0
            PieceType.QUEEN -> 10 - advancedCenterDistance
            PieceType.KING -> if (stateLikeOpening(effectiveRow)) {
                if (column in listOf(1, 2, 6)) 34 else -centerDistance * 3
            } else {
                26 - centerDistance * 4
            }
        }
    }

    private fun pawnStructureBonus(state: BoardState, type: PieceType, color: PieceColor, row: Int, column: Int): Int {
        if (type != PieceType.PAWN) return 0
        val direction = if (color == PieceColor.WHITE) -1 else 1
        val sameFilePawns = state.board.mapIndexedNotNull { index, piece ->
            val pieceRow = index / 8
            val pieceColumn = index % 8
            if (piece?.type == PieceType.PAWN && piece.color == color && pieceColumn == column) pieceRow else null
        }
        var score = 0
        if (sameFilePawns.size > 1) score -= 18
        val hasFriendlyNeighbor = listOf(column - 1, column + 1).any { file ->
            file in 0..7 && state.board.anyIndexed { index, piece ->
                piece?.type == PieceType.PAWN &&
                    piece.color == color &&
                    index % 8 == file &&
                    abs(index / 8 - row) <= 1
            }
        }
        if (!hasFriendlyNeighbor) score -= 12

        val blockedByEnemyPawn = (-1..1).any { fileOffset ->
            val file = column + fileOffset
            file in 0..7 && generateSequence(row + direction) { it + direction }
                .takeWhile { it in 0..7 }
                .any { scanRow ->
                    state.pieceAt(ChessPosition(scanRow, file))?.let {
                        it.type == PieceType.PAWN && it.color != color
                    } == true
                }
        }
        if (!blockedByEnemyPawn) score += 22
        return score
    }

    private fun kingSafetyBonus(state: BoardState, type: PieceType, color: PieceColor, row: Int, column: Int): Int {
        if (type != PieceType.KING) return 0
        val homeRow = if (color == PieceColor.WHITE) 7 else 0
        if (row != homeRow) return -18
        val shieldRow = if (color == PieceColor.WHITE) row - 1 else row + 1
        if (shieldRow !in 0..7) return 0
        val shield = (column - 1..column + 1).count { file ->
            file in 0..7 &&
                state.pieceAt(ChessPosition(shieldRow, file))?.let {
                    it.type == PieceType.PAWN && it.color == color
                } == true
        }
        return shield * 18
    }

    private fun tacticalPressure(state: BoardState, perspective: PieceColor, moves: List<ChessMove>): Int =
        moves.sumOf { move ->
            val moving = state.pieceAt(move.from)
            val captured = move.capturedPiece ?: state.pieceAt(move.to)
            when {
                move.promotion != null -> 120
                captured != null -> (pieceValue(captured.type) - (moving?.let { pieceValue(it.type) } ?: 0) / 12).coerceAtLeast(20) / 8
                else -> 0
            }
        } + if (moves.any { move ->
                val next = engine.makeMove(state, move)
                rules.isInCheck(next, perspective.opposite())
            }) 28 else 0

    private fun stateLikeOpening(effectiveKingRow: Int): Boolean =
        effectiveKingRow <= 1

    private inline fun <T> Iterable<T>.anyIndexed(predicate: (Int, T) -> Boolean): Boolean {
        forEachIndexed { index, value -> if (predicate(index, value)) return true }
        return false
    }

    companion object {
        const val CHECKMATE_SCORE = 1_000_000
        private const val MOBILITY_WEIGHT = 4
    }
}
