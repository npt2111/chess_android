package com.example.chess

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import com.example.chess.data.settings.SettingsPreferences
import com.example.chess.ui.splash.SplashFragment
import com.example.chess.utils.FirebaseTracker
import com.example.chess.utils.LocaleHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FirebaseTracker.initialize(this)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        registerScreenTracking()
        applySavedLanguage()

        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, SplashFragment())
                .commit()
        }
    }

    private fun applySavedLanguage() {
        lifecycleScope.launch {
            val language = SettingsPreferences(applicationContext).selectedLanguage.first()
            LocaleHelper.applyLanguage(language)
            FirebaseTracker.setLanguage(language.languageCode)
        }
    }

    private fun registerScreenTracking() {
        supportFragmentManager.registerFragmentLifecycleCallbacks(
            object : FragmentManager.FragmentLifecycleCallbacks() {
                override fun onFragmentResumed(fragmentManager: FragmentManager, fragment: Fragment) {
                    FirebaseTracker.logScreen(
                        screenName = fragment::class.java.simpleName.removeSuffix("Fragment"),
                        screenClass = fragment::class.java.name
                    )
                }
            },
            true
        )
    }
}
