package com.example.chess.domain.engine

import com.example.chess.model.BoardState
import com.example.chess.model.ChessPosition
import com.example.chess.model.PieceColor
import com.example.chess.model.PieceType
import kotlin.math.abs

class ChessRules {

    fun isInCheck(state: BoardState, color: PieceColor): Boolean {
        val kingPosition = findKing(state, color) ?: return false
        return isSquareAttacked(state, kingPosition, color.opposite())
    }

    fun findKing(state: BoardState, color: PieceColor): ChessPosition? =
        state.board.indexOfFirst { it?.type == PieceType.KING && it.color == color }
            .takeIf { it >= 0 }
            ?.let(ChessPosition::fromIndex)

    fun isSquareAttacked(state: BoardState, square: ChessPosition, byColor: PieceColor): Boolean {
        for (index in state.board.indices) {
            val piece = state.board[index] ?: continue
            if (piece.color != byColor) continue
            val from = ChessPosition.fromIndex(index)
            if (attacks(state, from, square)) return true
        }
        return false
    }

    private fun attacks(state: BoardState, from: ChessPosition, target: ChessPosition): Boolean {
        val piece = state.pieceAt(from) ?: return false
        val rowDelta = target.row - from.row
        val columnDelta = target.column - from.column
        val absRow = abs(rowDelta)
        val absColumn = abs(columnDelta)

        return when (piece.type) {
            PieceType.PAWN -> {
                val direction = if (piece.color == PieceColor.WHITE) -1 else 1
                rowDelta == direction && absColumn == 1
            }
            PieceType.KNIGHT -> absRow * absColumn == 2
            PieceType.BISHOP -> absRow == absColumn && clearPath(state, from, target)
            PieceType.ROOK -> (rowDelta == 0 || columnDelta == 0) && clearPath(state, from, target)
            PieceType.QUEEN -> (absRow == absColumn || rowDelta == 0 || columnDelta == 0) &&
                clearPath(state, from, target)
            PieceType.KING -> absRow <= 1 && absColumn <= 1
        }
    }

    private fun clearPath(state: BoardState, from: ChessPosition, target: ChessPosition): Boolean {
        val rowStep = (target.row - from.row).coerceIn(-1, 1)
        val columnStep = (target.column - from.column).coerceIn(-1, 1)
        var row = from.row + rowStep
        var column = from.column + columnStep
        while (row != target.row || column != target.column) {
            if (state.pieceAt(ChessPosition(row, column)) != null) return false
            row += rowStep
            column += columnStep
        }
        return true
    }
}
