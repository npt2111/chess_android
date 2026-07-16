package com.example.chess.ui.common

import android.os.Build
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator

private const val DEFAULT_CLICK_DEBOUNCE_MS = 550L
private const val PRESS_SCALE = 0.94f
private const val PRESS_DURATION_MS = 80L
private const val RELEASE_DURATION_MS = 150L

fun View.setSingleClickListener(
    debounceMs: Long = DEFAULT_CLICK_DEBOUNCE_MS,
    removeDefaultRipple: Boolean = true,
    animatePress: Boolean = true,
    onClick: (View) -> Unit
) {
    if (removeDefaultRipple) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            foreground = null
        }
    }

    isClickable = true
    isFocusable = true

    if (animatePress) {
        setOnTouchListener { touchedView, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> touchedView.animatePressDown()
                MotionEvent.ACTION_UP,
                MotionEvent.ACTION_CANCEL -> touchedView.animatePressUp()
            }
            false
        }
    }

    setOnClickListener(object : View.OnClickListener {
        private var lastClickTime = 0L

        override fun onClick(view: View) {
            val now = SystemClock.elapsedRealtime()
            if (now - lastClickTime < debounceMs) return

            lastClickTime = now
            onClick(view)
        }
    })
}

private fun View.animatePressDown() {
    animate()
        .scaleX(PRESS_SCALE)
        .scaleY(PRESS_SCALE)
        .setDuration(PRESS_DURATION_MS)
        .setInterpolator(DecelerateInterpolator())
        .start()
}

private fun View.animatePressUp() {
    animate()
        .scaleX(1f)
        .scaleY(1f)
        .setDuration(RELEASE_DURATION_MS)
        .setInterpolator(OvershootInterpolator(1.8f))
        .start()
}
