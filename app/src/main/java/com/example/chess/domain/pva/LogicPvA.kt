package com.example.chess.domain.pva

import com.example.chess.domain.ai.ChessAI
import com.example.chess.domain.ai.AdaptiveAiMemory
import com.example.chess.domain.ai.EasyChessAI
import com.example.chess.domain.ai.HardChessAI
import com.example.chess.domain.ai.MediumChessAI
import com.example.chess.domain.engine.ChessEngine
import com.example.chess.model.BoardState
import com.example.chess.model.ChessMove
import com.example.chess.model.ChessPiece
import com.example.chess.model.ChessPosition
import com.example.chess.model.Difficulty
import com.example.chess.model.GameEndReason
import com.example.chess.model.GameResult
import com.example.chess.model.GameResultType
import com.example.chess.model.GameStatus
import com.example.chess.model.PieceColor
import com.example.chess.model.PvaUiState

class LogicPvA(
    private val text: PvaText = PvaText(),
    private val engine: ChessEngine = ChessEngine(),
    private val easyAi: ChessAI = EasyChessAI(),
    private val mediumAi: ChessAI = MediumChessAI(),
    private val hardAi: ChessAI = HardChessAI()
) {
    private var state: BoardState = BoardState.initial()
    private var difficulty: Difficulty = Difficulty.EASY
    private var lastMove: ChessMove? = null
    private var previousAiMove: ChessMove? = null
    private val history = mutableListOf<Snapshot>()
    private val capturedWhite = mutableListOf<ChessPiece>()
    private val capturedBlack = mutableListOf<ChessPiece>()

    fun startGame(difficulty: Difficulty): PvaUiState {
        this.difficulty = difficulty
        state = BoardState.initial()
        lastMove = null
        previousAiMove = null
        history.clear()
        capturedWhite.clear()
        capturedBlack.clear()
        AdaptiveAiMemory.startGame()
        return uiState(text.whiteToMove)
    }

    fun legalMovesFrom(position: ChessPosition): List<ChessMove> =
        engine.legalMovesFrom(state, position)

    fun legalMovesForHuman(): List<ChessMove> =
        engine.legalMoves(state, PieceColor.WHITE)

    fun makeHumanMove(move: ChessMove): PvaUiState {
        saveSnapshot()
        applyMove(move)
        learnIfAiWasDefeated()
        return uiState(statusMessage())
    }

    fun makeAiMove(move: ChessMove): PvaUiState {
        if (difficulty == Difficulty.HARD) {
            AdaptiveAiMemory.rememberChoice(state.positionHash(), move)
        }
        applyMove(move)
        return uiState(statusMessage())
    }

    suspend fun requestAiMove(): ChessMove? {
        val ai = when (difficulty) {
            Difficulty.EASY -> easyAi
            Difficulty.MEDIUM -> mediumAi
            Difficulty.HARD -> hardAi
        }
        return ai.findBestMove(state, difficulty, previousAiMove)
    }

    fun undoPair(): PvaUiState {
        val snapshot = history.removeLastOrNull() ?: return uiState(text.nothingToUndo)
        restore(snapshot)
        return uiState(text.moveUndone)
    }

    fun resign(): PvaUiState =
        uiState(
            text.playerResigned,
            statusOverride = GameStatus.RESIGNED,
            resultOverride = GameResult(
                type = GameResultType.AI_WIN,
                reason = GameEndReason.PLAYER_RESIGNED,
                winner = PieceColor.BLACK,
                title = text.resignedTitle,
                message = text.resignedMessage
            )
        )

    fun currentBoardState(): BoardState = state

    fun currentPositionHash(): Long = state.positionHash()

    fun isAiTurnActive(): Boolean =
        state.currentTurn == PieceColor.BLACK && !engine.evaluateGameState(state).status.isGameOver()

    fun isLegalCurrentMove(move: ChessMove): Boolean =
        move in engine.legalMoves(state, state.currentTurn)

    fun uiState(
        message: String = statusMessage(),
        selected: ChessPosition? = null,
        legalTargets: Set<ChessPosition> = emptySet(),
        hintMove: ChessMove? = null,
        isAiThinking: Boolean = false,
        isPromotionDialogVisible: Boolean = false,
        statusOverride: GameStatus? = null,
        resultOverride: GameResult? = null
    ): PvaUiState {
        val evaluation = engine.evaluateGameState(state)
        val status = statusOverride ?: evaluation.status
        val result = resultOverride ?: evaluation.result
        return PvaUiState(
            board = state.board,
            currentTurn = state.currentTurn,
            selectedPosition = selected,
            legalMoves = legalTargets,
            hintMove = hintMove,
            lastMove = lastMove,
            difficulty = difficulty,
            isAiThinking = isAiThinking,
            isPromotionDialogVisible = isPromotionDialogVisible,
            gameStatus = status,
            gameResult = result,
            isGameOverDialogVisible = result != null,
            winner = result?.winner,
            checkedKingPosition = evaluation.checkedKingPosition,
            capturedWhitePieces = capturedWhite.toList(),
            capturedBlackPieces = capturedBlack.toList(),
            moveNumber = state.moveNumber,
            statusMessage = message
        )
    }

    private fun applyMove(move: ChessMove) {
        val captured = move.capturedPiece ?: state.pieceAt(move.to)
        if (captured?.color == PieceColor.WHITE) capturedWhite += captured
        if (captured?.color == PieceColor.BLACK) capturedBlack += captured
        state = engine.makeMove(state, move)
        lastMove = move
        if (state.currentTurn == PieceColor.WHITE) previousAiMove = move
    }

    private fun learnIfAiWasDefeated() {
        if (difficulty != Difficulty.HARD) return
        val result = engine.evaluateGameState(state).result ?: return
        if (result.winner == PieceColor.WHITE) {
            AdaptiveAiMemory.learnFromDefeat()
        }
    }

    private fun statusMessage(): String {
        val evaluation = engine.evaluateGameState(state)
        evaluation.result?.let { return resultTitle(it) }
        return when (evaluation.status) {
            GameStatus.PLAYING -> if (state.currentTurn == PieceColor.WHITE) text.yourTurn else text.aiTurn
            GameStatus.CHECK -> if (state.currentTurn == PieceColor.WHITE) text.youInCheck else text.aiInCheck
            GameStatus.CHECKMATE -> text.checkmate
            GameStatus.STALEMATE -> text.draw
            GameStatus.DRAW_INSUFFICIENT_MATERIAL -> text.draw
            GameStatus.DRAW_FIFTY_MOVE -> text.draw
            GameStatus.DRAW_THREEFOLD_REPETITION -> text.draw
            GameStatus.RESIGNED -> text.resigned
        }
    }

    private fun resultTitle(result: GameResult): String =
        when (result.type) {
            GameResultType.PLAYER_WIN,
            GameResultType.WHITE_WIN -> text.playerWinTitle
            GameResultType.AI_WIN,
            GameResultType.BLACK_WIN -> text.aiWinTitle
            GameResultType.DRAW -> text.drawTitle
        }

    private fun saveSnapshot() {
        history += Snapshot(state, lastMove, previousAiMove, capturedWhite.toList(), capturedBlack.toList())
    }

    private fun restore(snapshot: Snapshot) {
        state = snapshot.state
        lastMove = snapshot.lastMove
        previousAiMove = snapshot.previousAiMove
        capturedWhite.clear()
        capturedWhite += snapshot.capturedWhite
        capturedBlack.clear()
        capturedBlack += snapshot.capturedBlack
    }

    private data class Snapshot(
        val state: BoardState,
        val lastMove: ChessMove?,
        val previousAiMove: ChessMove?,
        val capturedWhite: List<ChessPiece>,
        val capturedBlack: List<ChessPiece>
    )
}

data class PvaText(
    val whiteToMove: String = "White to move",
    val yourTurn: String = "Your turn",
    val aiTurn: String = "AI to move",
    val youInCheck: String = "Your king is in check!",
    val aiInCheck: String = "AI king is in check!",
    val checkmate: String = "Checkmate",
    val draw: String = "Draw",
    val resigned: String = "Resigned",
    val nothingToUndo: String = "Nothing to undo",
    val moveUndone: String = "Move undone",
    val playerResigned: String = "You resigned",
    val playerWinTitle: String = "Victory!",
    val aiWinTitle: String = "Defeat",
    val drawTitle: String = "Draw",
    val resignedTitle: String = "You resigned",
    val resignedMessage: String = "The AI wins."
)
