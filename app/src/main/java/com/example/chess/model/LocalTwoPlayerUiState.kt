package com.example.chess.model

data class LocalTwoPlayerUiState(
    val board: List<ChessPiece?> = BoardState.initial().board,
    val currentTurn: PieceColor = PieceColor.WHITE,
    val selectedPosition: ChessPosition? = null,
    val legalMoves: Set<ChessPosition> = emptySet(),
    val captureTargets: Set<ChessPosition> = emptySet(),
    val lastMove: ChessMove? = null,
    val checkedKingPosition: ChessPosition? = null,
    val gameStatus: GameStatus = GameStatus.PLAYING,
    val gameResult: GameResult? = null,
    val isAnimatingMove: Boolean = false,
    val isPromotionDialogVisible: Boolean = false,
    val isResultDialogVisible: Boolean = false,
    val isResignDialogVisible: Boolean = false,
    val isRestartDialogVisible: Boolean = false,
    val capturedWhitePieces: List<ChessPiece> = emptyList(),
    val capturedBlackPieces: List<ChessPiece> = emptyList(),
    val moveNumber: Int = 1,
    val whitePlayerName: String = "",
    val blackPlayerName: String = "",
    val statusMessage: String = "",
    val canUndo: Boolean = false,
    val gameMode: GameMode = GameMode.LOCAL_TWO_PLAYER
) {
    init {
        require(board.size == BoardState.BOARD_SQUARES) { "Board must contain exactly 64 entries." }
    }
}
