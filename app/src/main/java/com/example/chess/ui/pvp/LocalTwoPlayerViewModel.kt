package com.example.chess.ui.pvp

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.chess.R
import android.os.SystemClock
import androidx.lifecycle.viewModelScope
import com.example.chess.di.DatabaseModule
import com.example.chess.domain.history.model.MatchHistory
import com.example.chess.domain.history.model.MatchResult
import com.example.chess.domain.history.usecase.SaveMatchHistoryUseCase
import com.example.chess.domain.pvp.LocalTwoPlayerGameLogic
import com.example.chess.model.ChessMove
import com.example.chess.model.ChessPosition
import com.example.chess.model.GameResult
import com.example.chess.model.GameResultType
import com.example.chess.model.GameMode
import com.example.chess.model.GameStatus
import com.example.chess.model.LocalTwoPlayerUiState
import com.example.chess.model.PieceColor
import com.example.chess.model.PieceType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class LocalTwoPlayerViewModel(
    application: Application
) : AndroidViewModel(application) {
    private val logic: LocalTwoPlayerGameLogic = LocalTwoPlayerGameLogic()
    private val saveMatchHistoryUseCase = SaveMatchHistoryUseCase(
        DatabaseModule.provideMatchHistoryRepository(application)
    )
    private val _uiState = MutableStateFlow(buildState())
    val uiState = _uiState.asStateFlow()

    private var pendingPromotionMove: ChessMove? = null
    private var gameSessionId: String = UUID.randomUUID().toString()
    private var gameStartedElapsedRealtime: Long = SystemClock.elapsedRealtime()
    private var hasSavedCurrentMatch: Boolean = false

    fun startGame() {
        logic.startNewGame()
        pendingPromotionMove = null
        gameSessionId = UUID.randomUUID().toString()
        gameStartedElapsedRealtime = SystemClock.elapsedRealtime()
        hasSavedCurrentMatch = false
        _uiState.value = buildState(
            whitePlayerName = _uiState.value.whitePlayerName,
            blackPlayerName = _uiState.value.blackPlayerName
        )
    }

    fun onSquareClicked(position: ChessPosition) {
        val state = _uiState.value
        if (state.gameResult != null ||
            state.isAnimatingMove ||
            state.isPromotionDialogVisible ||
            state.isResultDialogVisible ||
            state.isResignDialogVisible ||
            state.isRestartDialogVisible
        ) return

        val selected = state.selectedPosition
        if (selected == null) {
            selectPiece(position)
            return
        }

        val tappedPiece = state.board[position.index]
        if (tappedPiece?.color == state.currentTurn) {
            selectPiece(position)
            return
        }

        val move = logic.getLegalMoves(selected).firstOrNull { it.to == position }
        if (move != null) {
            makeMove(move)
        } else {
            clearSelection()
        }
    }

    fun selectPiece(position: ChessPosition) {
        val state = _uiState.value
        val piece = state.board[position.index] ?: return
        if (piece.color != state.currentTurn) return
        val moves = logic.getLegalMoves(position)
        val board = state.board
        _uiState.update {
            it.copy(
                selectedPosition = position,
                legalMoves = moves.filter { move -> board[move.to.index] == null && !move.isEnPassant }.map { move -> move.to }.toSet(),
                captureTargets = moves.filter { move -> board[move.to.index] != null || move.isEnPassant }.map { move -> move.to }.toSet(),
                statusMessage = text(R.string.local_two_player_select_target)
            )
        }
    }

    fun clearSelection() {
        _uiState.update {
            it.copy(
                selectedPosition = null,
                legalMoves = emptySet(),
                captureTargets = emptySet(),
                statusMessage = statusText(it.gameStatus, it.currentTurn, it.gameResult)
            )
        }
    }

    fun makeMove(move: ChessMove) {
        val piece = _uiState.value.board[move.from.index] ?: return
        if (piece.type == PieceType.PAWN && (move.to.row == 0 || move.to.row == 7)) {
            pendingPromotionMove = move.copy(promotion = null)
            _uiState.update {
                it.copy(
                    selectedPosition = null,
                    legalMoves = emptySet(),
                    captureTargets = emptySet(),
                    isPromotionDialogVisible = true,
                    statusMessage = text(R.string.local_two_player_choose_promotion)
                )
            }
            return
        }
        applyMove(move)
    }

    fun onPromotionSelected(pieceType: PieceType) {
        val move = pendingPromotionMove ?: return
        pendingPromotionMove = null
        val result = logic.completePromotion(pieceType, move)
        publishResult(result)
    }

    fun undoMove() {
        if (!logic.canUndo()) return
        pendingPromotionMove = null
        logic.undoLastMove()
        _uiState.value = buildState(
            whitePlayerName = _uiState.value.whitePlayerName,
            blackPlayerName = _uiState.value.blackPlayerName
        )
    }

    fun requestRestart() {
        _uiState.update { it.copy(isRestartDialogVisible = true) }
    }

    fun confirmRestart() {
        val whiteName = _uiState.value.whitePlayerName
        val blackName = _uiState.value.blackPlayerName
        logic.restart()
        pendingPromotionMove = null
        gameSessionId = UUID.randomUUID().toString()
        gameStartedElapsedRealtime = SystemClock.elapsedRealtime()
        hasSavedCurrentMatch = false
        _uiState.value = buildState(
            whitePlayerName = whiteName,
            blackPlayerName = blackName
        )
    }

    fun cancelRestart() {
        _uiState.update { it.copy(isRestartDialogVisible = false) }
    }

    fun requestResign() {
        _uiState.update { it.copy(isResignDialogVisible = true) }
    }

    fun confirmResign() {
        val result = logic.resign(_uiState.value.currentTurn)
        val localized = localizeResult(result)
        _uiState.update {
            it.copy(
                gameStatus = GameStatus.RESIGNED,
                gameResult = localized,
                isResignDialogVisible = false,
                isResultDialogVisible = true,
                selectedPosition = null,
                legalMoves = emptySet(),
                captureTargets = emptySet(),
                statusMessage = localized.title
            )
        }
        saveCompletedMatchIfNeeded(_uiState.value)
    }

    fun cancelResign() {
        _uiState.update { it.copy(isResignDialogVisible = false) }
    }

    fun onMoveAnimationFinished() {
        _uiState.update { it.copy(isAnimatingMove = false) }
    }

    fun onResultDialogShown() {
        _uiState.update { it.copy(isResultDialogVisible = it.gameResult != null) }
    }

    fun restartAfterResult() {
        confirmRestart()
    }

    fun returnToHome() = Unit

    private fun applyMove(move: ChessMove) {
        val result = logic.makeMove(move)
        publishResult(result)
    }

    private fun publishResult(result: LocalTwoPlayerGameLogic.MoveExecutionResult) {
        val state = result.boardState
        val status = result.evaluation.status
        val gameResult = result.evaluation.result?.let(::localizeResult)
        _uiState.update {
            it.copy(
                board = state.board,
                currentTurn = state.currentTurn,
                selectedPosition = null,
                legalMoves = emptySet(),
                captureTargets = emptySet(),
                lastMove = result.lastMove,
                checkedKingPosition = result.evaluation.checkedKingPosition,
                gameStatus = status,
                gameResult = gameResult,
                isAnimatingMove = gameResult == null,
                isPromotionDialogVisible = false,
                isResultDialogVisible = gameResult != null,
                capturedWhitePieces = result.capturedWhitePieces,
                capturedBlackPieces = result.capturedBlackPieces,
                moveNumber = state.moveNumber,
                statusMessage = statusText(status, state.currentTurn, gameResult),
                canUndo = logic.canUndo()
            )
        }
        if (_uiState.value.isAnimatingMove) onMoveAnimationFinished()
        saveCompletedMatchIfNeeded(_uiState.value)
    }

    private fun buildState(
        whitePlayerName: String = text(R.string.local_two_player_white_name),
        blackPlayerName: String = text(R.string.local_two_player_black_name)
    ): LocalTwoPlayerUiState {
        val state = logic.currentBoardState()
        val evaluation = logic.evaluateGameState()
        val result = evaluation.result?.let(::localizeResult)
        return LocalTwoPlayerUiState(
            board = state.board,
            currentTurn = state.currentTurn,
            lastMove = logic.lastMove(),
            checkedKingPosition = evaluation.checkedKingPosition,
            gameStatus = evaluation.status,
            gameResult = result,
            isResultDialogVisible = result != null,
            capturedWhitePieces = logic.capturedWhitePieces(),
            capturedBlackPieces = logic.capturedBlackPieces(),
            moveNumber = state.moveNumber,
            whitePlayerName = whitePlayerName,
            blackPlayerName = blackPlayerName,
            statusMessage = statusText(evaluation.status, state.currentTurn, result),
            canUndo = logic.canUndo()
        )
    }

    private fun statusText(status: GameStatus, turn: PieceColor, result: GameResult?): String {
        result?.let { return it.title }
        return when (status) {
            GameStatus.PLAYING -> if (turn == PieceColor.WHITE) {
                text(R.string.local_two_player_white_turn)
            } else {
                text(R.string.local_two_player_black_turn)
            }
            GameStatus.CHECK -> if (turn == PieceColor.WHITE) {
                text(R.string.local_two_player_white_check)
            } else {
                text(R.string.local_two_player_black_check)
            }
            GameStatus.CHECKMATE -> text(R.string.local_two_player_checkmate)
            GameStatus.STALEMATE,
            GameStatus.DRAW_INSUFFICIENT_MATERIAL,
            GameStatus.DRAW_FIFTY_MOVE,
            GameStatus.DRAW_THREEFOLD_REPETITION -> text(R.string.local_two_player_draw)
            GameStatus.RESIGNED -> text(R.string.local_two_player_resigned)
        }
    }

    private fun localizeResult(result: GameResult): GameResult {
        val title = when (result.winner) {
            PieceColor.WHITE -> text(R.string.local_two_player_white_wins)
            PieceColor.BLACK -> text(R.string.local_two_player_black_wins)
            null -> text(R.string.local_two_player_draw)
        }
        val message = when (result.reason) {
            com.example.chess.model.GameEndReason.CHECKMATE -> if (result.winner == PieceColor.WHITE) {
                text(R.string.local_two_player_white_checkmate_message)
            } else {
                text(R.string.local_two_player_black_checkmate_message)
            }
            com.example.chess.model.GameEndReason.STALEMATE -> text(R.string.local_two_player_stalemate_message)
            com.example.chess.model.GameEndReason.INSUFFICIENT_MATERIAL -> text(R.string.local_two_player_insufficient_material_message)
            com.example.chess.model.GameEndReason.FIFTY_MOVE_RULE -> text(R.string.local_two_player_fifty_move_message)
            com.example.chess.model.GameEndReason.THREEFOLD_REPETITION -> text(R.string.local_two_player_threefold_message)
            com.example.chess.model.GameEndReason.PLAYER_RESIGNED -> if (result.winner == PieceColor.WHITE) {
                text(R.string.local_two_player_black_resigned_message)
            } else {
                text(R.string.local_two_player_white_resigned_message)
            }
            com.example.chess.model.GameEndReason.AI_RESIGNED -> result.message
        }
        return result.copy(title = title, message = message)
    }

    private fun text(resId: Int): String = getApplication<Application>().getString(resId)

    private fun saveCompletedMatchIfNeeded(state: LocalTwoPlayerUiState) {
        val result = state.gameResult ?: return
        if (hasSavedCurrentMatch) return
        hasSavedCurrentMatch = true
        viewModelScope.launch {
            runCatching {
                saveMatchHistoryUseCase(
                    MatchHistory(
                        id = 0L,
                        gameSessionId = gameSessionId,
                        gameMode = GameMode.LOCAL_TWO_PLAYER,
                        result = result.toMatchResult(),
                        winnerColor = result.winner,
                        endReason = result.reason,
                        aiDifficulty = null,
                        whitePlayerName = state.whitePlayerName,
                        blackPlayerName = state.blackPlayerName,
                        totalMoves = state.moveNumber,
                        durationSeconds = ((SystemClock.elapsedRealtime() - gameStartedElapsedRealtime) / 1000L)
                            .coerceAtLeast(0L),
                        completedAt = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    private fun GameResult.toMatchResult(): MatchResult =
        when (type) {
            GameResultType.PLAYER_WIN,
            GameResultType.WHITE_WIN -> MatchResult.WHITE_WIN
            GameResultType.AI_WIN,
            GameResultType.BLACK_WIN -> MatchResult.BLACK_WIN
            GameResultType.DRAW -> MatchResult.DRAW
        }
}
