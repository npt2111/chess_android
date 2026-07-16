package com.example.chess.model

data class ChessPosition(
    val row: Int,
    val column: Int
) {
    val index: Int get() = row * BOARD_SIZE + column

    fun isValid(): Boolean = row in 0 until BOARD_SIZE && column in 0 until BOARD_SIZE

    companion object {
        const val BOARD_SIZE = 8

        fun fromIndex(index: Int): ChessPosition =
            ChessPosition(index / BOARD_SIZE, index % BOARD_SIZE)
    }
}
