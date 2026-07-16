package com.example.chess.model

data class ChessMove(
    val from: ChessPosition,
    val to: ChessPosition,
    val promotion: PieceType? = null,
    val isCastling: Boolean = false,
    val isEnPassant: Boolean = false,
    val capturedPiece: ChessPiece? = null
)
