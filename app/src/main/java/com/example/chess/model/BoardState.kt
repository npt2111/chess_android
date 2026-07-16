package com.example.chess.model

data class BoardState(
    val board: List<ChessPiece?>,
    val currentTurn: PieceColor,
    val enPassantTarget: ChessPosition? = null,
    val halfMoveClock: Int = 0,
    val moveNumber: Int = 1,
    val repetition: Map<Long, Int> = emptyMap()
) {
    init {
        require(board.size == BOARD_SQUARES) { "Board must contain exactly 64 squares." }
    }

    fun pieceAt(position: ChessPosition): ChessPiece? =
        if (position.isValid()) board[position.index] else null

    fun key(): String = positionHash().toString()

    fun positionHash(): Long {
        var hash = FNV_OFFSET
        board.forEachIndexed { index, piece ->
            hash = mix(hash, index + 1)
            hash = mix(hash, pieceCode(piece))
        }
        hash = mix(hash, if (currentTurn == PieceColor.WHITE) 1 else 2)
        hash = mix(hash, castlingRights())
        hash = mix(hash, enPassantTarget?.index ?: -1)
        return hash
    }

    fun repetitionCount(hash: Long = positionHash()): Int = repetition[hash] ?: 0

    fun castlingRights(): Int {
        var rights = 0
        val whiteKing = pieceAt(ChessPosition(7, 4))
        val blackKing = pieceAt(ChessPosition(0, 4))
        if (whiteKing?.type == PieceType.KING && whiteKing.color == PieceColor.WHITE && !whiteKing.hasMoved) {
            val hRook = pieceAt(ChessPosition(7, 7))
            val aRook = pieceAt(ChessPosition(7, 0))
            if (hRook?.type == PieceType.ROOK && hRook.color == PieceColor.WHITE && !hRook.hasMoved) rights = rights or WHITE_KINGSIDE
            if (aRook?.type == PieceType.ROOK && aRook.color == PieceColor.WHITE && !aRook.hasMoved) rights = rights or WHITE_QUEENSIDE
        }
        if (blackKing?.type == PieceType.KING && blackKing.color == PieceColor.BLACK && !blackKing.hasMoved) {
            val hRook = pieceAt(ChessPosition(0, 7))
            val aRook = pieceAt(ChessPosition(0, 0))
            if (hRook?.type == PieceType.ROOK && hRook.color == PieceColor.BLACK && !hRook.hasMoved) rights = rights or BLACK_KINGSIDE
            if (aRook?.type == PieceType.ROOK && aRook.color == PieceColor.BLACK && !aRook.hasMoved) rights = rights or BLACK_QUEENSIDE
        }
        return rights
    }

    companion object {
        const val BOARD_SQUARES = 64
        const val WHITE_KINGSIDE = 1
        const val WHITE_QUEENSIDE = 2
        const val BLACK_KINGSIDE = 4
        const val BLACK_QUEENSIDE = 8
        private const val FNV_OFFSET = -3750763034362895579L
        private const val FNV_PRIME = 1099511628211L

        fun initial(): BoardState {
            val board = MutableList<ChessPiece?>(BOARD_SQUARES) { null }
            val backRank = listOf(
                PieceType.ROOK,
                PieceType.KNIGHT,
                PieceType.BISHOP,
                PieceType.QUEEN,
                PieceType.KING,
                PieceType.BISHOP,
                PieceType.KNIGHT,
                PieceType.ROOK
            )

            backRank.forEachIndexed { column, type ->
                board[ChessPosition(0, column).index] = ChessPiece(type, PieceColor.BLACK)
                board[ChessPosition(7, column).index] = ChessPiece(type, PieceColor.WHITE)
            }
            repeat(8) { column ->
                board[ChessPosition(1, column).index] = ChessPiece(PieceType.PAWN, PieceColor.BLACK)
                board[ChessPosition(6, column).index] = ChessPiece(PieceType.PAWN, PieceColor.WHITE)
            }

            val state = BoardState(board, PieceColor.WHITE)
            return state.copy(repetition = mapOf(state.positionHash() to 1))
        }

        private fun mix(hash: Long, value: Int): Long =
            (hash xor value.toLong()) * FNV_PRIME

        private fun pieceCode(piece: ChessPiece?): Int {
            if (piece == null) return 0
            val type = when (piece.type) {
                PieceType.KING -> 1
                PieceType.QUEEN -> 2
                PieceType.ROOK -> 3
                PieceType.BISHOP -> 4
                PieceType.KNIGHT -> 5
                PieceType.PAWN -> 6
            }
            val colorOffset = if (piece.color == PieceColor.WHITE) 0 else 8
            val movedOffset = if (piece.hasMoved) 16 else 0
            return type + colorOffset + movedOffset
        }
    }
}
