package com.example.chess.ui.history

import java.text.DateFormat
import java.util.Date
import java.util.Locale

fun formatDuration(totalSeconds: Long): String {
    val safeSeconds = totalSeconds.coerceAtLeast(0L)
    val hours = safeSeconds / 3600L
    val minutes = (safeSeconds % 3600L) / 60L
    val seconds = safeSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

class MatchDateFormatter {
    private val formatter: DateFormat = DateFormat.getDateTimeInstance(
        DateFormat.MEDIUM,
        DateFormat.SHORT,
        Locale.getDefault()
    )

    fun format(completedAt: Long): String =
        runCatching { formatter.format(Date(completedAt.coerceAtLeast(0L))) }
            .getOrDefault("")
}
