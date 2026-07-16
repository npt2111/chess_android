package com.example.chess.domain.history.usecase

import com.example.chess.data.repository.MatchHistoryRepository

class ClearMatchHistoryUseCase(
    private val repository: MatchHistoryRepository
) {
    suspend operator fun invoke() {
        repository.clearHistory()
    }
}
