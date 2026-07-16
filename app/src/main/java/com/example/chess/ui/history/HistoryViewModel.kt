package com.example.chess.ui.history

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.chess.R
import com.example.chess.di.DatabaseModule
import com.example.chess.domain.history.usecase.ClearMatchHistoryUseCase
import com.example.chess.domain.history.usecase.GetRecentMatchesUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HistoryViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = DatabaseModule.provideMatchHistoryRepository(application)
    private val getRecentMatchesUseCase = GetRecentMatchesUseCase(repository)
    private val clearMatchHistoryUseCase = ClearMatchHistoryUseCase(repository)
    private val uiMapper = MatchHistoryUiMapper(application)

    val uiState: StateFlow<HistoryUiState> = getRecentMatchesUseCase()
        .map { matches ->
            if (matches.isEmpty()) {
                HistoryUiState.Empty
            } else {
                HistoryUiState.Content(matches.map(uiMapper::map))
            }
        }
        .catch {
            emit(HistoryUiState.Error(getApplication<Application>().getString(R.string.history_load_error)))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HistoryUiState.Loading
        )

    fun clearHistory() {
        viewModelScope.launch {
            runCatching { clearMatchHistoryUseCase() }
        }
    }
}
