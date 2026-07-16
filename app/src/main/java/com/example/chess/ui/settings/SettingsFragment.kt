package com.example.chess.ui.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.chess.R
import com.example.chess.model.AppLanguage
import com.example.chess.model.SettingsUiState
import com.example.chess.ui.common.setSingleClickListener
import com.example.chess.utils.FirebaseTracker
import com.google.android.material.materialswitch.MaterialSwitch
import kotlinx.coroutines.launch

class SettingsFragment : Fragment() {
    private val viewModel: SettingsViewModel by viewModels()

    private lateinit var soundSwitch: MaterialSwitch
    private lateinit var languageSelectorContainer: View
    private lateinit var languageBadgeText: TextView
    private lateinit var languageNameText: TextView
    private lateinit var versionValueText: TextView
    private lateinit var developerValueText: TextView

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_settings, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        soundSwitch = view.findViewById(R.id.soundSwitch)
        languageSelectorContainer = view.findViewById(R.id.languageSelectorContainer)
        languageBadgeText = view.findViewById(R.id.languageBadgeText)
        languageNameText = view.findViewById(R.id.languageNameText)
        versionValueText = view.findViewById(R.id.versionValueText)
        developerValueText = view.findViewById(R.id.developerValueText)

        view.findViewById<ImageButton>(R.id.settingsBackButton).setSingleClickListener {
            parentFragmentManager.popBackStack()
        }
        languageSelectorContainer.setSingleClickListener {
            showLanguageDialog(viewModel.uiState.value.selectedLanguage)
        }
        childFragmentManager.setFragmentResultListener(
            LanguageSelectionDialogFragment.REQUEST_KEY,
            viewLifecycleOwner
        ) { _, bundle ->
            val language = AppLanguage.fromCode(bundle.getString(LanguageSelectionDialogFragment.LANGUAGE_KEY))
            viewModel.onLanguageSelected(language)
            FirebaseTracker.setLanguage(language.languageCode)
            FirebaseTracker.logButtonClick("settings_language_${language.languageCode}")
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { render(it) }
            }
        }
    }

    private fun render(state: SettingsUiState) {
        soundSwitch.setOnCheckedChangeListener(null)
        soundSwitch.isChecked = state.soundEnabled
        soundSwitch.setOnCheckedChangeListener { _, isChecked ->
            viewModel.onSoundEnabledChanged(isChecked)
        }
        languageBadgeText.text = when (state.selectedLanguage) {
            AppLanguage.ENGLISH -> getString(R.string.settings_language_badge_english)
            AppLanguage.VIETNAMESE -> getString(R.string.settings_language_badge_vietnamese)
        }
        languageNameText.text = when (state.selectedLanguage) {
            AppLanguage.ENGLISH -> getString(R.string.settings_language_english)
            AppLanguage.VIETNAMESE -> getString(R.string.settings_language_vietnamese)
        }
        languageSelectorContainer.contentDescription = getString(
            R.string.settings_language_selector_description,
            languageNameText.text
        )
        versionValueText.text = state.appVersion
        developerValueText.text = state.developerName
    }

    private fun showLanguageDialog(selectedLanguage: AppLanguage) {
        if (childFragmentManager.findFragmentByTag(LanguageSelectionDialogFragment.TAG) != null) return
        LanguageSelectionDialogFragment.newInstance(selectedLanguage)
            .show(childFragmentManager, LanguageSelectionDialogFragment.TAG)
    }
}
