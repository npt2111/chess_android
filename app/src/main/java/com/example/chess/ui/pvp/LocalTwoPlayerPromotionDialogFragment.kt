package com.example.chess.ui.pvp

import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.DialogFragment
import com.example.chess.R
import com.example.chess.model.PieceColor
import com.example.chess.model.PieceType
import com.example.chess.ui.common.setSingleClickListener
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class LocalTwoPlayerPromotionDialogFragment(
    private val color: PieceColor,
    private val onSelected: (PieceType) -> Unit
) : DialogFragment() {

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        isCancelable = false
        val view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_local_two_player_promotion, null, false)
        val options = view.findViewById<LinearLayout>(R.id.promotionOptions)
        listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT).forEach { type ->
            options.addView(optionView(type))
        }
        val dialog = MaterialAlertDialogBuilder(requireContext()).setView(view).create()
        dialog.setCanceledOnTouchOutside(false)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        return dialog
    }

    private fun optionView(type: PieceType): TextView =
        TextView(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
            gravity = Gravity.CENTER
            text = glyph(type, color)
            textSize = 38f
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.SERIF, android.graphics.Typeface.BOLD)
            setTextColor(
                if (color == PieceColor.WHITE) Color.WHITE
                else ContextCompat.getColor(context, R.color.cyber_surface_lowest)
            )
            setShadowLayer(8f, 0f, 0f, ContextCompat.getColor(context, R.color.cyber_cyan_bright))
            setSingleClickListener(debounceMs = 350L) {
                onSelected(type)
                dismiss()
            }
        }

    private fun glyph(type: PieceType, color: PieceColor): String {
        val codePoint = when (type) {
            PieceType.QUEEN -> if (color == PieceColor.WHITE) 0x2655 else 0x265B
            PieceType.ROOK -> if (color == PieceColor.WHITE) 0x2656 else 0x265C
            PieceType.BISHOP -> if (color == PieceColor.WHITE) 0x2657 else 0x265D
            PieceType.KNIGHT -> if (color == PieceColor.WHITE) 0x2658 else 0x265E
            PieceType.KING -> if (color == PieceColor.WHITE) 0x2654 else 0x265A
            PieceType.PAWN -> if (color == PieceColor.WHITE) 0x2659 else 0x265F
        }
        return String(Character.toChars(codePoint))
    }

    companion object {
        const val TAG = "LocalTwoPlayerPromotionDialog"
    }
}
