package com.example.chess.ui.history

import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.example.chess.R
import com.google.android.material.card.MaterialCardView

class MatchHistoryViewHolder(
    itemView: View
) : RecyclerView.ViewHolder(itemView) {
    private val card: MaterialCardView = itemView.findViewById(R.id.historyCard)
    private val leftAccent: View = itemView.findViewById(R.id.historyLeftAccent)
    private val iconContainer: FrameLayout = itemView.findViewById(R.id.historyIconContainer)
    private val modeIcon: ImageView = itemView.findViewById(R.id.historyModeIcon)
    private val modeTitle: TextView = itemView.findViewById(R.id.historyModeTitle)
    private val gameNumber: TextView = itemView.findViewById(R.id.historyGameNumber)
    private val result: TextView = itemView.findViewById(R.id.historyResult)
    private val primaryLabel: TextView = itemView.findViewById(R.id.historyPrimaryLabel)
    private val primaryValue: TextView = itemView.findViewById(R.id.historyPrimaryValue)
    private val performanceLabel: TextView = itemView.findViewById(R.id.historyPerformanceLabel)
    private val performanceValue: TextView = itemView.findViewById(R.id.historyPerformanceValue)
    private val reason: TextView = itemView.findViewById(R.id.historyReason)
    private val date: TextView = itemView.findViewById(R.id.historyDate)

    fun bind(item: MatchHistoryItemUiModel) {
        modeTitle.text = item.modeTitle
        gameNumber.text = item.gameNumber
        result.text = item.resultText
        primaryLabel.text = item.primaryInfoLabel
        primaryValue.text = item.primaryInfoValue
        performanceLabel.text = item.performanceLabel
        performanceValue.text = item.performanceValue
        reason.text = item.endReasonText
        date.text = item.completedDateText
        modeIcon.setImageResource(item.modeIconRes)
        applyResultStyle(item.resultStyle)
    }

    private fun applyResultStyle(style: HistoryResultStyle) {
        val context = itemView.context
        val colors = when (style) {
            HistoryResultStyle.VICTORY -> StyleColors(
                stroke = R.color.history_victory_stroke,
                text = R.color.history_victory_text,
                badge = R.drawable.bg_history_badge_victory,
                icon = R.drawable.bg_history_icon_victory,
                showAccent = false
            )
            HistoryResultStyle.DEFEAT -> StyleColors(
                stroke = R.color.history_defeat_stroke,
                text = R.color.history_defeat_text,
                badge = R.drawable.bg_history_badge_defeat,
                icon = R.drawable.bg_history_icon_defeat,
                showAccent = true
            )
            HistoryResultStyle.DRAW -> StyleColors(
                stroke = R.color.history_draw_stroke,
                text = R.color.history_draw_text,
                badge = R.drawable.bg_history_badge_draw,
                icon = R.drawable.bg_history_icon_draw,
                showAccent = false
            )
            HistoryResultStyle.WHITE_WIN -> StyleColors(
                stroke = R.color.history_white_win_stroke,
                text = R.color.history_white_win_text,
                badge = R.drawable.bg_history_badge_white_win,
                icon = R.drawable.bg_history_icon_white_win,
                showAccent = false
            )
            HistoryResultStyle.BLACK_WIN -> StyleColors(
                stroke = R.color.history_black_win_stroke,
                text = R.color.history_black_win_text,
                badge = R.drawable.bg_history_badge_black_win,
                icon = R.drawable.bg_history_icon_black_win,
                showAccent = false
            )
        }
        val strokeColor = ContextCompat.getColor(context, colors.stroke)
        val textColor = ContextCompat.getColor(context, colors.text)
        card.strokeColor = strokeColor
        result.setBackgroundResource(colors.badge)
        result.setTextColor(textColor)
        iconContainer.setBackgroundResource(colors.icon)
        modeIcon.setColorFilter(textColor)
        primaryValue.setTextColor(textColor)
        leftAccent.isVisible = colors.showAccent
        leftAccent.setBackgroundColor(strokeColor)
    }

    private data class StyleColors(
        val stroke: Int,
        val text: Int,
        val badge: Int,
        val icon: Int,
        val showAccent: Boolean
    )
}
