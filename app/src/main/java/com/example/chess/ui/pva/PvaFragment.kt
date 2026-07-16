package com.example.chess.ui.pva

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.example.chess.R
import com.example.chess.ui.home.HomeFragment
import com.example.chess.model.ChessPiece
import com.example.chess.model.ChessMove
import com.example.chess.model.ChessPosition
import com.example.chess.model.Difficulty
import com.example.chess.model.GameStatus
import com.example.chess.model.GameResult
import com.example.chess.model.GameResultType
import com.example.chess.model.PieceColor
import com.example.chess.model.PieceType
import com.example.chess.model.PvaUiState
import com.example.chess.ui.common.setSingleClickListener
import com.example.chess.utils.ChessSoundManager
import com.example.chess.utils.FirebaseTracker
import kotlinx.coroutines.launch

class PvaFragment : Fragment() {

    private val viewModel: PvaViewModel by viewModels()
    private val aiLevel: String
        get() = requireArguments().getString(ARG_AI_LEVEL, DEFAULT_AI_LEVEL)

    private lateinit var board: GridLayout
    private lateinit var opponentCard: View
    private lateinit var playerCard: View
    private lateinit var aiLevelText: TextView
    private lateinit var analyzeButton: ImageView
    private lateinit var undoButton: ImageView
    private lateinit var hintButton: ImageView
    private lateinit var resetButton: ImageView
    private lateinit var soundManager: ChessSoundManager
    private var lastSoundMove: ChessMove? = null
    private var hasObservedMoveState = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_pva, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        board = view.findViewById(R.id.boardPreview)
        soundManager = ChessSoundManager(requireContext(), viewLifecycleOwner.lifecycleScope)
        opponentCard = view.findViewById(R.id.opponentCard)
        playerCard = view.findViewById(R.id.playerCard)
        aiLevelText = view.findViewById(R.id.aiLevelText)
        analyzeButton = view.findViewById(R.id.analyzeButton)
        undoButton = view.findViewById(R.id.undoButton)
        hintButton = view.findViewById(R.id.hintButton)
        resetButton = view.findViewById(R.id.resetButton)
        view.findViewById<View>(R.id.backButton).setSingleClickListener {
            parentFragmentManager.popBackStack()
        }
        analyzeButton.setSingleClickListener { viewModel.analyzePosition() }
        undoButton.setSingleClickListener { viewModel.undoMove() }
        hintButton.setSingleClickListener { viewModel.showHint() }
        resetButton.setSingleClickListener { viewModel.restartGame() }
        childFragmentManager.setFragmentResultListener(
            GameResultDialogFragment.REQUEST_KEY,
            viewLifecycleOwner
        ) { _, bundle ->
            when (bundle.getString(GameResultDialogFragment.ACTION_KEY)) {
                GameResultDialogFragment.ACTION_PLAY_AGAIN -> {
                    FirebaseTracker.logGameStart("player_vs_ai", aiLevel)
                    viewModel.restartGame()
                }
                GameResultDialogFragment.ACTION_MAIN_MENU -> parentFragmentManager.beginTransaction()
                    .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
                    .replace(R.id.fragmentContainer, HomeFragment())
                    .commit()
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.uiState.collect { state ->
                render(state)
            }
        }

        viewModel.startGame(Difficulty.fromHomeLevel(aiLevel))
    }

    private fun render(state: PvaUiState) {
        val elo = when (state.difficulty) {
            Difficulty.EASY -> "1400"
            Difficulty.MEDIUM -> "1900"
            Difficulty.HARD -> "2600"
        }
        aiLevelText.text = getString(R.string.pva_opponent_elo, elo)
        renderTurnHighlight(state)
        renderBottomBar(state)
        playMoveSoundIfNeeded(state)
        renderBoard(state)
        if (state.isPromotionDialogVisible) showPromotionDialog()
        if (state.isGameOverDialogVisible && state.gameResult != null) showGameResultDialog(state)
    }

    private fun playMoveSoundIfNeeded(state: PvaUiState) {
        val move = state.lastMove
        if (hasObservedMoveState && move != null && move != lastSoundMove) {
            soundManager.playMove()
        }
        lastSoundMove = move
        hasObservedMoveState = true
    }

    override fun onDestroyView() {
        if (::soundManager.isInitialized) {
            soundManager.release()
        }
        super.onDestroyView()
    }

    private fun renderTurnHighlight(state: PvaUiState) {
        val isGameActive = state.gameResult == null && !state.isPromotionDialogVisible
        val isPlayerTurn = isGameActive && state.currentTurn == PieceColor.WHITE && !state.isAiThinking
        val isAiTurn = isGameActive && (state.currentTurn == PieceColor.BLACK || state.isAiThinking)

        setCardHighlight(
            card = playerCard,
            active = isPlayerTurn,
            activeBackground = R.drawable.bg_game_card_active_player
        )
        setCardHighlight(
            card = opponentCard,
            active = isAiTurn,
            activeBackground = R.drawable.bg_game_card_active_ai
        )
    }

    private fun setCardHighlight(card: View, active: Boolean, activeBackground: Int) {
        card.setBackgroundResource(if (active) activeBackground else R.drawable.bg_game_card)
        card.alpha = if (active) 1f else 0.76f
        card.scaleX = if (active) 1.012f else 1f
        card.scaleY = if (active) 1.012f else 1f
    }

    private fun renderBoard(state: PvaUiState) {
        board.removeAllViews()
        state.board.forEachIndexed { index, piece ->
            val position = ChessPosition.fromIndex(index)
            board.addView(createSquare(position, piece, state))
        }
    }

    private fun createSquare(position: ChessPosition, piece: ChessPiece?, state: PvaUiState): FrameLayout {
        val isLightSquare = (position.row + position.column) % 2 == 1
        val isSelected = state.selectedPosition == position
        val isLegal = position in state.legalMoves
        val isHint = state.hintMove?.from == position || state.hintMove?.to == position
        val isLegalCaptureTarget = isLegal && piece?.color == PieceColor.BLACK
        val isLastMove = state.lastMove?.from == position || state.lastMove?.to == position
        val isCheckedKing = state.checkedKingPosition == position

        return FrameLayout(requireContext()).apply {
            layoutParams = GridLayout.LayoutParams(
                GridLayout.spec(position.row, 1, 1f),
                GridLayout.spec(position.column, 1, 1f)
            ).apply {
                width = 0
                height = 0
            }
            setBackgroundResource(
                when {
                    isCheckedKing -> R.drawable.bg_board_check
                    isLegalCaptureTarget -> R.drawable.bg_board_capture
                    isSelected || isHint || isLastMove -> R.drawable.bg_board_focus
                    isLightSquare -> R.drawable.bg_board_tile_light
                    else -> R.drawable.bg_board_tile_dark
                }
            )
            setOnClickListener { viewModel.onSquareClicked(position) }

            if (isLegal && piece == null) {
                addView(
                    View(context).apply {
                        background = ContextCompat.getDrawable(context, R.drawable.bg_move_dot)
                        alpha = 0.82f
                    },
                    FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER)
                )
            }
            if (isLegal && piece != null && !isLegalCaptureTarget) {
                foreground = ContextCompat.getDrawable(context, R.drawable.bg_board_focus)
            }
            if (piece != null) {
                val pieceView = pieceText(piece)
                addView(pieceView, FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                ))
                if (isCheckedKing && piece.type == PieceType.KING) {
                    pieceView.post { shakeKing(pieceView) }
                }
            }
        }
    }

    private fun pieceText(piece: ChessPiece): TextView =
        TextView(requireContext()).apply {
            gravity = Gravity.CENTER
            includeFontPadding = false
            text = pieceGlyph(piece)
            textSize = if (piece.color == PieceColor.BLACK) 30f else 28f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            if (piece.color == PieceColor.BLACK) {
                setTextColor(ContextCompat.getColor(context, R.color.cyber_surface_lowest))
                setShadowLayer(
                    8f,
                    0f,
                    0f,
                    ContextCompat.getColor(context, R.color.cyber_cyan_bright)
                )
                alpha = 1f
            } else {
                setTextColor(Color.WHITE)
                setShadowLayer(4f, 0f, 0f, Color.BLACK)
            }
        }

    private fun shakeKing(view: View) {
        view.animate()
            .translationX(dp(3).toFloat())
            .setDuration(55L)
            .withEndAction {
                view.animate()
                    .translationX((-dp(3)).toFloat())
                    .setDuration(55L)
                    .withEndAction {
                        view.animate()
                            .translationX(0f)
                            .setDuration(55L)
                            .start()
                    }
                    .start()
            }
            .start()
    }

    private fun renderBottomBar(state: PvaUiState) {
        val canUseTurnAction = state.gameResult == null &&
            !state.isAiThinking &&
            !state.isAnimatingMove &&
            !state.isPromotionDialogVisible &&
            state.currentTurn == PieceColor.WHITE
        setActionState(analyzeButton, canUseTurnAction, active = true)
        setActionState(hintButton, canUseTurnAction, active = state.hintMove != null)
        setActionState(undoButton, state.gameResult == null && !state.isAiThinking, active = false)
        setActionState(resetButton, !state.isAiThinking, active = false)
    }

    private fun setActionState(view: ImageView, enabled: Boolean, active: Boolean) {
        view.isEnabled = enabled
        view.alpha = if (enabled) 1f else 0.42f
        view.setColorFilter(
            ContextCompat.getColor(
                requireContext(),
                if (active && enabled) R.color.cyber_cyan else R.color.cyber_text_muted
            )
        )
    }

    private fun showPromotionDialog() {
        if (childFragmentManager.findFragmentByTag(PromotionDialogFragment.TAG) != null) return
        PromotionDialogFragment { pieceType ->
            viewModel.onPromotionSelected(pieceType)
        }.show(childFragmentManager, PromotionDialogFragment.TAG)
    }

    private fun showGameResultDialog(state: PvaUiState) {
        if (childFragmentManager.findFragmentByTag(GameResultDialogFragment.TAG) != null) return
        val result = state.gameResult ?: return
        FirebaseTracker.logGameEnd(
            mode = "player_vs_ai",
            result = result.type.name,
            reason = result.reason.name,
            moves = state.moveNumber
        )
        GameResultDialogFragment.newInstance(
            type = result.type,
            title = localizedResultTitle(result),
            message = localizedResultMessage(result),
            difficulty = state.difficulty.name,
            moveCount = state.moveNumber,
            reason = localizedReason(result.reason)
        ).show(childFragmentManager, GameResultDialogFragment.TAG)
    }

    private fun localizedResultTitle(result: GameResult): String =
        when (result.type) {
            GameResultType.PLAYER_WIN,
            GameResultType.WHITE_WIN -> getString(R.string.pva_result_player_win_title)
            GameResultType.AI_WIN,
            GameResultType.BLACK_WIN -> if (result.reason == com.example.chess.model.GameEndReason.PLAYER_RESIGNED) {
                getString(R.string.pva_result_resigned_title)
            } else {
                getString(R.string.pva_result_ai_win_title)
            }
            GameResultType.DRAW -> getString(R.string.pva_result_draw_title)
        }

    private fun localizedResultMessage(result: GameResult): String =
        when (result.type) {
            GameResultType.PLAYER_WIN,
            GameResultType.WHITE_WIN -> getString(R.string.pva_result_player_win_message)
            GameResultType.AI_WIN,
            GameResultType.BLACK_WIN -> if (result.reason == com.example.chess.model.GameEndReason.PLAYER_RESIGNED) {
                getString(R.string.pva_result_resigned_message)
            } else {
                getString(R.string.pva_result_ai_win_message)
            }
            GameResultType.DRAW -> getString(R.string.pva_result_draw_message)
        }

    private fun localizedReason(reason: com.example.chess.model.GameEndReason): String =
        when (reason) {
            com.example.chess.model.GameEndReason.CHECKMATE -> getString(R.string.history_reason_checkmate)
            com.example.chess.model.GameEndReason.STALEMATE -> getString(R.string.history_reason_stalemate)
            com.example.chess.model.GameEndReason.INSUFFICIENT_MATERIAL -> getString(R.string.history_reason_insufficient_material)
            com.example.chess.model.GameEndReason.FIFTY_MOVE_RULE -> getString(R.string.history_reason_fifty_move)
            com.example.chess.model.GameEndReason.THREEFOLD_REPETITION -> getString(R.string.history_reason_threefold)
            com.example.chess.model.GameEndReason.PLAYER_RESIGNED -> getString(R.string.history_reason_player_resigned)
            com.example.chess.model.GameEndReason.AI_RESIGNED -> getString(R.string.history_reason_ai_resigned)
        }

    private fun pieceGlyph(piece: ChessPiece): String {
        val codePoint = when (piece.type) {
            PieceType.KING -> if (piece.color == PieceColor.WHITE) 0x2654 else 0x265A
            PieceType.QUEEN -> if (piece.color == PieceColor.WHITE) 0x2655 else 0x265B
            PieceType.ROOK -> if (piece.color == PieceColor.WHITE) 0x2656 else 0x265C
            PieceType.BISHOP -> if (piece.color == PieceColor.WHITE) 0x2657 else 0x265D
            PieceType.KNIGHT -> if (piece.color == PieceColor.WHITE) 0x2658 else 0x265E
            PieceType.PAWN -> if (piece.color == PieceColor.WHITE) 0x2659 else 0x265F
        }
        return String(Character.toChars(codePoint))
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val ARG_AI_LEVEL = "ai_level"
        private const val DEFAULT_AI_LEVEL = "STD"

        fun newInstance(aiLevel: String): PvaFragment = PvaFragment().apply {
            arguments = Bundle().apply {
                putString(ARG_AI_LEVEL, aiLevel)
            }
        }
    }
}
