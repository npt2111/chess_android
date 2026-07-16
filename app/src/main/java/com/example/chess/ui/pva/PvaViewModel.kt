package com.example.chess.ui.pva

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.chess.R
import com.example.chess.domain.ai.AdaptiveAiMemory
import com.example.chess.di.DatabaseModule
import com.example.chess.domain.history.model.MatchHistory
import com.example.chess.domain.history.model.MatchResult
import com.example.chess.domain.history.usecase.SaveMatchHistoryUseCase
import com.example.chess.domain.pva.LogicPvA
import com.example.chess.domain.pva.PvaText
import com.example.chess.model.ChessMove
import com.example.chess.model.ChessPosition
import com.example.chess.model.Difficulty
import com.example.chess.model.GameResult
import com.example.chess.model.GameResultType
import com.example.chess.model.GameMode
import com.example.chess.model.GameStatus
import com.example.chess.model.PieceColor
import com.example.chess.model.PieceType
import com.example.chess.model.PvaUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

class PvaViewModel(
    application: Application
) : AndroidViewModel(application) {
    private val logic: LogicPvA = LogicPvA(
        text = PvaText(
            whiteToMove = application.getString(R.string.pva_white_to_move),
            yourTurn = application.getString(R.string.pva_your_turn),
            aiTurn = application.getString(R.string.pva_ai_turn),
            youInCheck = application.getString(R.string.pva_you_in_check),
            aiInCheck = application.getString(R.string.pva_ai_in_check),
            checkmate = application.getString(R.string.pva_checkmate),
            draw = application.getString(R.string.pva_draw),
            resigned = application.getString(R.string.pva_resigned),
            nothingToUndo = application.getString(R.string.pva_nothing_to_undo),
            moveUndone = application.getString(R.string.pva_move_undone),
            playerResigned = application.getString(R.string.pva_player_resigned),
            playerWinTitle = application.getString(R.string.pva_result_player_win_title),
            aiWinTitle = application.getString(R.string.pva_result_ai_win_title),
            drawTitle = application.getString(R.string.pva_result_draw_title),
            resignedTitle = application.getString(R.string.pva_result_resigned_title),
            resignedMessage = application.getString(R.string.pva_result_resigned_message)
        )
    )
    private val saveMatchHistoryUseCase = SaveMatchHistoryUseCase(
        DatabaseModule.provideMatchHistoryRepository(application)
    )
    private val _uiState = MutableStateFlow(logic.startGame(Difficulty.EASY))
    val uiState = _uiState.asStateFlow()

    private var aiJob: Job? = null
    private var pendingPromotionMove: ChessMove? = null
    private var gameSessionId: String = UUID.randomUUID().toString()
    private var gameStartedElapsedRealtime: Long = SystemClock.elapsedRealtime()
    private var hasSavedCurrentMatch: Boolean = false

    init {
        AdaptiveAiMemory.importSnapshot(
            application.getSharedPreferences(AI_MEMORY_PREFS, android.content.Context.MODE_PRIVATE)
                .getString(KEY_GM_MEMORY, "")
                .orEmpty()
        )
    }

    fun startGame(difficulty: Difficulty) {
        aiJob?.cancel()
        pendingPromotionMove = null
        gameSessionId = UUID.randomUUID().toString()
        gameStartedElapsedRealtime = SystemClock.elapsedRealtime()
        hasSavedCurrentMatch = false
        _uiState.value = logic.startGame(difficulty)
    }

    fun onSquareClicked(position: ChessPosition) {
        val state = _uiState.value
        if (state.gameResult != null || state.isAiThinking || state.isAnimatingMove || state.isPromotionDialogVisible || state.gameStatus.isFinished()) {
            return
        }
        if (state.currentTurn != PieceColor.WHITE) return

        val selected = state.selectedPosition
        if (selected == null) {
            selectPiece(position)
            return
        }

        val tappedPiece = state.board[position.index]
        if (tappedPiece?.color == PieceColor.WHITE) {
            selectPiece(position)
            return
        }

        val move = logic.legalMovesFrom(selected).firstOrNull { it.to == position }
        if (move != null) {
            makeHumanMove(move)
        } else {
            clearSelection()
        }
    }

    fun selectPiece(position: ChessPosition) {
        val piece = _uiState.value.board[position.index] ?: return
        if (piece.color != PieceColor.WHITE || _uiState.value.currentTurn != PieceColor.WHITE) return
        val moves = logic.legalMovesFrom(position)
        _uiState.value = logic.uiState(
            message = getApplication<Application>().getString(R.string.pva_select_target),
            selected = position,
            legalTargets = moves.map { it.to }.toSet()
        )
    }

    fun clearSelection() {
        _uiState.value = logic.uiState()
    }

    fun analyzePosition() {
        if (!canUseBottomAction()) return
        _uiState.value = logic.uiState(message = getApplication<Application>().getString(R.string.pva_analyze_ready))
    }

    fun showHint() {
        if (!canUseBottomAction()) return
        val move = logic.legalMovesForHuman()
            .sortedWith(compareByDescending<ChessMove> { it.capturedPiece != null }
                .thenBy { kotlin.math.abs(3 - it.to.row) + kotlin.math.abs(3 - it.to.column) })
            .firstOrNull()
        if (move == null) {
            _uiState.value = logic.uiState(message = getApplication<Application>().getString(R.string.pva_no_hint))
            return
        }
        _uiState.value = logic.uiState(
            message = getApplication<Application>().getString(R.string.pva_hint_ready),
            selected = move.from,
            legalTargets = setOf(move.to),
            hintMove = move
        )
    }

    fun makeHumanMove(move: ChessMove) {
        val piece = _uiState.value.board[move.from.index]
        if (piece?.type == PieceType.PAWN && move.to.row == 0 && move.promotion == PieceType.QUEEN) {
            pendingPromotionMove = move
            _uiState.value = logic.uiState(
                message = getApplication<Application>().getString(R.string.pva_choose_promotion),
                isPromotionDialogVisible = true
            )
            return
        }
        _uiState.value = logic.makeHumanMove(move).also { saveCompletedMatchIfNeeded(it) }
        if (!_uiState.value.gameStatus.isFinished()) requestAiMove()
    }

    fun requestAiMove() {
        if (_uiState.value.gameResult != null || _uiState.value.gameStatus.isFinished()) return
        aiJob?.cancel()
        val searchPositionHash = logic.currentPositionHash()
        _uiState.value = logic.uiState(message = getApplication<Application>().getString(R.string.pva_ai_thinking), isAiThinking = true)
        aiJob = viewModelScope.launch {
            val move = runCatching {
                withContext(Dispatchers.Default) {
                    logic.requestAiMove()
                }
            }.getOrNull()
            if (move == null) {
                _uiState.value = logic.uiState(getApplication<Application>().getString(R.string.pva_ai_no_legal_move))
                return@launch
            }
            if (
                logic.currentPositionHash() != searchPositionHash ||
                !logic.isAiTurnActive() ||
                !logic.isLegalCurrentMove(move)
            ) {
                return@launch
            }
            _uiState.value = logic.makeAiMove(move).also { saveCompletedMatchIfNeeded(it) }
        }
    }

    fun onPromotionSelected(pieceType: PieceType) {
        val move = pendingPromotionMove ?: return
        pendingPromotionMove = null
        _uiState.value = logic.makeHumanMove(move.copy(promotion = pieceType)).also { saveCompletedMatchIfNeeded(it) }
        if (!_uiState.value.gameStatus.isFinished()) requestAiMove()
    }

    fun restartGame() {
        startGame(_uiState.value.difficulty)
    }

    fun undoMove() {
        aiJob?.cancel()
        pendingPromotionMove = null
        _uiState.value = logic.undoPair()
    }

    private fun canUseBottomAction(): Boolean {
        val state = _uiState.value
        return state.gameResult == null &&
            !state.isAiThinking &&
            !state.isAnimatingMove &&
            !state.isPromotionDialogVisible &&
            state.currentTurn == PieceColor.WHITE
    }

    fun resignGame() {
        aiJob?.cancel()
        _uiState.value = logic.resign().also { saveCompletedMatchIfNeeded(it) }
    }

    fun onMoveAnimationFinished() {
        _uiState.value = _uiState.value.copy(isAnimatingMove = false)
    }

    override fun onCleared() {
        aiJob?.cancel()
        super.onCleared()
    }

    private fun GameStatus.isFinished(): Boolean =
        isGameOver()

    private fun saveCompletedMatchIfNeeded(state: PvaUiState) {
        val result = state.gameResult ?: return
        if (hasSavedCurrentMatch) return
        hasSavedCurrentMatch = true
        viewModelScope.launch {
            runCatching {
                saveMatchHistoryUseCase(
                    MatchHistory(
                        id = 0L,
                        gameSessionId = gameSessionId,
                        gameMode = GameMode.PLAYER_VS_AI,
                        result = result.toMatchResult(),
                        winnerColor = result.winner,
                        endReason = result.reason,
                        aiDifficulty = state.difficulty,
                        whitePlayerName = getApplication<Application>().getString(R.string.pva_player),
                        blackPlayerName = getApplication<Application>().getString(R.string.pva_ai_name),
                        totalMoves = state.moveNumber,
                        durationSeconds = ((SystemClock.elapsedRealtime() - gameStartedElapsedRealtime) / 1000L)
                            .coerceAtLeast(0L),
                        completedAt = System.currentTimeMillis()
                    )
                )
                persistGmMemoryIfNeeded(state)
            }
        }
    }

    private fun persistGmMemoryIfNeeded(state: PvaUiState) {
        val result = state.gameResult ?: return
        if (state.difficulty != Difficulty.HARD || result.winner != PieceColor.WHITE) return
        getApplication<Application>()
            .getSharedPreferences(AI_MEMORY_PREFS, android.content.Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_GM_MEMORY, AdaptiveAiMemory.exportSnapshot())
            .apply()
    }

    private fun GameResult.toMatchResult(): MatchResult =
        when (type) {
            GameResultType.PLAYER_WIN,
            GameResultType.WHITE_WIN -> MatchResult.WHITE_WIN
            GameResultType.AI_WIN,
            GameResultType.BLACK_WIN -> MatchResult.BLACK_WIN
            GameResultType.DRAW -> MatchResult.DRAW
        }

    companion object {
        private const val AI_MEMORY_PREFS = "ai_memory"
        private const val KEY_GM_MEMORY = "gm_adaptive_memory"
    }
}
