package com.example.chess.domain.ai

import com.example.chess.model.ChessMove

enum class BoundType {
    EXACT,
    LOWER_BOUND,
    UPPER_BOUND
}

data class TranspositionEntry(
    val depth: Int,
    val score: Int,
    val flag: BoundType,
    val bestMove: ChessMove?,
    val generation: Int
)

class TranspositionTable {
    private val entries = LinkedHashMap<Long, TranspositionEntry>()
    private var generation = 0

    fun nextGeneration() {
        generation += 1
        if (entries.size > MAX_ENTRIES) entries.clear()
    }

    fun get(hash: Long, depth: Int, alpha: Int, beta: Int): Int? {
        val entry = entries[hash] ?: return null
        if (entry.generation != generation || entry.depth < depth) return null
        return when (entry.flag) {
            BoundType.EXACT -> entry.score
            BoundType.LOWER_BOUND -> if (entry.score >= beta) entry.score else null
            BoundType.UPPER_BOUND -> if (entry.score <= alpha) entry.score else null
        }
    }

    fun bestMove(hash: Long): ChessMove? =
        entries[hash]?.takeIf { it.generation == generation }?.bestMove

    fun put(hash: Long, depth: Int, score: Int, flag: BoundType, bestMove: ChessMove?) {
        if (entries.size > MAX_ENTRIES) {
            val iterator = entries.keys.iterator()
            repeat(MAX_ENTRIES / 4) {
                if (iterator.hasNext()) {
                    iterator.next()
                    iterator.remove()
                }
            }
        }
        entries[hash] = TranspositionEntry(depth, score, flag, bestMove, generation)
    }

    fun clear() {
        entries.clear()
        generation += 1
    }

    companion object {
        private const val MAX_ENTRIES = 40_000
    }
}
