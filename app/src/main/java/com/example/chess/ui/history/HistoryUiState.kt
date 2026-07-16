package com.example.chess.ui.history

sealed interface HistoryUiState {
    data object Loading : HistoryUiState
    data class Content(val matches: List<MatchHistoryItemUiModel>) : HistoryUiState
    data object Empty : HistoryUiState
    data class Error(val message: String) : HistoryUiState
}
