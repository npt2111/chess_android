package com.example.chess.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "match_history",
    indices = [
        Index(value = ["gameSessionId"], unique = true),
        Index(value = ["completedAt"])
    ]
)
data class MatchHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val gameSessionId: String,
    val gameMode: String,
    val result: String,
    val winnerColor: String?,
    val endReason: String,
    val aiDifficulty: String?,
    val whitePlayerName: String,
    val blackPlayerName: String,
    val totalMoves: Int,
    val durationSeconds: Long,
    val completedAt: Long
)
