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
import com.example.chess.model.GameResultType
import com.example.chess.ui.common.setSingleClickListener
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class LocalTwoPlayerResultDialogFragment : DialogFragment() {

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        isCancelable = false
        val view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_local_two_player_result, null, false)
        val type = requireArguments().getString(ARG_TYPE).orEmpty()
        val title = requireArguments().getString(ARG_TITLE).orEmpty()
        val message = requireArguments().getString(ARG_MESSAGE).orEmpty()
        val moveCount = requireArguments().getInt(ARG_MOVE_COUNT)
        val reason = requireArguments().getString(ARG_REASON).orEmpty()

        view.findViewById<FrameLayout>(R.id.resultIconContainer).setBackgroundResource(
            if (type == GameResultType.DRAW.name) R.drawable.bg_result_draw else R.drawable.bg_result_victory
        )
        view.findViewById<ImageView>(R.id.imgResult)
            .setImageResource(if (type == GameResultType.DRAW.name) R.drawable.ic_result_draw else R.drawable.ic_result_crown)
        view.findViewById<TextView>(R.id.tvResultTitle).text = title
        view.findViewById<TextView>(R.id.tvResultMessage).text = message
        view.findViewById<TextView>(R.id.tvResultInfo).text =
            getString(R.string.local_two_player_result_info, moveCount, reason)
        view.findViewById<MaterialButton>(R.id.btnPlayAgain).setSingleClickListener {
            setFragmentResult(REQUEST_KEY, bundleOf(ACTION_KEY to ACTION_PLAY_AGAIN))
            dismiss()
        }
        view.findViewById<MaterialButton>(R.id.btnMainMenu).setSingleClickListener {
            setFragmentResult(REQUEST_KEY, bundleOf(ACTION_KEY to ACTION_MAIN_MENU))
            dismiss()
        }
        val dialog = MaterialAlertDialogBuilder(requireContext()).setView(view).create()
        dialog.setCanceledOnTouchOutside(false)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        return dialog
    }

    companion object {
        const val TAG = "LocalTwoPlayerResultDialog"
        const val REQUEST_KEY = "local_two_player_result_action"
        const val ACTION_KEY = "action"
        const val ACTION_PLAY_AGAIN = "play_again"
        const val ACTION_MAIN_MENU = "main_menu"
        private const val ARG_TYPE = "type"
        private const val ARG_TITLE = "title"
        private const val ARG_MESSAGE = "message"
        private const val ARG_MOVE_COUNT = "move_count"
        private const val ARG_REASON = "reason"

        fun newInstance(
            type: GameResultType,
            title: String,
            message: String,
            moveCount: Int,
            reason: String
        ): LocalTwoPlayerResultDialogFragment = LocalTwoPlayerResultDialogFragment().apply {
            arguments = bundleOf(
                ARG_TYPE to type.name,
                ARG_TITLE to title,
                ARG_MESSAGE to message,
                ARG_MOVE_COUNT to moveCount,
                ARG_REASON to reason
            )
        }
    }
}
