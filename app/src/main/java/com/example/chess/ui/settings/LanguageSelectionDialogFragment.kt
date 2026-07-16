package com.example.chess.ui.settings

import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.setFragmentResult
import com.example.chess.R
import com.example.chess.model.AppLanguage
import com.example.chess.ui.common.setSingleClickListener
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class LanguageSelectionDialogFragment : DialogFragment() {
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        isCancelable = true
        val selected = AppLanguage.fromCode(requireArguments().getString(ARG_SELECTED_LANGUAGE))
        val view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_language_selection, null, false)
        view.findViewById<TextView>(R.id.languageDialogTitle).text = getString(R.string.settings_select_language)
        bindOption(view, R.id.englishOption, R.id.englishCheck, AppLanguage.ENGLISH, selected)
        bindOption(view, R.id.vietnameseOption, R.id.vietnameseCheck, AppLanguage.VIETNAMESE, selected)

        val dialog = MaterialAlertDialogBuilder(requireContext()).setView(view).create()
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        return dialog
    }

    private fun bindOption(view: View, optionId: Int, checkId: Int, language: AppLanguage, selected: AppLanguage) {
        val option = view.findViewById<LinearLayout>(optionId)
        val check = view.findViewById<TextView>(checkId)
        val isSelected = language == selected
        option.isSelected = isSelected
        check.visibility = if (isSelected) View.VISIBLE else View.INVISIBLE
        option.setSingleClickListener {
            setFragmentResult(
                REQUEST_KEY,
                bundleOf(LANGUAGE_KEY to language.languageCode)
            )
            dismiss()
        }
    }

    companion object {
        const val TAG = "LanguageSelectionDialog"
        const val REQUEST_KEY = "language_selection_action"
        const val LANGUAGE_KEY = "language"
        private const val ARG_SELECTED_LANGUAGE = "selected_language"

        fun newInstance(selectedLanguage: AppLanguage): LanguageSelectionDialogFragment =
            LanguageSelectionDialogFragment().apply {
                arguments = bundleOf(ARG_SELECTED_LANGUAGE to selectedLanguage.languageCode)
            }
    }
}
