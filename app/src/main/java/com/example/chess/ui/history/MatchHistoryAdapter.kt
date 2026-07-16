package com.example.chess.ui.history

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import com.example.chess.R

class MatchHistoryAdapter : ListAdapter<MatchHistoryItemUiModel, MatchHistoryViewHolder>(DiffCallback) {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MatchHistoryViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_match_history, parent, false)
        return MatchHistoryViewHolder(view)
    }

    override fun onBindViewHolder(holder: MatchHistoryViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    private object DiffCallback : DiffUtil.ItemCallback<MatchHistoryItemUiModel>() {
        override fun areItemsTheSame(oldItem: MatchHistoryItemUiModel, newItem: MatchHistoryItemUiModel): Boolean =
            oldItem.stableId == newItem.stableId

        override fun areContentsTheSame(oldItem: MatchHistoryItemUiModel, newItem: MatchHistoryItemUiModel): Boolean =
            oldItem == newItem
    }
}
