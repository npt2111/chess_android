package com.example.chess.ui.pva

import android.app.Dialog
import android.os.Bundle
import com.example.chess.R
import com.example.chess.model.PieceType
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import androidx.fragment.app.DialogFragment

class PromotionDialogFragment(
    private val onSelected: (PieceType) -> Unit
) : DialogFragment() {

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val pieces = arrayOf(
            getString(R.string.promotion_queen),
            getString(R.string.promotion_rook),
            getString(R.string.promotion_bishop),
            getString(R.string.promotion_knight)
        )
        val types = arrayOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)
        return MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.promotion_title)
            .setItems(pieces) { _, which ->
                onSelected(types[which])
            }
            .create()
    }

    companion object {
        const val TAG = "PromotionDialog"
    }
}
