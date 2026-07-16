package com.example.chess

import com.example.chess.domain.pvp.LocalTwoPlayerGameLogic
import com.example.chess.model.BoardState
import com.example.chess.model.ChessMove
import com.example.chess.model.ChessPosition
import com.example.chess.model.GameEndReason
import com.example.chess.model.GameMode
import com.example.chess.model.GameResultType
import com.example.chess.model.LocalTwoPlayerUiState
import com.example.chess.model.PieceColor
import com.example.chess.model.PieceType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalTwoPlayerGameLogicTest {

    @Test
    fun initialBoardAndTurnAreCorrect() {
        val logic = LocalTwoPlayerGameLogic()
        val state = logic.startNewGame()
        assertEquals(64, state.board.size)
        assertEquals(32, state.board.count { it != null })
        assertEquals(PieceColor.WHITE, state.currentTurn)
        assertEquals(GameMode.LOCAL_TWO_PLAYER, LocalTwoPlayerUiState().gameMode)
    }

    @Test
    fun whiteCanSelectWhitePiecesOnlyOnInitialTurn() {
        val logic = LocalTwoPlayerGameLogic()
        logic.startNewGame()
        assertTrue(logic.getLegalMoves(ChessPosition(6, 4)).isNotEmpty())
        assertTrue(logic.getLegalMoves(ChessPosition(1, 4)).isEmpty())
    }

    @Test
    fun legalMoveChangesTurnAndUndoRestoresExactlyOneMove() {
        val logic = LocalTwoPlayerGameLogic()
        logic.startNewGame()
        val initial = logic.currentBoardState()
        val move = logic.getLegalMoves(ChessPosition(6, 4)).first { it.to == ChessPosition(4, 4) }
        logic.makeMove(move)
        assertEquals(PieceColor.BLACK, logic.currentBoardState().currentTurn)
        assertTrue(logic.canUndo())
        logic.undoLastMove()
        assertEquals(PieceColor.WHITE, logic.currentBoardState().currentTurn)
        assertEquals(initial.board, logic.currentBoardState().board)
        assertFalse(logic.canUndo())
    }

    @Test
    fun illegalMoveDoesNotChangeTurn() {
        val logic = LocalTwoPlayerGameLogic()
        logic.startNewGame()
        logic.makeMove(ChessMove(ChessPosition(6, 4), ChessPosition(3, 4)))
        assertEquals(PieceColor.WHITE, logic.currentBoardState().currentTurn)
    }

    @Test
    fun blackCanSelectBlackPiecesAfterWhiteMove() {
        val logic = LocalTwoPlayerGameLogic()
        logic.startNewGame()
        val whiteMove = logic.getLegalMoves(ChessPosition(6, 4)).first { it.to == ChessPosition(4, 4) }
        logic.makeMove(whiteMove)
        assertTrue(logic.getLegalMoves(ChessPosition(1, 4)).isNotEmpty())
        assertTrue(logic.getLegalMoves(ChessPosition(4, 4)).isEmpty())
    }

    @Test
    fun normalCaptureIsTrackedAndUndoRestoresCapturedPiece() {
        val logic = LocalTwoPlayerGameLogic()
        logic.startNewGame()
        logic.makeMove(logic.getLegalMoves(ChessPosition(6, 4)).first { it.to == ChessPosition(4, 4) })
        logic.makeMove(logic.getLegalMoves(ChessPosition(1, 3)).first { it.to == ChessPosition(3, 3) })
        val capture = logic.getLegalMoves(ChessPosition(4, 4)).first { it.to == ChessPosition(3, 3) }
        logic.makeMove(capture)
        assertEquals(PieceType.PAWN, logic.capturedBlackPieces().single().type)
        assertNull(logic.currentBoardState().pieceAt(ChessPosition(4, 4)))
        assertEquals(PieceColor.WHITE, logic.currentBoardState().pieceAt(ChessPosition(3, 3))?.color)
        logic.undoLastMove()
        assertEquals(PieceColor.BLACK, logic.currentBoardState().pieceAt(ChessPosition(3, 3))?.color)
    }

    @Test
    fun resignationProducesCorrectWinner() {
        val logic = LocalTwoPlayerGameLogic()
        logic.startNewGame()
        val result = logic.resign(PieceColor.WHITE)
        assertEquals(PieceColor.BLACK, result.winner)
        assertEquals(GameResultType.BLACK_WIN, result.type)
        assertEquals(GameEndReason.PLAYER_RESIGNED, result.reason)
    }

    @Test
    fun restartResetsBoard() {
        val logic = LocalTwoPlayerGameLogic()
        logic.startNewGame()
        logic.makeMove(logic.getLegalMoves(ChessPosition(6, 4)).first { it.to == ChessPosition(4, 4) })
        logic.restart()
        assertEquals(BoardState.initial().board, logic.currentBoardState().board)
        assertEquals(PieceColor.WHITE, logic.currentBoardState().currentTurn)
        assertFalse(logic.canUndo())
    }
}
