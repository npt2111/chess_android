package com.example.chess.ui.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.chess.R
import com.example.chess.ui.common.setSingleClickListener
import com.example.chess.ui.donate.DonateFragment
import com.example.chess.ui.history.HistoryFragment
import com.example.chess.ui.pva.PvaFragment
import com.example.chess.ui.pvp.LocalTwoPlayerFragment
import com.example.chess.ui.settings.SettingsFragment
import com.example.chess.utils.FirebaseTracker

class HomeFragment : Fragment() {

    private lateinit var levelViews: List<TextView>
    private lateinit var engineLabel: View
    private lateinit var engineSelector: View

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_home, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        levelViews = listOf(
            view.findViewById(R.id.stdLevel),
            view.findViewById(R.id.proLevel),
            view.findViewById(R.id.gmLevel)
        )
        view.findViewById<TextView>(R.id.stdLevel).tag = LEVEL_STD
        view.findViewById<TextView>(R.id.proLevel).tag = LEVEL_PRO
        view.findViewById<TextView>(R.id.gmLevel).tag = LEVEL_GM
        levelViews.forEach { level ->
            level.setSingleClickListener {
                selectLevel(level)
                openPlayerVsAi(level.tag as? String ?: LEVEL_STD)
            }
        }
        engineLabel = view.findViewById(R.id.engineLabel)
        engineSelector = view.findViewById(R.id.engineSelector)
        view.findViewById<View>(R.id.playVsAiButton).setSingleClickListener {
            showEngineSelector()
        }
        view.findViewById<View>(R.id.twoPlayersButton).setSingleClickListener {
            openLocalTwoPlayer()
        }
        view.findViewById<View>(R.id.historyButton).setSingleClickListener {
            openHistory()
        }
        view.findViewById<View>(R.id.settingsButton).setSingleClickListener {
            openSettings()
        }
        view.findViewById<View>(R.id.donateButton).setSingleClickListener {
            openDonate()
        }
        listOf(
            view.findViewById<View>(R.id.homeLogoContainer),
            view.findViewById<View>(R.id.actions)
        ).forEachIndexed { index, child ->
            child.alpha = 0f
            child.translationY = 18f
            child.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(90L * index)
                .setDuration(380L)
                .start()
        }
    }

    private fun showEngineSelector() {
        if (engineSelector.visibility == View.VISIBLE) return

        listOf(engineLabel, engineSelector).forEachIndexed { index, child ->
            child.alpha = 0f
            child.translationY = 16f
            child.visibility = View.VISIBLE
            child.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(80L * index)
                .setDuration(260L)
                .start()
        }
    }

    private fun selectLevel(selected: TextView) {
        val cyan = ContextCompat.getColor(requireContext(), R.color.cyber_cyan)
        val muted = ContextCompat.getColor(requireContext(), R.color.cyber_text_muted)

        levelViews.forEach { level ->
            val isSelected = level == selected
            level.setBackgroundResource(if (isSelected) R.drawable.bg_engine_selected else 0)
            level.setTextColor(if (isSelected) cyan else muted)
            level.typeface = android.graphics.Typeface.create(
                "monospace",
                if (isSelected) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL
            )
        }
    }

    private fun openPlayerVsAi(level: String) {
        FirebaseTracker.logNavigation("player_vs_ai")
        FirebaseTracker.logGameStart("player_vs_ai", level)
        parentFragmentManager.beginTransaction()
            .setCustomAnimations(
                android.R.anim.fade_in,
                android.R.anim.fade_out,
                android.R.anim.fade_in,
                android.R.anim.fade_out
            )
            .replace(R.id.fragmentContainer, PvaFragment.newInstance(level))
            .addToBackStack(PvaFragment::class.java.simpleName)
            .commit()
    }

    private fun openLocalTwoPlayer() {
        FirebaseTracker.logNavigation("local_two_player")
        FirebaseTracker.logGameStart("local_two_player")
        parentFragmentManager.beginTransaction()
            .setCustomAnimations(
                android.R.anim.fade_in,
                android.R.anim.fade_out,
                android.R.anim.fade_in,
                android.R.anim.fade_out
            )
            .replace(R.id.fragmentContainer, LocalTwoPlayerFragment())
            .addToBackStack(LocalTwoPlayerFragment::class.java.simpleName)
            .commit()
    }

    private fun openHistory() {
        FirebaseTracker.logNavigation("history")
        parentFragmentManager.beginTransaction()
            .setCustomAnimations(
                android.R.anim.fade_in,
                android.R.anim.fade_out,
                android.R.anim.fade_in,
                android.R.anim.fade_out
            )
            .replace(R.id.fragmentContainer, HistoryFragment())
            .addToBackStack(HistoryFragment::class.java.simpleName)
            .commit()
    }

    private fun openSettings() {
        FirebaseTracker.logNavigation("settings")
        parentFragmentManager.beginTransaction()
            .setCustomAnimations(
                android.R.anim.fade_in,
                android.R.anim.fade_out,
                android.R.anim.fade_in,
                android.R.anim.fade_out
            )
            .replace(R.id.fragmentContainer, SettingsFragment())
            .addToBackStack(SettingsFragment::class.java.simpleName)
            .commit()
    }

    private fun openDonate() {
        FirebaseTracker.logNavigation("donate")
        parentFragmentManager.beginTransaction()
            .setCustomAnimations(
                android.R.anim.fade_in,
                android.R.anim.fade_out,
                android.R.anim.fade_in,
                android.R.anim.fade_out
            )
            .replace(R.id.fragmentContainer, DonateFragment())
            .addToBackStack(DonateFragment::class.java.simpleName)
            .commit()
    }

    companion object {
        private const val LEVEL_STD = "STD"
        private const val LEVEL_PRO = "PRO"
        private const val LEVEL_GM = "GM"
    }
}
