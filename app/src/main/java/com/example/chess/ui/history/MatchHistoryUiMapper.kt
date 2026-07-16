package com.example.chess.ui.history

import android.content.Context
import com.example.chess.R
import com.example.chess.domain.history.model.MatchHistory
import com.example.chess.domain.history.model.MatchResult
import com.example.chess.model.Difficulty
import com.example.chess.model.GameEndReason
import com.example.chess.model.GameMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MatchHistoryUiMapper(
    private val context: Context
) {
    private val dateFormatter = SimpleDateFormat("MMM d, yyyy \u00B7 h:mm a", Locale.getDefault())

    fun map(match: MatchHistory): MatchHistoryItemUiModel {
        val style = resultStyle(match)
        return MatchHistoryItemUiModel(
            stableId = match.id.takeIf { it > 0L } ?: match.gameSessionId.hashCode().toLong(),
            gameNumber = formatGameNumber(match.id),
            modeTitle = modeTitle(match.gameMode),
            primaryInfoLabel = if (match.gameMode == GameMode.PLAYER_VS_AI) {
                context.getString(R.string.history_label_opponent)
            } else {
                context.getString(R.string.history_label_players)
            },
            primaryInfoValue = primaryInfoValue(match),
            performanceLabel = context.getString(R.string.history_label_performance),
            performanceValue = formatPerformance(context, match.totalMoves, match.durationSeconds),
            resultText = resultText(style),
            resultStyle = style,
            endReasonText = context.getString(R.string.history_end_format, endReasonText(match)),
            completedDateText = formatCompletedAt(match.completedAt),
            modeIconRes = if (match.gameMode == GameMode.PLAYER_VS_AI) R.drawable.ic_robot else R.drawable.ic_users
        )
    }

    private fun modeTitle(gameMode: GameMode): String =
        when (gameMode) {
            GameMode.PLAYER_VS_AI -> context.getString(R.string.history_mode_player_vs_ai)
            GameMode.LOCAL_TWO_PLAYER -> context.getString(R.string.history_mode_local_two_player)
        }

    private fun primaryInfoValue(match: MatchHistory): String =
        if (match.gameMode == GameMode.PLAYER_VS_AI) {
            val difficulty = match.aiDifficulty?.let(::difficultyLabel).orEmpty()
            if (difficulty.isBlank()) {
                match.blackPlayerName
            } else {
                context.getString(R.string.history_opponent_format, match.blackPlayerName, difficulty)
            }
        } else {
            context.getString(R.string.history_players_format, match.whitePlayerName, match.blackPlayerName)
        }

    private fun difficultyLabel(difficulty: Difficulty): String =
        when (difficulty) {
            Difficulty.EASY -> context.getString(R.string.history_difficulty_easy)
            Difficulty.MEDIUM -> context.getString(R.string.history_difficulty_medium)
            Difficulty.HARD -> context.getString(R.string.history_difficulty_hard)
        }

    private fun resultStyle(match: MatchHistory): HistoryResultStyle =
        if (match.gameMode == GameMode.PLAYER_VS_AI) {
            when (match.result) {
                MatchResult.WHITE_WIN -> HistoryResultStyle.VICTORY
                MatchResult.BLACK_WIN -> HistoryResultStyle.DEFEAT
                MatchResult.DRAW -> HistoryResultStyle.DRAW
            }
        } else {
            when (match.result) {
                MatchResult.WHITE_WIN -> HistoryResultStyle.WHITE_WIN
                MatchResult.BLACK_WIN -> HistoryResultStyle.BLACK_WIN
                MatchResult.DRAW -> HistoryResultStyle.DRAW
            }
        }

    private fun resultText(style: HistoryResultStyle): String =
        when (style) {
            HistoryResultStyle.VICTORY -> context.getString(R.string.history_result_victory_upper)
            HistoryResultStyle.DEFEAT -> context.getString(R.string.history_result_defeat_upper)
            HistoryResultStyle.DRAW -> context.getString(R.string.history_result_draw_upper)
            HistoryResultStyle.WHITE_WIN -> context.getString(R.string.history_result_white_won_upper)
            HistoryResultStyle.BLACK_WIN -> context.getString(R.string.history_result_black_won_upper)
        }

    private fun endReasonText(match: MatchHistory): String =
        when (match.endReason) {
            GameEndReason.CHECKMATE -> context.getString(R.string.history_reason_checkmate)
            GameEndReason.STALEMATE -> context.getString(R.string.history_reason_stalemate)
            GameEndReason.INSUFFICIENT_MATERIAL -> context.getString(R.string.history_reason_insufficient_material)
            GameEndReason.FIFTY_MOVE_RULE -> context.getString(R.string.history_reason_fifty_move)
            GameEndReason.THREEFOLD_REPETITION -> context.getString(R.string.history_reason_threefold)
            GameEndReason.PLAYER_RESIGNED -> if (match.gameMode == GameMode.LOCAL_TWO_PLAYER) {
                if (match.result == MatchResult.WHITE_WIN) context.getString(R.string.history_reason_black_resigned)
                else context.getString(R.string.history_reason_white_resigned)
            } else {
                context.getString(R.string.history_reason_player_resigned)
            }
            GameEndReason.AI_RESIGNED -> context.getString(R.string.history_reason_ai_resigned)
        }

    private fun formatCompletedAt(completedAt: Long): String =
        runCatching { dateFormatter.format(Date(completedAt.coerceAtLeast(0L))) }.getOrDefault("")
}

fun formatGameNumber(id: Long): String {
    val safeValue = (id % 10_000L).coerceAtLeast(0L)
    return String.format(Locale.US, "GAME #%04d", safeValue)
}

fun formatPerformance(context: Context, totalMoves: Int, durationSeconds: Long): String =
    context.getString(
        R.string.history_performance_format,
        totalMoves.coerceAtLeast(0),
        formatDuration(durationSeconds)
    )

fun formatPerformance(totalMoves: Int, durationSeconds: Long): String =
    String.format(
        Locale.US,
        "%d moves · %s",
        totalMoves.coerceAtLeast(0),
        formatDuration(durationSeconds)
    )
