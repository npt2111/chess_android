package com.example.chess.ui.history

import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.setFragmentResult
import com.example.chess.R
import com.example.chess.ui.common.setSingleClickListener
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class ClearHistoryDialogFragment : DialogFragment() {
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        isCancelable = false
        val view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_clear_history, null, false)
        view.findViewById<MaterialButton>(R.id.cancelClearHistoryButton).setSingleClickListener {
            setFragmentResult(REQUEST_KEY, bundleOf(ACTION_KEY to ACTION_CANCEL))
            dismiss()
        }
        view.findViewById<MaterialButton>(R.id.confirmClearHistoryButton).setSingleClickListener {
            setFragmentResult(REQUEST_KEY, bundleOf(ACTION_KEY to ACTION_CONFIRM))
            dismiss()
        }
        val dialog = MaterialAlertDialogBuilder(requireContext()).setView(view).create()
        dialog.setCanceledOnTouchOutside(false)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        return dialog
    }

    companion object {
        const val TAG = "ClearHistoryDialog"
        const val REQUEST_KEY = "clear_history_action"
        const val ACTION_KEY = "action"
        const val ACTION_CONFIRM = "confirm"
        const val ACTION_CANCEL = "cancel"
    }
}
