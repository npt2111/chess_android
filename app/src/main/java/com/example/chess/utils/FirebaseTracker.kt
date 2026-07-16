package com.example.chess.utils

import android.content.Context
import android.os.Bundle
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.perf.FirebasePerformance
import com.google.firebase.perf.metrics.Trace

object FirebaseTracker {
    private const val PARAM_SCREEN_NAME = "screen_name"
    private const val PARAM_SCREEN_CLASS = "screen_class"
    private const val PARAM_TARGET = "target"
    private const val PARAM_ACTION = "action"
    private const val PARAM_LEVEL = "level"
    private const val PARAM_MODE = "mode"
    private const val PARAM_RESULT = "result"
    private const val PARAM_REASON = "reason"
    private const val PARAM_MOVES = "moves"

    private lateinit var analytics: FirebaseAnalytics
    private val crashlytics: FirebaseCrashlytics by lazy { FirebaseCrashlytics.getInstance() }
    private val performance: FirebasePerformance by lazy { FirebasePerformance.getInstance() }

    fun initialize(context: Context) {
        analytics = FirebaseAnalytics.getInstance(context.applicationContext)
        crashlytics.setCustomKey("app_package", context.packageName)
    }

    fun logScreen(screenName: String, screenClass: String) {
        if (!::analytics.isInitialized) return

        val params = Bundle().apply {
            putString(PARAM_SCREEN_NAME, screenName)
            putString(PARAM_SCREEN_CLASS, screenClass)
        }
        analytics.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, params)
        crashlytics.log("screen_view: $screenName")
    }

    fun logNavigation(target: String) {
        logEvent("navigation_click", PARAM_TARGET to target)
    }

    fun logButtonClick(action: String) {
        logEvent("button_click", PARAM_ACTION to action)
    }

    fun logGameStart(mode: String, level: String? = null) {
        val params = buildList {
            add(PARAM_MODE to mode)
            if (level != null) add(PARAM_LEVEL to level)
        }.toTypedArray()
        logEvent("game_start", *params)
        crashlytics.setCustomKey("last_game_mode", mode)
        if (level != null) crashlytics.setCustomKey("last_ai_level", level)
    }

    fun logGameEnd(mode: String, result: String, reason: String, moves: Int) {
        logEvent(
            "game_end",
            PARAM_MODE to mode,
            PARAM_RESULT to result,
            PARAM_REASON to reason,
            PARAM_MOVES to moves
        )
        crashlytics.setCustomKey("last_game_result", result)
        crashlytics.setCustomKey("last_game_reason", reason)
        crashlytics.setCustomKey("last_game_moves", moves)
    }

    fun setLanguage(languageCode: String) {
        if (!::analytics.isInitialized) return

        analytics.setUserProperty("app_language", languageCode)
        crashlytics.setCustomKey("app_language", languageCode)
    }

    fun recordNonFatal(throwable: Throwable, context: String) {
        crashlytics.log("non_fatal_context: $context")
        crashlytics.recordException(throwable)
    }

    fun startTrace(name: String): Trace =
        performance.newTrace(name).apply { start() }

    private fun logEvent(name: String, vararg params: Pair<String, Any>) {
        if (!::analytics.isInitialized) return

        val bundle = Bundle().apply {
            params.forEach { (key, value) ->
                when (value) {
                    is String -> putString(key, value)
                    is Int -> putLong(key, value.toLong())
                    is Long -> putLong(key, value)
                    is Double -> putDouble(key, value)
                    is Boolean -> putString(key, value.toString())
                }
            }
        }
        analytics.logEvent(name, bundle)
    }
}
