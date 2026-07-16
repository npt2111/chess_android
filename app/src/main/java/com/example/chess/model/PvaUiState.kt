package com.example.chess.model

data class PvaUiState(
    val board: List<ChessPiece?> = BoardState.initial().board,
    val currentTurn: PieceColor = PieceColor.WHITE,
    val selectedPosition: ChessPosition? = null,
    val legalMoves: Set<ChessPosition> = emptySet(),
    val hintMove: ChessMove? = null,
    val lastMove: ChessMove? = null,
    val difficulty: Difficulty = Difficulty.EASY,
    val isAiThinking: Boolean = false,
    val isAnimatingMove: Boolean = false,
    val isPromotionDialogVisible: Boolean = false,
    val gameStatus: GameStatus = GameStatus.PLAYING,
    val gameResult: GameResult? = null,
    val isGameOverDialogVisible: Boolean = false,
    val winner: PieceColor? = null,
    val checkedKingPosition: ChessPosition? = null,
    val capturedWhitePieces: List<ChessPiece> = emptyList(),
    val capturedBlackPieces: List<ChessPiece> = emptyList(),
    val moveNumber: Int = 1,
    val statusMessage: String = "White to move"
)
