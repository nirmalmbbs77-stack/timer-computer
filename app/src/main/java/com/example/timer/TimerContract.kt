package com.example.timer

enum class TimerMode {
    STOPWATCH,
    COUNTDOWN,
}

enum class TimerStatus {
    IDLE,
    RUNNING,
    PAUSED,
    FINISHED,
}

data class FormattedTime(
    val mainDigits: String,
    val centiseconds: String,
    val hasHours: Boolean,
)

data class TimerUiState(
    val mode: TimerMode = TimerMode.STOPWATCH,
    val status: TimerStatus = TimerStatus.IDLE,
    val elapsedMillis: Long = 0L,
    val countdownTotalMillis: Long = DEFAULT_COUNTDOWN_MILLIS,
    val countdownRemainingMillis: Long = DEFAULT_COUNTDOWN_MILLIS,
    val customDialogVisible: Boolean = false,
) {
    val displayMillis: Long
        get() = when (mode) {
            TimerMode.STOPWATCH -> elapsedMillis
            TimerMode.COUNTDOWN -> countdownRemainingMillis
        }

    val dialProgress: Float
        get() = when (mode) {
            TimerMode.STOPWATCH -> ((elapsedMillis % 60_000L) / 60_000f).coerceIn(0f, 1f)
            TimerMode.COUNTDOWN -> if (countdownTotalMillis > 0L) {
                (countdownRemainingMillis.toFloat() / countdownTotalMillis.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
        }

    val canStart: Boolean
        get() = status != TimerStatus.RUNNING &&
            (mode == TimerMode.STOPWATCH || countdownTotalMillis > 0L)

    val canStop: Boolean
        get() = status == TimerStatus.RUNNING

    val canReset: Boolean
        get() = when (mode) {
            TimerMode.STOPWATCH -> elapsedMillis > 0L || status == TimerStatus.RUNNING
            TimerMode.COUNTDOWN ->
                status != TimerStatus.IDLE || countdownRemainingMillis != countdownTotalMillis
        }

    companion object {
        const val DEFAULT_COUNTDOWN_MILLIS = 5 * 60_000L
        val PRESET_DURATIONS_MILLIS = listOf(
            1 * 60_000L,
            3 * 60_000L,
            5 * 60_000L,
            10 * 60_000L,
            15 * 60_000L,
        )
    }
}

fun formatTimerMillis(rawMillis: Long): FormattedTime {
    val safeMillis = rawMillis.coerceAtLeast(0L)
    val totalSeconds = safeMillis / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    val centis = (safeMillis % 1000L) / 10L

    val main = if (hours > 0L) {
        String.format("%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
    val centisText = String.format(".%02d", centis)
    return FormattedTime(
        mainDigits = main,
        centiseconds = centisText,
        hasHours = hours > 0L,
    )
}
