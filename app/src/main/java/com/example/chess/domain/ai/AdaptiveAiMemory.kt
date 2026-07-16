package com.example.chess.domain.ai

import com.example.chess.model.ChessMove
import java.util.ArrayDeque
import java.util.LinkedHashMap

object AdaptiveAiMemory {
    private const val MAX_LEARNED_MOVES = 768
    private const val MAX_ACTIVE_TRAIL = 80
    private const val MAX_PENALTY = 900
    private const val BASE_DEFEAT_PENALTY = 90
    private const val RECENT_MOVE_BONUS_PENALTY = 34

    private val activeTrail = ArrayDeque<MoveFingerprint>()
    private val learned = object : LinkedHashMap<MoveFingerprint, Int>(MAX_LEARNED_MOVES, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<MoveFingerprint, Int>?): Boolean =
            size > MAX_LEARNED_MOVES
    }

    @Synchronized
    fun startGame() {
        activeTrail.clear()
    }

    @Synchronized
    fun rememberChoice(positionHash: Long, move: ChessMove) {
        activeTrail.addLast(MoveFingerprint.from(positionHash, move))
        while (activeTrail.size > MAX_ACTIVE_TRAIL) activeTrail.removeFirst()
    }

    @Synchronized
    fun learnFromDefeat() {
        val reversed = activeTrail.toList().asReversed()
        reversed.forEachIndexed { index, fingerprint ->
            val penalty = BASE_DEFEAT_PENALTY + (reversed.size - index).coerceAtMost(8) * RECENT_MOVE_BONUS_PENALTY
            learned[fingerprint] = ((learned[fingerprint] ?: 0) + penalty).coerceAtMost(MAX_PENALTY)
        }
        activeTrail.clear()
    }

    @Synchronized
    fun penalty(positionHash: Long, move: ChessMove): Int =
        learned[MoveFingerprint.from(positionHash, move)] ?: 0

    @Synchronized
    fun learnedMoveCount(): Int = learned.size

    @Synchronized
    fun exportSnapshot(): String =
        learned.entries.joinToString(separator = "\n") { (fingerprint, penalty) ->
            listOf(
                fingerprint.positionHash,
                fingerprint.from,
                fingerprint.to,
                fingerprint.promotionOrdinal,
                penalty
            ).joinToString(separator = ",")
        }

    @Synchronized
    fun importSnapshot(snapshot: String) {
        learned.clear()
        snapshot.lineSequence()
            .mapNotNull { line ->
                val parts = line.split(',')
                if (parts.size != 5) return@mapNotNull null
                val fingerprint = MoveFingerprint(
                    positionHash = parts[0].toLongOrNull() ?: return@mapNotNull null,
                    from = parts[1].toIntOrNull() ?: return@mapNotNull null,
                    to = parts[2].toIntOrNull() ?: return@mapNotNull null,
                    promotionOrdinal = parts[3].toIntOrNull() ?: return@mapNotNull null
                )
                val penalty = parts[4].toIntOrNull() ?: return@mapNotNull null
                fingerprint to penalty.coerceIn(0, MAX_PENALTY)
            }
            .take(MAX_LEARNED_MOVES)
            .forEach { (fingerprint, penalty) -> learned[fingerprint] = penalty }
    }

    data class MoveFingerprint(
        val positionHash: Long,
        val from: Int,
        val to: Int,
        val promotionOrdinal: Int
    ) {
        companion object {
            fun from(positionHash: Long, move: ChessMove): MoveFingerprint =
                MoveFingerprint(
                    positionHash = positionHash,
                    from = move.from.index,
                    to = move.to.index,
                    promotionOrdinal = move.promotion?.ordinal ?: -1
                )
        }
    }
}
