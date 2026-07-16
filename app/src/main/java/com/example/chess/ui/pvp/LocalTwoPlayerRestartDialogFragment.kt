package com.example.chess.ui.pvp

import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.setFragmentResult
import com.example.chess.R
import com.example.chess.ui.common.setSingleClickListener
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class LocalTwoPlayerRestartDialogFragment : DialogFragment() {
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        isCancelable = false
        val view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_local_two_player_confirm, null, false)
        view.findViewById<FrameLayout>(R.id.confirmIconContainer).setBackgroundResource(R.drawable.bg_result_draw)
        view.findViewById<ImageView>(R.id.confirmIcon).setImageResource(R.drawable.ic_reset)
        view.findViewById<TextView>(R.id.confirmTitle).setText(R.string.local_two_player_restart_title)
        view.findViewById<TextView>(R.id.confirmMessage).setText(R.string.local_two_player_restart_message)
        view.findViewById<MaterialButton>(R.id.confirmPositiveButton).apply {
            setText(R.string.local_two_player_play_again)
            setSingleClickListener {
                setFragmentResult(REQUEST_KEY, bundleOf(ACTION_KEY to ACTION_CONFIRM))
                dismiss()
            }
        }
        view.findViewById<MaterialButton>(R.id.confirmNegativeButton).apply {
            setText(R.string.local_two_player_cancel)
            setSingleClickListener {
                setFragmentResult(REQUEST_KEY, bundleOf(ACTION_KEY to ACTION_CANCEL))
                dismiss()
            }
        }
        val dialog = MaterialAlertDialogBuilder(requireContext()).setView(view).create()
        dialog.setCanceledOnTouchOutside(false)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        return dialog
    }

    companion object {
        const val TAG = "LocalTwoPlayerRestartDialog"
        const val REQUEST_KEY = "local_two_player_restart_action"
        const val ACTION_KEY = "action"
        const val ACTION_CONFIRM = "confirm"
        const val ACTION_CANCEL = "cancel"
    }
}
