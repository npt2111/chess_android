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
import com.example.chess.model.PieceColor
import com.example.chess.ui.common.setSingleClickListener
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class LocalTwoPlayerResignDialogFragment : DialogFragment() {
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        isCancelable = false
        val color = requireArguments().getString(ARG_COLOR).orEmpty()
        val message = if (color == PieceColor.WHITE.name) {
            getString(R.string.local_two_player_white_resign_question)
        } else {
            getString(R.string.local_two_player_black_resign_question)
        }
        val view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_local_two_player_confirm, null, false)
        view.findViewById<FrameLayout>(R.id.confirmIconContainer).setBackgroundResource(R.drawable.bg_result_defeat)
        view.findViewById<ImageView>(R.id.confirmIcon).setImageResource(R.drawable.ic_result_draw)
        view.findViewById<TextView>(R.id.confirmTitle).setText(R.string.local_two_player_resign_title)
        view.findViewById<TextView>(R.id.confirmMessage).text = message
        view.findViewById<MaterialButton>(R.id.confirmPositiveButton).apply {
            setText(R.string.local_two_player_resign)
            setSingleClickListener {
                setFragmentResult(REQUEST_KEY, bundleOf(ACTION_KEY to ACTION_CONFIRM))
                dismiss()
            }
        }
        view.findViewById<MaterialButton>(R.id.confirmNegativeButton).apply {
            setText(R.string.local_two_player_keep_playing)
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
        const val TAG = "LocalTwoPlayerResignDialog"
        const val REQUEST_KEY = "local_two_player_resign_action"
        const val ACTION_KEY = "action"
        const val ACTION_CONFIRM = "confirm"
        const val ACTION_CANCEL = "cancel"
        private const val ARG_COLOR = "color"

        fun newInstance(color: PieceColor): LocalTwoPlayerResignDialogFragment =
            LocalTwoPlayerResignDialogFragment().apply {
                arguments = bundleOf(ARG_COLOR to color.name)
            }
    }
}
