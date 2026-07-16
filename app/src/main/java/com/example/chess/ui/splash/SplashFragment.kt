package com.example.chess.ui.splash

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.chess.R
import com.example.chess.ui.home.HomeFragment

class SplashFragment : Fragment() {

    private val openHome = Runnable {
        if (!isAdded || parentFragmentManager.isStateSaved) return@Runnable

        parentFragmentManager.beginTransaction()
            .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
            .replace(R.id.fragmentContainer, HomeFragment())
            .commit()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_splash, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        view.findViewById<View>(R.id.chessLogo).apply {
            alpha = 0f
            scaleX = 0.82f
            scaleY = 0.82f
            animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(650L).start()
        }
        view.findViewById<View>(R.id.appTitle).apply {
            alpha = 0f
            translationY = 20f
            animate().alpha(1f).translationY(0f).setStartDelay(220L).setDuration(500L).start()
        }

        view.postDelayed(openHome, SPLASH_DURATION_MS)
    }

    override fun onDestroyView() {
        view?.removeCallbacks(openHome)
        super.onDestroyView()
    }

    private companion object {
        const val SPLASH_DURATION_MS = 2_200L
    }
}
