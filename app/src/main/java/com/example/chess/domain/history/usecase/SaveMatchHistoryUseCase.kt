package com.example.chess.domain.history.usecase

import com.example.chess.data.repository.MatchHistoryRepository
import com.example.chess.domain.history.model.MatchHistory

class SaveMatchHistoryUseCase(
    private val repository: MatchHistoryRepository
) {
    suspend operator fun invoke(match: MatchHistory): Boolean =
        repository.saveMatch(match)
}
