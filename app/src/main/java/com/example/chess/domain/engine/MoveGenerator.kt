package com.example.chess.domain.engine

import com.example.chess.model.BoardState
import com.example.chess.model.ChessMove
import com.example.chess.model.ChessPiece
import com.example.chess.model.ChessPosition
import com.example.chess.model.PieceColor
import com.example.chess.model.PieceType
import kotlin.math.abs

class MoveGenerator(
    private val rules: ChessRules = ChessRules()
) {

    fun generateLegalMoves(state: BoardState, color: PieceColor = state.currentTurn): List<ChessMove> =
        generatePseudoLegalMoves(state, color).filter { move ->
            val next = ChessEngine(this, rules).makeMove(state, move, switchTurn = false)
            !rules.isInCheck(next, color)
        }

    fun generateLegalMovesFrom(state: BoardState, from: ChessPosition): List<ChessMove> {
        val piece = state.pieceAt(from) ?: return emptyList()
        if (piece.color != state.currentTurn) return emptyList()
        return generateLegalMoves(state, piece.color).filter { it.from == from }
    }

    fun generatePseudoLegalMoves(state: BoardState, color: PieceColor): List<ChessMove> {
        val moves = mutableListOf<ChessMove>()
        state.board.forEachIndexed { index, piece ->
            if (piece?.color == color) {
                addPieceMoves(state, ChessPosition.fromIndex(index), piece, moves)
            }
        }
        return moves
    }

    private fun addPieceMoves(
        state: BoardState,
        from: ChessPosition,
        piece: ChessPiece,
        moves: MutableList<ChessMove>
    ) {
        when (piece.type) {
            PieceType.PAWN -> addPawnMoves(state, from, piece, moves)
            PieceType.KNIGHT -> addStepMoves(state, from, piece, KNIGHT_STEPS, moves)
            PieceType.BISHOP -> addSlidingMoves(state, from, piece, DIAGONALS, moves)
            PieceType.ROOK -> addSlidingMoves(state, from, piece, ORTHOGONALS, moves)
            PieceType.QUEEN -> addSlidingMoves(state, from, piece, DIAGONALS + ORTHOGONALS, moves)
            PieceType.KING -> {
                addStepMoves(state, from, piece, KING_STEPS, moves)
                addCastlingMoves(state, from, piece, moves)
            }
        }
    }

    private fun addPawnMoves(
        state: BoardState,
        from: ChessPosition,
        piece: ChessPiece,
        moves: MutableList<ChessMove>
    ) {
        val direction = if (piece.color == PieceColor.WHITE) -1 else 1
        val startRow = if (piece.color == PieceColor.WHITE) 6 else 1
        val promotionRow = if (piece.color == PieceColor.WHITE) 0 else 7
        val one = ChessPosition(from.row + direction, from.column)
        if (one.isValid() && state.pieceAt(one) == null) {
            moves += promoteIfNeeded(from, one, promotionRow)
            val two = ChessPosition(from.row + direction * 2, from.column)
            if (from.row == startRow && state.pieceAt(two) == null) {
                moves += ChessMove(from, two)
            }
        }
        listOf(-1, 1).forEach { dc ->
            val to = ChessPosition(from.row + direction, from.column + dc)
            if (!to.isValid()) return@forEach
            val captured = state.pieceAt(to)
            if (captured != null && captured.color != piece.color && captured.type != PieceType.KING) {
                moves += promoteIfNeeded(from, to, promotionRow, captured)
            } else if (to == state.enPassantTarget) {
                val capturedPawn = state.pieceAt(ChessPosition(from.row, to.column))
                if (capturedPawn?.type == PieceType.PAWN && capturedPawn.color != piece.color) {
                    moves += ChessMove(from, to, isEnPassant = true, capturedPiece = capturedPawn)
                }
            }
        }
    }

    private fun promoteIfNeeded(
        from: ChessPosition,
        to: ChessPosition,
        promotionRow: Int,
        captured: ChessPiece? = null
    ): ChessMove {
        return if (to.row == promotionRow) {
            ChessMove(from, to, promotion = PieceType.QUEEN, capturedPiece = captured)
        } else {
            ChessMove(from, to, capturedPiece = captured)
        }
    }

    private fun addStepMoves(
        state: BoardState,
        from: ChessPosition,
        piece: ChessPiece,
        steps: List<Pair<Int, Int>>,
        moves: MutableList<ChessMove>
    ) {
        steps.forEach { (dr, dc) ->
            val to = ChessPosition(from.row + dr, from.column + dc)
            if (!to.isValid()) return@forEach
            val target = state.pieceAt(to)
            if (target == null || target.color != piece.color && target.type != PieceType.KING) {
                moves += ChessMove(from, to, capturedPiece = target)
            }
        }
    }

    private fun addSlidingMoves(
        state: BoardState,
        from: ChessPosition,
        piece: ChessPiece,
        directions: List<Pair<Int, Int>>,
        moves: MutableList<ChessMove>
    ) {
        directions.forEach { (dr, dc) ->
            var row = from.row + dr
            var column = from.column + dc
            while (ChessPosition(row, column).isValid()) {
                val to = ChessPosition(row, column)
                val target = state.pieceAt(to)
                if (target == null) {
                    moves += ChessMove(from, to)
                } else {
                    if (target.color != piece.color && target.type != PieceType.KING) {
                        moves += ChessMove(from, to, capturedPiece = target)
                    }
                    break
                }
                row += dr
                column += dc
            }
        }
    }

    private fun addCastlingMoves(
        state: BoardState,
        from: ChessPosition,
        piece: ChessPiece,
        moves: MutableList<ChessMove>
    ) {
        if (piece.hasMoved || rules.isInCheck(state, piece.color)) return
        val row = from.row
        listOf(7 to 6, 0 to 2).forEach { (rookColumn, kingTargetColumn) ->
            val rook = state.pieceAt(ChessPosition(row, rookColumn))
            if (rook?.type != PieceType.ROOK || rook.color != piece.color || rook.hasMoved) return@forEach
            val step = if (rookColumn == 7) 1 else -1
            val between = if (step == 1) listOf(5, 6) else listOf(1, 2, 3)
            if (between.any { state.pieceAt(ChessPosition(row, it)) != null }) return@forEach
            val kingPath = if (step == 1) listOf(5, 6) else listOf(3, 2)
            if (kingPath.any { rules.isSquareAttacked(state, ChessPosition(row, it), piece.color.opposite()) }) {
                return@forEach
            }
            moves += ChessMove(from, ChessPosition(row, kingTargetColumn), isCastling = true)
        }
    }

    companion object {
        private val KNIGHT_STEPS = listOf(-2 to -1, -2 to 1, -1 to -2, -1 to 2, 1 to -2, 1 to 2, 2 to -1, 2 to 1)
        private val KING_STEPS = listOf(-1 to -1, -1 to 0, -1 to 1, 0 to -1, 0 to 1, 1 to -1, 1 to 0, 1 to 1)
        private val DIAGONALS = listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1)
        private val ORTHOGONALS = listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)
    }
}
