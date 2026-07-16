package com.example.chess.domain.engine

import com.example.chess.model.BoardState
import com.example.chess.model.ChessMove
import com.example.chess.model.ChessPiece
import com.example.chess.model.ChessPosition
import com.example.chess.model.GameEndReason
import com.example.chess.model.GameEvaluation
import com.example.chess.model.GameResult
import com.example.chess.model.GameResultType
import com.example.chess.model.GameStatus
import com.example.chess.model.PieceColor
import com.example.chess.model.PieceType
import kotlin.math.abs

class ChessEngine(
    private val moveGenerator: MoveGenerator = MoveGenerator(),
    private val rules: ChessRules = ChessRules()
) {

    fun legalMoves(state: BoardState, color: PieceColor = state.currentTurn): List<ChessMove> =
        moveGenerator.generateLegalMoves(state, color)

    fun legalMovesFrom(state: BoardState, from: ChessPosition): List<ChessMove> =
        moveGenerator.generateLegalMovesFrom(state, from)

    fun makeMove(state: BoardState, move: ChessMove, switchTurn: Boolean = true): BoardState {
        val board = state.board.toMutableList()
        val movingPiece = board[move.from.index] ?: return state
        val captured = if (move.isEnPassant) {
            val capturePosition = ChessPosition(move.from.row, move.to.column)
            board[capturePosition.index].also { board[capturePosition.index] = null }
        } else {
            board[move.to.index]
        }

        board[move.from.index] = null
        board[move.to.index] = movingPiece.copy(
            type = move.promotion ?: movingPiece.type,
            hasMoved = true
        )

        if (move.isCastling) {
            val isKingSide = move.to.column == 6
            val rookFromColumn = if (isKingSide) 7 else 0
            val rookToColumn = if (isKingSide) 5 else 3
            val rookFrom = ChessPosition(move.from.row, rookFromColumn)
            val rookTo = ChessPosition(move.from.row, rookToColumn)
            val rook = board[rookFrom.index]
            board[rookFrom.index] = null
            board[rookTo.index] = rook?.copy(hasMoved = true)
        }

        val enPassantTarget = if (
            movingPiece.type == PieceType.PAWN &&
            abs(move.to.row - move.from.row) == 2
        ) {
            ChessPosition((move.from.row + move.to.row) / 2, move.from.column)
        } else {
            null
        }

        val nextTurn = if (switchTurn) state.currentTurn.opposite() else state.currentTurn
        val halfMoveClock = if (movingPiece.type == PieceType.PAWN || captured != null) 0 else state.halfMoveClock + 1
        val moveNumber = if (switchTurn && state.currentTurn == PieceColor.BLACK) state.moveNumber + 1 else state.moveNumber
        val nextState = state.copy(
            board = board,
            currentTurn = nextTurn,
            enPassantTarget = enPassantTarget,
            halfMoveClock = halfMoveClock,
            moveNumber = moveNumber
        )
        val hash = nextState.positionHash()
        return nextState.copy(repetition = nextState.repetition + (hash to ((nextState.repetition[hash] ?: 0) + 1)))
    }

    fun undoMove(previousState: BoardState, move: ChessMove, movedState: BoardState): BoardState =
        previousState

    fun checkedKingPosition(state: BoardState): ChessPosition? =
        if (rules.isInCheck(state, state.currentTurn)) rules.findKing(state, state.currentTurn) else null

    fun evaluateGameState(state: BoardState): GameEvaluation {
        val side = state.currentTurn
        val legalMoves = legalMoves(state, side)
        val inCheck = rules.isInCheck(state, side)
        val checkedKing = if (inCheck) rules.findKing(state, side) else null

        if (inCheck && legalMoves.isEmpty()) {
            val winner = side.opposite()
            return GameEvaluation(
                status = GameStatus.CHECKMATE,
                result = if (winner == PieceColor.WHITE) {
                    GameResult(
                        type = GameResultType.PLAYER_WIN,
                        reason = GameEndReason.CHECKMATE,
                        winner = PieceColor.WHITE,
                        title = "Chien thang!",
                        message = "Chieu het! Ban da danh bai AI."
                    )
                } else {
                    GameResult(
                        type = GameResultType.AI_WIN,
                        reason = GameEndReason.CHECKMATE,
                        winner = PieceColor.BLACK,
                        title = "That bai",
                        message = "AI da chieu het vua cua ban."
                    )
                },
                checkedKingPosition = checkedKing
            )
        }
        if (!inCheck && legalMoves.isEmpty()) {
            return drawEvaluation(
                GameStatus.STALEMATE,
                GameEndReason.STALEMATE,
                "Hoa co",
                "Van dau ket thuc do het nuoc di hop le."
            )
        }
        if (hasInsufficientMaterial(state)) {
            return drawEvaluation(
                GameStatus.DRAW_INSUFFICIENT_MATERIAL,
                GameEndReason.INSUFFICIENT_MATERIAL,
                "Hoa co",
                "Khong du quan de chieu het."
            )
        }
        if (isFiftyMoveDraw(state)) {
            return drawEvaluation(
                GameStatus.DRAW_FIFTY_MOVE,
                GameEndReason.FIFTY_MOVE_RULE,
                "Hoa co",
                "Van dau hoa theo luat 50 nuoc."
            )
        }
        if (isThreefoldRepetition(state)) {
            return drawEvaluation(
                GameStatus.DRAW_THREEFOLD_REPETITION,
                GameEndReason.THREEFOLD_REPETITION,
                "Hoa co",
                "Van dau hoa do lap lai the co ba lan."
            )
        }

        return GameEvaluation(
            status = if (inCheck) GameStatus.CHECK else GameStatus.PLAYING,
            result = null,
            checkedKingPosition = checkedKing
        )
    }

    fun isKingInCheck(boardState: BoardState, color: PieceColor): Boolean =
        rules.isInCheck(boardState, color)

    fun findKingPosition(boardState: BoardState, color: PieceColor): ChessPosition? =
        rules.findKing(boardState, color)

    fun isSquareAttacked(boardState: BoardState, position: ChessPosition, byColor: PieceColor): Boolean =
        rules.isSquareAttacked(boardState, position, byColor)

    fun isCheckmate(boardState: BoardState, color: PieceColor): Boolean =
        rules.isInCheck(boardState, color) && legalMoves(boardState, color).isEmpty()

    fun isStalemate(boardState: BoardState, color: PieceColor): Boolean =
        !rules.isInCheck(boardState, color) && legalMoves(boardState, color).isEmpty()

    fun isFiftyMoveDraw(boardState: BoardState): Boolean =
        boardState.halfMoveClock >= 100

    fun isThreefoldRepetition(boardState: BoardState): Boolean =
        boardState.repetitionCount() >= 3

    fun hasInsufficientMaterial(state: BoardState): Boolean {
        val pieces = state.board.filterNotNull()
        if (pieces.all { it.type == PieceType.KING }) return true
        if (pieces.any { it.type in setOf(PieceType.PAWN, PieceType.ROOK, PieceType.QUEEN) }) return false
        val nonKings = pieces.filter { it.type != PieceType.KING }
        if (nonKings.size == 1 && nonKings.first().type in setOf(PieceType.BISHOP, PieceType.KNIGHT)) return true
        if (nonKings.size == 2 && nonKings.all { it.type == PieceType.BISHOP }) {
            val bishopSquares = state.board.mapIndexedNotNull { index, piece ->
                if (piece?.type == PieceType.BISHOP) ChessPosition.fromIndex(index) else null
            }
            return bishopSquares.map { (it.row + it.column) % 2 }.distinct().size == 1
        }
        return false
    }

    private fun drawEvaluation(
        status: GameStatus,
        reason: GameEndReason,
        title: String,
        message: String
    ): GameEvaluation =
        GameEvaluation(
            status = status,
            result = GameResult(
                type = GameResultType.DRAW,
                reason = reason,
                winner = null,
                title = title,
                message = message
            ),
            checkedKingPosition = null
        )

    fun resignationResult(): GameResult =
        GameResult(
            type = GameResultType.AI_WIN,
            reason = GameEndReason.PLAYER_RESIGNED,
            winner = PieceColor.BLACK,
            title = "Ban da dau hang",
            message = "AI gianh chien thang."
        )
}
