package com.example.chess.domain.pvp

import com.example.chess.domain.engine.ChessEngine
import com.example.chess.domain.engine.ChessRules
import com.example.chess.model.BoardState
import com.example.chess.model.ChessMove
import com.example.chess.model.ChessPiece
import com.example.chess.model.ChessPosition
import com.example.chess.model.GameEndReason
import com.example.chess.model.GameEvaluation
import com.example.chess.model.GameResult
import com.example.chess.model.GameResultType
import com.example.chess.model.PieceColor
import com.example.chess.model.PieceType

class LocalTwoPlayerGameLogic(
    private val engine: ChessEngine = ChessEngine(),
    private val rules: ChessRules = ChessRules()
) {
    private var state: BoardState = BoardState.initial()
    private var lastMove: ChessMove? = null
    private val history = mutableListOf<Snapshot>()
    private val capturedWhite = mutableListOf<ChessPiece>()
    private val capturedBlack = mutableListOf<ChessPiece>()

    fun startNewGame(): BoardState {
        state = BoardState.initial()
        lastMove = null
        history.clear()
        capturedWhite.clear()
        capturedBlack.clear()
        return state
    }

    fun currentBoardState(): BoardState = state

    fun pieceAt(position: ChessPosition): ChessPiece? = state.pieceAt(position)

    fun getLegalMoves(position: ChessPosition): List<ChessMove> =
        engine.legalMovesFrom(state, position)

    fun makeMove(move: ChessMove): MoveExecutionResult {
        if (!isLegalMove(move)) {
            return MoveExecutionResult(state, lastMove, capturedWhite.toList(), capturedBlack.toList(), evaluateGameState())
        }
        saveSnapshot()
        applyMove(move)
        return MoveExecutionResult(state, lastMove, capturedWhite.toList(), capturedBlack.toList(), evaluateGameState())
    }

    fun completePromotion(pieceType: PieceType, pendingMove: ChessMove): MoveExecutionResult =
        makeMove(pendingMove.copy(promotion = pieceType))

    fun evaluateGameState(): GameEvaluation = localizeEvaluation(engine.evaluateGameState(state))

    fun undoLastMove(): BoardState? {
        val snapshot = history.removeLastOrNull() ?: return null
        restore(snapshot)
        return state
    }

    fun restart(): BoardState = startNewGame()

    fun resign(resigningColor: PieceColor): GameResult {
        val winner = resigningColor.opposite()
        return GameResult(
            type = if (winner == PieceColor.WHITE) GameResultType.WHITE_WIN else GameResultType.BLACK_WIN,
            reason = GameEndReason.PLAYER_RESIGNED,
            winner = winner,
            title = "",
            message = ""
        )
    }

    fun canUndo(): Boolean = history.isNotEmpty()

    fun lastMove(): ChessMove? = lastMove

    fun capturedWhitePieces(): List<ChessPiece> = capturedWhite.toList()

    fun capturedBlackPieces(): List<ChessPiece> = capturedBlack.toList()

    private fun applyMove(move: ChessMove) {
        val captured = move.capturedPiece ?: if (move.isEnPassant) {
            state.pieceAt(ChessPosition(move.from.row, move.to.column))
        } else {
            state.pieceAt(move.to)
        }
        if (captured?.color == PieceColor.WHITE) capturedWhite += captured
        if (captured?.color == PieceColor.BLACK) capturedBlack += captured
        state = engine.makeMove(state, move)
        lastMove = move
    }

    private fun isLegalMove(move: ChessMove): Boolean {
        val legal = engine.legalMoves(state, state.currentTurn)
        if (move in legal) return true
        val movingPiece = state.pieceAt(move.from) ?: return false
        if (movingPiece.type != PieceType.PAWN || move.promotion == null) return false
        val promotionRow = if (movingPiece.color == PieceColor.WHITE) 0 else 7
        if (move.to.row != promotionRow) return false
        return legal.any {
            it.from == move.from &&
                it.to == move.to &&
                it.isEnPassant == move.isEnPassant &&
                it.isCastling == move.isCastling &&
                it.promotion != null
        }
    }

    private fun saveSnapshot() {
        history += Snapshot(state, lastMove, capturedWhite.toList(), capturedBlack.toList())
    }

    private fun restore(snapshot: Snapshot) {
        state = snapshot.state
        lastMove = snapshot.lastMove
        capturedWhite.clear()
        capturedWhite += snapshot.capturedWhite
        capturedBlack.clear()
        capturedBlack += snapshot.capturedBlack
    }

    private fun localizeEvaluation(evaluation: GameEvaluation): GameEvaluation {
        val result = evaluation.result ?: return evaluation
        val localized = when (result.reason) {
            GameEndReason.CHECKMATE -> {
                val winner = result.winner
                result.copy(
                    type = if (winner == PieceColor.WHITE) GameResultType.WHITE_WIN else GameResultType.BLACK_WIN,
                    title = result.title,
                    message = result.message
                )
            }
            GameEndReason.STALEMATE,
            GameEndReason.INSUFFICIENT_MATERIAL,
            GameEndReason.FIFTY_MOVE_RULE,
            GameEndReason.THREEFOLD_REPETITION -> result
            else -> result
        }
        return evaluation.copy(result = localized)
    }

    data class MoveExecutionResult(
        val boardState: BoardState,
        val lastMove: ChessMove?,
        val capturedWhitePieces: List<ChessPiece>,
        val capturedBlackPieces: List<ChessPiece>,
        val evaluation: GameEvaluation
    )

    private data class Snapshot(
        val state: BoardState,
        val lastMove: ChessMove?,
        val capturedWhite: List<ChessPiece>,
        val capturedBlack: List<ChessPiece>
    )
}
