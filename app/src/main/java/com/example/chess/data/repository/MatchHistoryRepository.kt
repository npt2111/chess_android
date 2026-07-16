package com.example.chess.data.repository

import com.example.chess.domain.history.model.MatchHistory
import kotlinx.coroutines.flow.Flow

interface MatchHistoryRepository {
    fun observeRecentMatches(): Flow<List<MatchHistory>>
    suspend fun saveMatch(match: MatchHistory): Boolean
    suspend fun clearHistory()
}
