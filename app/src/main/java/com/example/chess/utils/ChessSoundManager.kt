package com.example.chess.utils

import android.content.Context
import android.media.MediaPlayer
import com.example.chess.R
import com.example.chess.data.settings.SettingsPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

class ChessSoundManager(
    context: Context,
    scope: CoroutineScope
) {
    private val appContext = context.applicationContext
    private var soundEnabled = true
    private var movePlayer: MediaPlayer? = MediaPlayer.create(appContext, R.raw.soundchess)

    init {
        scope.launch {
            SettingsPreferences(appContext).soundEnabled
                .distinctUntilChanged()
                .collect { enabled -> soundEnabled = enabled }
        }
    }

    fun playMove() {
        if (!soundEnabled) return
        val player = movePlayer ?: MediaPlayer.create(appContext, R.raw.soundchess).also {
            movePlayer = it
        } ?: return

        runCatching {
            if (player.isPlaying) {
                player.pause()
            }
            player.seekTo(0)
            player.start()
        }
    }

    fun release() {
        movePlayer?.release()
        movePlayer = null
    }
}
