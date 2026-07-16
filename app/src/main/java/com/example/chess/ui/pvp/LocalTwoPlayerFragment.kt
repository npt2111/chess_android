package com.example.chess.ui.pvp

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.chess.R
import com.example.chess.model.ChessPiece
import com.example.chess.model.ChessMove
import com.example.chess.model.ChessPosition
import com.example.chess.model.LocalTwoPlayerUiState
import com.example.chess.model.PieceColor
import com.example.chess.model.PieceType
import com.example.chess.ui.common.setSingleClickListener
import com.example.chess.ui.home.HomeFragment
import com.example.chess.utils.FirebaseTracker
import com.example.chess.utils.ChessSoundManager
import kotlinx.coroutines.launch

class LocalTwoPlayerFragment : Fragment() {

    private val viewModel: LocalTwoPlayerViewModel by viewModels()

    private lateinit var board: GridLayout
    private lateinit var blackPlayerCard: View
    private lateinit var whitePlayerCard: View
    private lateinit var blackPlayerName: TextView
    private lateinit var whitePlayerName: TextView
    private lateinit var blackPlayerStatus: TextView
    private lateinit var whitePlayerStatus: TextView
    private lateinit var blackCapturedText: TextView
    private lateinit var whiteCapturedText: TextView
    private lateinit var statusText: TextView
    private lateinit var undoButton: TextView
    private lateinit var restartButton: TextView
    private lateinit var resignButton: TextView
    private lateinit var soundManager: ChessSoundManager
    private var lastSoundMove: ChessMove? = null
    private var hasObservedMoveState = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_local_two_player, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        bindViews(view)
        soundManager = ChessSoundManager(requireContext(), viewLifecycleOwner.lifecycleScope)
        bindActions(view)
        bindDialogResults()

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state -> render(state) }
            }
        }
    }

    private fun bindViews(view: View) {
        board = view.findViewById(R.id.localBoard)
        blackPlayerCard = view.findViewById(R.id.blackPlayerCard)
        whitePlayerCard = view.findViewById(R.id.whitePlayerCard)
        blackPlayerName = view.findViewById(R.id.blackPlayerName)
        whitePlayerName = view.findViewById(R.id.whitePlayerName)
        blackPlayerStatus = view.findViewById(R.id.blackPlayerStatus)
        whitePlayerStatus = view.findViewById(R.id.whitePlayerStatus)
        blackCapturedText = view.findViewById(R.id.blackCapturedText)
        whiteCapturedText = view.findViewById(R.id.whiteCapturedText)
        statusText = view.findViewById(R.id.statusText)
        undoButton = view.findViewById(R.id.undoButton)
        restartButton = view.findViewById(R.id.restartButton)
        resignButton = view.findViewById(R.id.resignButton)
    }

    private fun bindActions(view: View) {
        view.findViewById<View>(R.id.backButton).setSingleClickListener {
            parentFragmentManager.popBackStack()
        }
        undoButton.setSingleClickListener { viewModel.undoMove() }
        restartButton.setSingleClickListener { viewModel.requestRestart() }
        resignButton.setSingleClickListener { viewModel.requestResign() }
    }

    private fun bindDialogResults() {
        childFragmentManager.setFragmentResultListener(
            LocalTwoPlayerResultDialogFragment.REQUEST_KEY,
            viewLifecycleOwner
        ) { _, bundle ->
            when (bundle.getString(LocalTwoPlayerResultDialogFragment.ACTION_KEY)) {
                LocalTwoPlayerResultDialogFragment.ACTION_PLAY_AGAIN -> {
                    FirebaseTracker.logGameStart("local_two_player")
                    viewModel.restartAfterResult()
                }
                LocalTwoPlayerResultDialogFragment.ACTION_MAIN_MENU -> parentFragmentManager.beginTransaction()
                    .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
                    .replace(R.id.fragmentContainer, HomeFragment())
                    .commit()
            }
        }
        childFragmentManager.setFragmentResultListener(
            LocalTwoPlayerRestartDialogFragment.REQUEST_KEY,
            viewLifecycleOwner
        ) { _, bundle ->
            when (bundle.getString(LocalTwoPlayerRestartDialogFragment.ACTION_KEY)) {
                LocalTwoPlayerRestartDialogFragment.ACTION_CONFIRM -> viewModel.confirmRestart()
                else -> viewModel.cancelRestart()
            }
        }
        childFragmentManager.setFragmentResultListener(
            LocalTwoPlayerResignDialogFragment.REQUEST_KEY,
            viewLifecycleOwner
        ) { _, bundle ->
            when (bundle.getString(LocalTwoPlayerResignDialogFragment.ACTION_KEY)) {
                LocalTwoPlayerResignDialogFragment.ACTION_CONFIRM -> viewModel.confirmResign()
                else -> viewModel.cancelResign()
            }
        }
    }

    private fun render(state: LocalTwoPlayerUiState) {
        renderPlayers(state)
        renderControls(state)
        playMoveSoundIfNeeded(state)
        renderBoard(state)
        if (state.isPromotionDialogVisible) showPromotionDialog(state)
        if (state.isRestartDialogVisible) showRestartDialog()
        if (state.isResignDialogVisible) showResignDialog(state)
        if (state.isResultDialogVisible && state.gameResult != null) showResultDialog(state)
    }

    private fun playMoveSoundIfNeeded(state: LocalTwoPlayerUiState) {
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

    private fun renderPlayers(state: LocalTwoPlayerUiState) {
        blackPlayerName.text = state.blackPlayerName
        whitePlayerName.text = state.whitePlayerName
        blackPlayerStatus.text = if (state.checkedKingPosition != null && state.currentTurn == PieceColor.BLACK) {
            getString(R.string.local_two_player_black_check)
        } else if (state.currentTurn == PieceColor.BLACK && state.gameResult == null) {
            getString(R.string.local_two_player_active_turn)
        } else {
            getString(R.string.local_two_player_black_label)
        }
        whitePlayerStatus.text = if (state.checkedKingPosition != null && state.currentTurn == PieceColor.WHITE) {
            getString(R.string.local_two_player_white_check)
        } else if (state.currentTurn == PieceColor.WHITE && state.gameResult == null) {
            getString(R.string.local_two_player_active_turn)
        } else {
            getString(R.string.local_two_player_white_label)
        }
        statusText.text = state.statusMessage
        blackCapturedText.text = state.capturedWhitePieces.joinToString("") { pieceGlyph(it) }
        whiteCapturedText.text = state.capturedBlackPieces.joinToString("") { pieceGlyph(it) }
        setCardHighlight(whitePlayerCard, state.currentTurn == PieceColor.WHITE && state.gameResult == null)
        setCardHighlight(blackPlayerCard, state.currentTurn == PieceColor.BLACK && state.gameResult == null)
    }

    private fun renderControls(state: LocalTwoPlayerUiState) {
        setButtonState(undoButton, state.canUndo)
        setButtonState(restartButton, true)
        setButtonState(resignButton, state.gameResult == null)
    }

    private fun renderBoard(state: LocalTwoPlayerUiState) {
        board.removeAllViews()
        state.board.forEachIndexed { index, piece ->
            val position = ChessPosition.fromIndex(index)
            board.addView(createSquare(position, position.row, position.column, piece, state))
        }
    }

    private fun createSquare(
        position: ChessPosition,
        displayRow: Int,
        displayColumn: Int,
        piece: ChessPiece?,
        state: LocalTwoPlayerUiState
    ): FrameLayout {
        val isLightSquare = (position.row + position.column) % 2 == 1
        val isSelected = state.selectedPosition == position
        val isLegal = position in state.legalMoves
        val isCapture = position in state.captureTargets
        val isLastMove = state.lastMove?.from == position || state.lastMove?.to == position
        val isCheckedKing = state.checkedKingPosition == position

        return FrameLayout(requireContext()).apply {
            layoutParams = GridLayout.LayoutParams(
                GridLayout.spec(displayRow, 1, 1f),
                GridLayout.spec(displayColumn, 1, 1f)
            ).apply {
                width = 0
                height = 0
            }
            setBackgroundResource(
                when {
                    isCheckedKing -> R.drawable.bg_board_check
                    isCapture -> R.drawable.bg_board_capture
                    isSelected || isLastMove -> R.drawable.bg_board_focus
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
                setShadowLayer(8f, 0f, 0f, ContextCompat.getColor(context, R.color.cyber_cyan_bright))
            } else {
                setTextColor(Color.WHITE)
                setShadowLayer(4f, 0f, 0f, Color.BLACK)
            }
        }

    private fun showPromotionDialog(state: LocalTwoPlayerUiState) {
        if (childFragmentManager.findFragmentByTag(LocalTwoPlayerPromotionDialogFragment.TAG) != null) return
        LocalTwoPlayerPromotionDialogFragment(state.currentTurn) { pieceType ->
            viewModel.onPromotionSelected(pieceType)
        }.show(childFragmentManager, LocalTwoPlayerPromotionDialogFragment.TAG)
    }

    private fun showRestartDialog() {
        if (childFragmentManager.findFragmentByTag(LocalTwoPlayerRestartDialogFragment.TAG) != null) return
        LocalTwoPlayerRestartDialogFragment().show(childFragmentManager, LocalTwoPlayerRestartDialogFragment.TAG)
    }

    private fun showResignDialog(state: LocalTwoPlayerUiState) {
        if (childFragmentManager.findFragmentByTag(LocalTwoPlayerResignDialogFragment.TAG) != null) return
        LocalTwoPlayerResignDialogFragment.newInstance(state.currentTurn)
            .show(childFragmentManager, LocalTwoPlayerResignDialogFragment.TAG)
    }

    private fun showResultDialog(state: LocalTwoPlayerUiState) {
        if (childFragmentManager.findFragmentByTag(LocalTwoPlayerResultDialogFragment.TAG) != null) return
        val result = state.gameResult ?: return
        FirebaseTracker.logGameEnd(
            mode = "local_two_player",
            result = result.type.name,
            reason = result.reason.name,
            moves = state.moveNumber
        )
        LocalTwoPlayerResultDialogFragment.newInstance(
            type = result.type,
            title = result.title,
            message = result.message,
            moveCount = state.moveNumber,
            reason = result.reason.name
        ).show(childFragmentManager, LocalTwoPlayerResultDialogFragment.TAG)
    }

    private fun setCardHighlight(card: View, active: Boolean) {
        card.setBackgroundResource(if (active) R.drawable.bg_game_card_active_player else R.drawable.bg_game_card)
        card.alpha = if (active) 1f else 0.76f
    }

    private fun setButtonState(view: TextView, enabled: Boolean) {
        view.isEnabled = enabled
        view.alpha = if (enabled) 1f else 0.42f
        view.setTextColor(ContextCompat.getColor(requireContext(), if (enabled) R.color.cyber_cyan else R.color.cyber_text_muted))
    }

    private fun shakeKing(view: View) {
        view.animate()
            .translationX(dp(3).toFloat())
            .setDuration(55L)
            .withEndAction {
                view.animate()
                    .translationX((-dp(3)).toFloat())
                    .setDuration(55L)
                    .withEndAction { view.animate().translationX(0f).setDuration(55L).start() }
                    .start()
            }
            .start()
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
}
