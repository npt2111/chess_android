package com.example.chess.domain.ai

import com.example.chess.domain.engine.BoardEvaluator
import com.example.chess.domain.engine.ChessEngine
import com.example.chess.model.BoardState
import com.example.chess.model.ChessMove
import com.example.chess.model.Difficulty
import com.example.chess.model.GameStatus
import com.example.chess.model.PieceColor
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlin.random.Random

class MinimaxSearch(
    private val engine: ChessEngine = ChessEngine(),
    private val evaluator: BoardEvaluator = BoardEvaluator(),
    private val ordering: MoveOrdering = MoveOrdering(),
    private val table: TranspositionTable? = null,
    private val repetition: RepetitionHeuristics = RepetitionHeuristics(),
    private val adaptiveMemory: AdaptiveAiMemory? = null
) {
    private val killerMoves = Array(MAX_SEARCH_DEPTH + 1) { ArrayDeque<ChessMove>(2) }

    suspend fun bestMove(
        state: BoardState,
        perspective: PieceColor,
        depth: Int,
        deadlineMillis: Long = Long.MAX_VALUE,
        difficulty: Difficulty = Difficulty.HARD,
        previousAiMove: ChessMove? = null
    ): ChessMove? {
        val scoredMoves = scoreRootMoves(state, perspective, depth, deadlineMillis, previousAiMove)
        if (scoredMoves.isEmpty()) return null
        return chooseRootMove(scoredMoves, difficulty)
    }

    suspend fun scoreRootMoves(
        state: BoardState,
        perspective: PieceColor,
        depth: Int,
        deadlineMillis: Long = Long.MAX_VALUE,
        previousAiMove: ChessMove? = null
    ): List<ScoredMove> {
        val scored = mutableListOf<ScoredMove>()
        val moves = ordering.order(state, engine.legalMoves(state, state.currentTurn))
        for (move in moves) {
            currentCoroutineContext().ensureActive()
            if (System.currentTimeMillis() >= deadlineMillis) break
            val next = engine.makeMove(state, move)
            val raw = alphaBeta(
                next,
                perspective,
                depth - 1,
                -BoardEvaluator.CHECKMATE_SCORE,
                BoardEvaluator.CHECKMATE_SCORE,
                deadlineMillis,
                ply = 1
            )
            val adjusted = raw -
                repetition.rootPenalty(state, next, move, previousAiMove) -
                (adaptiveMemory?.penalty(state.positionHash(), move) ?: 0)
            scored += ScoredMove(move, adjusted)
        }
        return scored
    }

    private suspend fun alphaBeta(
        state: BoardState,
        perspective: PieceColor,
        depth: Int,
        alphaInput: Int,
        betaInput: Int,
        deadlineMillis: Long,
        ply: Int
    ): Int {
        currentCoroutineContext().ensureActive()
        if (System.currentTimeMillis() >= deadlineMillis) return evaluator.evaluate(state, perspective)

        val evaluation = engine.evaluateGameState(state)
        if (evaluation.status == GameStatus.CHECKMATE) {
            return if (evaluation.result?.winner == perspective) BoardEvaluator.CHECKMATE_SCORE + depth
            else -BoardEvaluator.CHECKMATE_SCORE - depth
        }
        if (evaluation.status.isGameOver()) return 0
        if (depth == 0) return quiescence(state, perspective, alphaInput, betaInput, deadlineMillis, QUIESCENCE_DEPTH)

        val originalAlpha = alphaInput
        table?.get(state.positionHash(), depth, alphaInput, betaInput)?.let { return it }

        var alpha = alphaInput
        var beta = betaInput
        var bestMove: ChessMove? = null
        val maximizing = state.currentTurn == perspective
        var best = if (maximizing) -BoardEvaluator.CHECKMATE_SCORE else BoardEvaluator.CHECKMATE_SCORE
        val legalMoves = engine.legalMoves(state, state.currentTurn)
        val ordered = orderSearchMoves(state, legalMoves, ply)

        for (move in ordered) {
            val score = alphaBeta(engine.makeMove(state, move), perspective, depth - 1, alpha, beta, deadlineMillis, ply + 1)
            if (maximizing) {
                if (score > best) {
                    best = score
                    bestMove = move
                }
                alpha = maxOf(alpha, best)
            } else {
                if (score < best) {
                    best = score
                    bestMove = move
                }
                beta = minOf(beta, best)
            }
            if (alpha >= beta) {
                rememberKillerMove(ply, move)
                break
            }
        }

        val flag = when {
            best <= originalAlpha -> BoundType.UPPER_BOUND
            best >= betaInput -> BoundType.LOWER_BOUND
            else -> BoundType.EXACT
        }
        table?.put(state.positionHash(), depth, best, flag, bestMove)
        return best
    }

    private fun orderSearchMoves(state: BoardState, legalMoves: List<ChessMove>, ply: Int): List<ChessMove> {
        val ttMove = table?.bestMove(state.positionHash())?.takeIf { it in legalMoves }
        val killers = killerMoves.getOrNull(ply).orEmpty().filter { it in legalMoves && it != ttMove }
        val remaining = legalMoves.filter { it != ttMove && it !in killers }
        return listOfNotNull(ttMove) + killers + ordering.order(state, remaining)
    }

    private fun rememberKillerMove(ply: Int, move: ChessMove) {
        val killers = killerMoves.getOrNull(ply) ?: return
        if (move in killers) return
        if (killers.size >= 2) killers.removeLast()
        killers.addFirst(move)
    }

    private suspend fun quiescence(
        state: BoardState,
        perspective: PieceColor,
        alphaInput: Int,
        betaInput: Int,
        deadlineMillis: Long,
        depth: Int
    ): Int {
        currentCoroutineContext().ensureActive()
        var alpha = alphaInput
        var beta = betaInput
        val standPat = evaluator.evaluate(state, perspective)
        if (depth <= 0 || System.currentTimeMillis() >= deadlineMillis) return standPat
        val maximizing = state.currentTurn == perspective
        if (maximizing) {
            if (standPat >= beta) return beta
            if (standPat > alpha) alpha = standPat
        } else {
            if (standPat <= alpha) return alpha
            if (standPat < beta) beta = standPat
        }

        val tacticalMoves = ordering.order(
            state,
            engine.legalMoves(state, state.currentTurn).filter { move ->
                move.capturedPiece != null ||
                    state.pieceAt(move.to) != null ||
                    move.promotion != null
            }
        )
        for (move in tacticalMoves) {
            val score = quiescence(engine.makeMove(state, move), perspective, alpha, beta, deadlineMillis, depth - 1)
            if (maximizing) {
                if (score >= beta) return beta
                if (score > alpha) alpha = score
            } else {
                if (score <= alpha) return alpha
                if (score < beta) beta = score
            }
        }
        return if (maximizing) alpha else beta
    }

    private fun chooseRootMove(scoredMoves: List<ScoredMove>, difficulty: Difficulty): ChessMove {
        val sorted = scoredMoves.sortedByDescending { it.score }
        val bestScore = sorted.first().score
        val tolerance = when (difficulty) {
            Difficulty.EASY -> 160
            Difficulty.MEDIUM -> 35
            Difficulty.HARD -> 0
        }
        val candidates = sorted.filter { it.score >= bestScore - tolerance }
        val pool = when (difficulty) {
            Difficulty.EASY -> candidates.take(5).ifEmpty { sorted.take(1) }
            Difficulty.MEDIUM -> candidates.take(2).ifEmpty { sorted.take(1) }
            Difficulty.HARD -> candidates.filter { it.score == bestScore }.ifEmpty { sorted.take(1) }
        }
        return pool.random(Random).move
    }

    companion object {
        private const val QUIESCENCE_DEPTH = 2
        private const val MAX_SEARCH_DEPTH = 12
    }
}

data class ScoredMove(
    val move: ChessMove,
    val score: Int
)
