package com.example.chess.ui.history

data class MatchHistoryItemUiModel(
    val stableId: Long,
    val gameNumber: String,
    val modeTitle: String,
    val primaryInfoLabel: String,
    val primaryInfoValue: String,
    val performanceLabel: String,
    val performanceValue: String,
    val resultText: String,
    val resultStyle: HistoryResultStyle,
    val endReasonText: String,
    val completedDateText: String,
    val modeIconRes: Int
)
