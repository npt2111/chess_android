package com.example.chess.domain.history.usecase

import com.example.chess.data.repository.MatchHistoryRepository
import com.example.chess.domain.history.model.MatchHistory
import kotlinx.coroutines.flow.Flow

class GetRecentMatchesUseCase(
    private val repository: MatchHistoryRepository
) {
    operator fun invoke(): Flow<List<MatchHistory>> =
        repository.observeRecentMatches()
}
