package com.example.chess.ui.history

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.chess.R
import com.example.chess.ui.common.setSingleClickListener
import kotlinx.coroutines.launch

class HistoryFragment : Fragment() {
    private val viewModel: HistoryViewModel by viewModels()
    private val adapter = MatchHistoryAdapter()

    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyState: View
    private lateinit var loading: ProgressBar
    private lateinit var clearButton: View
    private lateinit var messageText: TextView

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_history, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        recyclerView = view.findViewById(R.id.historyRecyclerView)
        emptyState = view.findViewById(R.id.historyEmptyState)
        loading = view.findViewById(R.id.historyLoading)
        clearButton = view.findViewById(R.id.historyClearButton)
        messageText = view.findViewById(R.id.historyMessageText)

        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = adapter
        recyclerView.itemAnimator = null

        view.findViewById<View>(R.id.historyBackButton).setSingleClickListener {
            parentFragmentManager.popBackStack()
        }
        clearButton.setSingleClickListener { showClearDialog() }
        childFragmentManager.setFragmentResultListener(
            ClearHistoryDialogFragment.REQUEST_KEY,
            viewLifecycleOwner
        ) { _, bundle ->
            if (bundle.getString(ClearHistoryDialogFragment.ACTION_KEY) == ClearHistoryDialogFragment.ACTION_CONFIRM) {
                viewModel.clearHistory()
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { render(it) }
            }
        }
    }

    private fun render(state: HistoryUiState) {
        loading.visibility = if (state is HistoryUiState.Loading) View.VISIBLE else View.GONE
        recyclerView.visibility = if (state is HistoryUiState.Content) View.VISIBLE else View.GONE
        emptyState.visibility = if (state is HistoryUiState.Empty || state is HistoryUiState.Error) View.VISIBLE else View.GONE
        clearButton.isEnabled = state is HistoryUiState.Content
        clearButton.alpha = if (clearButton.isEnabled) 1f else 0.42f

        when (state) {
            is HistoryUiState.Content -> adapter.submitList(state.matches)
            HistoryUiState.Empty -> {
                adapter.submitList(emptyList())
                messageText.text = getString(R.string.history_empty_message)
            }
            is HistoryUiState.Error -> {
                adapter.submitList(emptyList())
                messageText.text = state.message
            }
            HistoryUiState.Loading -> Unit
        }
    }

    private fun showClearDialog() {
        if (!clearButton.isEnabled) return
        if (childFragmentManager.findFragmentByTag(ClearHistoryDialogFragment.TAG) != null) return
        ClearHistoryDialogFragment().show(childFragmentManager, ClearHistoryDialogFragment.TAG)
    }
}
