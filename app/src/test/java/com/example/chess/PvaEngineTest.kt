package com.example.chess

import com.example.chess.domain.ai.EasyChessAI
import com.example.chess.domain.ai.AdaptiveAiMemory
import com.example.chess.domain.ai.HardChessAI
import com.example.chess.domain.ai.MediumChessAI
import com.example.chess.domain.ai.RepetitionHeuristics
import com.example.chess.domain.ai.TranspositionTable
import com.example.chess.domain.engine.ChessEngine
import com.example.chess.domain.pva.LogicPvA
import com.example.chess.model.BoardState
import com.example.chess.model.ChessMove
import com.example.chess.model.ChessPiece
import com.example.chess.model.ChessPosition
import com.example.chess.model.Difficulty
import com.example.chess.model.PieceColor
import com.example.chess.model.PieceType
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PvaEngineTest {
    private val engine = ChessEngine()

    @Test
    fun initialBoardSetup() {
        val state = BoardState.initial()
        assertEquals(64, state.board.size)
        assertEquals(32, state.board.count { it != null })
        assertEquals(PieceColor.WHITE, state.currentTurn)
    }

    @Test
    fun pawnInitialMove() {
        val state = BoardState.initial()
        val moves = engine.legalMovesFrom(state, ChessPosition(6, 4)).map { it.to }
        assertTrue(ChessPosition(5, 4) in moves)
        assertTrue(ChessPosition(4, 4) in moves)
    }

    @Test
    fun knightInitialMove() {
        val state = BoardState.initial()
        val moves = engine.legalMovesFrom(state, ChessPosition(7, 1)).map { it.to }
        assertTrue(ChessPosition(5, 0) in moves)
        assertTrue(ChessPosition(5, 2) in moves)
    }

    @Test
    fun makeMoveChangesTurn() {
        val state = BoardState.initial()
        val move = engine.legalMovesFrom(state, ChessPosition(6, 4)).first { it.to == ChessPosition(4, 4) }
        val next = engine.makeMove(state, move)
        assertEquals(PieceColor.BLACK, next.currentTurn)
        assertEquals(PieceType.PAWN, next.pieceAt(ChessPosition(4, 4))?.type)
    }

    @Test
    fun easyAiReturnsLegalMove() = runBlocking {
        val state = BoardState.initial().copy(currentTurn = PieceColor.BLACK)
        val move = EasyChessAI().findBestMove(state, Difficulty.EASY)
        assertNotNull(move)
        assertTrue(move in engine.legalMoves(state))
    }

    @Test
    fun mediumAiReturnsLegalMove() = runBlocking {
        val state = BoardState.initial().copy(currentTurn = PieceColor.BLACK)
        val move = MediumChessAI().findBestMove(state, Difficulty.MEDIUM)
        assertNotNull(move)
        assertTrue(move in engine.legalMoves(state))
    }

    @Test
    fun hardAiReturnsLegalMove() = runBlocking {
        val state = BoardState.initial().copy(currentTurn = PieceColor.BLACK)
        val move = HardChessAI().findBestMove(state, Difficulty.HARD)
        assertNotNull(move)
        assertTrue(move in engine.legalMoves(state))
    }

    @Test
    fun undoRestoresPreviousHumanTurn() {
        val logic = LogicPvA()
        logic.startGame(Difficulty.EASY)
        val humanMove = logic.legalMovesFrom(ChessPosition(6, 4)).first { it.to == ChessPosition(4, 4) }
        logic.makeHumanMove(humanMove)
        logic.undoPair()
        assertEquals(PieceColor.WHITE, logic.currentBoardState().currentTurn)
        assertEquals(BoardState.initial().board, logic.currentBoardState().board)
    }

    @Test
    fun pawnCapturesDiagonally() {
        val state = board(
            PieceColor.WHITE,
            white(PieceType.KING) at ChessPosition(7, 4),
            black(PieceType.KING) at ChessPosition(0, 4),
            white(PieceType.PAWN) at ChessPosition(3, 3),
            black(PieceType.KNIGHT) at ChessPosition(2, 4)
        )
        val move = engine.legalMovesFrom(state, ChessPosition(3, 3)).first { it.to == ChessPosition(2, 4) }
        assertEquals(PieceType.KNIGHT, move.capturedPiece?.type)
        val next = engine.makeMove(state, move)
        assertEquals(PieceType.PAWN, next.pieceAt(ChessPosition(2, 4))?.type)
        assertNull(next.pieceAt(ChessPosition(3, 3)))
    }

    @Test
    fun pawnCannotCaptureForward() {
        val state = board(
            PieceColor.WHITE,
            white(PieceType.KING) at ChessPosition(7, 4),
            black(PieceType.KING) at ChessPosition(0, 4),
            white(PieceType.PAWN) at ChessPosition(3, 3),
            black(PieceType.KNIGHT) at ChessPosition(2, 3)
        )
        assertFalse(engine.legalMovesFrom(state, ChessPosition(3, 3)).any { it.to == ChessPosition(2, 3) })
    }

    @Test
    fun knightCapturesOpponentPiece() {
        val state = board(
            PieceColor.WHITE,
            white(PieceType.KING) at ChessPosition(7, 4),
            black(PieceType.KING) at ChessPosition(0, 4),
            white(PieceType.KNIGHT) at ChessPosition(4, 4),
            black(PieceType.ROOK) at ChessPosition(2, 5)
        )
        val move = engine.legalMovesFrom(state, ChessPosition(4, 4)).first { it.to == ChessPosition(2, 5) }
        assertEquals(PieceType.ROOK, move.capturedPiece?.type)
    }

    @Test
    fun slidingPieceCapturesAndStopsBehindTarget() {
        val state = board(
            PieceColor.WHITE,
            white(PieceType.KING) at ChessPosition(7, 4),
            black(PieceType.KING) at ChessPosition(0, 4),
            white(PieceType.ROOK) at ChessPosition(4, 0),
            black(PieceType.BISHOP) at ChessPosition(4, 3),
            black(PieceType.KNIGHT) at ChessPosition(4, 5)
        )
        val moves = engine.legalMovesFrom(state, ChessPosition(4, 0))
        assertTrue(moves.any { it.to == ChessPosition(4, 3) && it.capturedPiece?.type == PieceType.BISHOP })
        assertFalse(moves.any { it.to == ChessPosition(4, 4) })
        assertFalse(moves.any { it.to == ChessPosition(4, 5) })
    }

    @Test
    fun pieceCannotCaptureFriendlyPiece() {
        val state = board(
            PieceColor.WHITE,
            white(PieceType.KING) at ChessPosition(7, 4),
            black(PieceType.KING) at ChessPosition(0, 4),
            white(PieceType.BISHOP) at ChessPosition(4, 4),
            white(PieceType.PAWN) at ChessPosition(3, 3)
        )
        assertFalse(engine.legalMovesFrom(state, ChessPosition(4, 4)).any { it.to == ChessPosition(3, 3) })
    }

    @Test
    fun enPassantRemovesCorrectPawn() {
        val state = board(
            PieceColor.WHITE,
            white(PieceType.KING) at ChessPosition(7, 4),
            black(PieceType.KING) at ChessPosition(0, 4),
            white(PieceType.PAWN) at ChessPosition(3, 4),
            black(PieceType.PAWN) at ChessPosition(3, 5)
        ).copy(enPassantTarget = ChessPosition(2, 5))
        val move = engine.legalMovesFrom(state, ChessPosition(3, 4)).first { it.isEnPassant }
        val next = engine.makeMove(state, move)
        assertEquals(PieceType.PAWN, move.capturedPiece?.type)
        assertNull(next.pieceAt(ChessPosition(3, 5)))
        assertEquals(PieceColor.WHITE, next.pieceAt(ChessPosition(2, 5))?.color)
    }

    @Test
    fun promotionCaptureReplacesPawnWithPromotedPiece() {
        val state = board(
            PieceColor.WHITE,
            white(PieceType.KING) at ChessPosition(7, 4),
            black(PieceType.KING) at ChessPosition(0, 4),
            white(PieceType.PAWN) at ChessPosition(1, 0),
            black(PieceType.ROOK) at ChessPosition(0, 1)
        )
        val move = engine.legalMovesFrom(state, ChessPosition(1, 0)).first { it.to == ChessPosition(0, 1) }
        val next = engine.makeMove(state, move)
        assertEquals(PieceType.ROOK, move.capturedPiece?.type)
        assertEquals(PieceType.QUEEN, next.pieceAt(ChessPosition(0, 1))?.type)
        assertEquals(PieceColor.WHITE, next.pieceAt(ChessPosition(0, 1))?.color)
    }

    @Test
    fun undoRestoresCapturedPiece() {
        val state = board(
            PieceColor.WHITE,
            white(PieceType.KING) at ChessPosition(7, 4),
            black(PieceType.KING) at ChessPosition(0, 4),
            white(PieceType.ROOK) at ChessPosition(4, 0),
            black(PieceType.BISHOP) at ChessPosition(4, 3)
        )
        val move = engine.legalMovesFrom(state, ChessPosition(4, 0)).first { it.to == ChessPosition(4, 3) }
        val next = engine.makeMove(state, move)
        val restored = engine.undoMove(state, move, next)
        assertEquals(state.board, restored.board)
        assertEquals(PieceType.BISHOP, restored.pieceAt(ChessPosition(4, 3))?.type)
    }

    @Test
    fun kingIsNeverGeneratedAsCapturableTarget() {
        val state = board(
            PieceColor.WHITE,
            white(PieceType.KING) at ChessPosition(7, 4),
            black(PieceType.KING) at ChessPosition(4, 4),
            white(PieceType.ROOK) at ChessPosition(4, 0)
        )
        assertFalse(engine.legalMovesFrom(state, ChessPosition(4, 0)).any { it.to == ChessPosition(4, 4) })
    }

    @Test
    fun positionHashRestoresAfterUndoMove() {
        val state = BoardState.initial()
        val hash = state.positionHash()
        val move = engine.legalMovesFrom(state, ChessPosition(6, 4)).first { it.to == ChessPosition(4, 4) }
        val next = engine.makeMove(state, move)
        val restored = engine.undoMove(state, move, next)
        assertEquals(hash, restored.positionHash())
        assertEquals(state.board, restored.board)
        assertEquals(state.currentTurn, restored.currentTurn)
        assertEquals(state.enPassantTarget, restored.enPassantTarget)
        assertEquals(state.halfMoveClock, restored.halfMoveClock)
        assertEquals(state.moveNumber, restored.moveNumber)
        assertEquals(state.repetition, restored.repetition)
    }

    @Test
    fun sideToMoveChangesPositionHash() {
        val whiteToMove = BoardState.initial()
        val blackToMove = whiteToMove.copy(currentTurn = PieceColor.BLACK)
        assertTrue(whiteToMove.positionHash() != blackToMove.positionHash())
    }

    @Test
    fun castlingRightsChangePositionHash() {
        val initial = BoardState.initial()
        val board = initial.board.toMutableList()
        board[ChessPosition(7, 7).index] = board[ChessPosition(7, 7).index]?.copy(hasMoved = true)
        val changed = initial.copy(board = board)
        assertTrue(initial.positionHash() != changed.positionHash())
    }

    @Test
    fun enPassantStateChangesPositionHash() {
        val initial = BoardState.initial()
        val changed = initial.copy(enPassantTarget = ChessPosition(5, 4))
        assertTrue(initial.positionHash() != changed.positionHash())
    }

    @Test
    fun repeatingPositionIncrementsCountAndCanDraw() {
        val initial = BoardState.initial()
        val hash = initial.positionHash()
        val repeated = initial.copy(repetition = mapOf(hash to 3))
        assertEquals(3, repeated.repetitionCount())
        assertEquals(com.example.chess.model.GameStatus.DRAW_THREEFOLD_REPETITION, engine.evaluateGameState(repeated).status)
    }

    @Test
    fun unproductiveBacktrackIsDetected() {
        val state = board(
            PieceColor.BLACK,
            white(PieceType.KING) at ChessPosition(7, 4),
            black(PieceType.KING) at ChessPosition(0, 4),
            black(PieceType.KNIGHT) at ChessPosition(2, 2)
        )
        val previous = ChessMove(ChessPosition(0, 1), ChessPosition(2, 2))
        val reverse = ChessMove(ChessPosition(2, 2), ChessPosition(0, 1))
        assertTrue(RepetitionHeuristics().isUnproductiveBacktrack(state, reverse, previous))
    }

    @Test
    fun transpositionTableDoesNotReturnIllegalStaleMoveAsBestMoveAfterGenerationClear() {
        val table = TranspositionTable()
        val state = BoardState.initial()
        val move = engine.legalMoves(state).first()
        table.put(state.positionHash(), 3, 10, com.example.chess.domain.ai.BoundType.EXACT, move)
        assertNotNull(table.bestMove(state.positionHash()))
        table.clear()
        assertNull(table.bestMove(state.positionHash()))
    }

    @Test
    fun adaptiveMemoryPenalizesMovesAfterDefeat() {
        AdaptiveAiMemory.startGame()
        val state = BoardState.initial()
        val move = engine.legalMoves(state).first()
        AdaptiveAiMemory.rememberChoice(state.positionHash(), move)
        assertEquals(0, AdaptiveAiMemory.penalty(state.positionHash(), move))
        AdaptiveAiMemory.learnFromDefeat()
        assertTrue(AdaptiveAiMemory.penalty(state.positionHash(), move) > 0)
        val snapshot = AdaptiveAiMemory.exportSnapshot()
        AdaptiveAiMemory.importSnapshot(snapshot)
        assertTrue(AdaptiveAiMemory.penalty(state.positionHash(), move) > 0)
    }

    private infix fun ChessPiece.at(position: ChessPosition): Pair<ChessPosition, ChessPiece> =
        position to this

    private fun white(type: PieceType): ChessPiece = ChessPiece(type, PieceColor.WHITE)

    private fun black(type: PieceType): ChessPiece = ChessPiece(type, PieceColor.BLACK)

    private fun board(
        turn: PieceColor,
        vararg pieces: Pair<ChessPosition, ChessPiece>
    ): BoardState {
        val board = MutableList<ChessPiece?>(64) { null }
        pieces.forEach { (position, piece) -> board[position.index] = piece }
        val state = BoardState(board, turn)
        return state.copy(repetition = mapOf(state.positionHash() to 1))
    }
}
