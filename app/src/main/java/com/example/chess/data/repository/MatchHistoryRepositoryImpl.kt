package com.example.chess.data.repository

import com.example.chess.data.local.dao.MatchHistoryDao
import com.example.chess.data.local.entity.toDomain
import com.example.chess.data.local.entity.toEntity
import com.example.chess.domain.history.model.MatchHistory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class MatchHistoryRepositoryImpl(
    private val dao: MatchHistoryDao
) : MatchHistoryRepository {
    override fun observeRecentMatches(): Flow<List<MatchHistory>> =
        dao.observeRecentMatches().map { rows -> rows.map { it.toDomain() } }

    override suspend fun saveMatch(match: MatchHistory): Boolean =
        withContext(Dispatchers.IO) {
            dao.insertAndTrim(match.toEntity()) > 0L
        }

    override suspend fun clearHistory() {
        withContext(Dispatchers.IO) {
            dao.clearAll()
        }
    }
}
