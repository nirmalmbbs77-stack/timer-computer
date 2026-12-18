package com.example.timer

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

fun interface TimeSource {
    fun elapsedRealtimeMillis(): Long
}

class TimerViewModel(
    private val timeSource: TimeSource = TimeSource { SystemClock.elapsedRealtime() },
    private val tickDispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
) : ViewModel() {

    private val _uiState = MutableStateFlow(TimerUiState())
    val uiState: StateFlow<TimerUiState> = _uiState.asStateFlow()

    private var tickerJob: Job? = null
    private var runStartTimestampMillis: Long = 0L
    private var baseElapsedAtStartMillis: Long = 0L
    private var countdownStartRemainingMillis: Long = TimerUiState.DEFAULT_COUNTDOWN_MILLIS

    fun start() {
        val current = _uiState.value
        if (!current.canStart) return

        val now = timeSource.elapsedRealtimeMillis()
        runStartTimestampMillis = now

        when (current.mode) {
            TimerMode.STOPWATCH -> {
                baseElapsedAtStartMillis = current.elapsedMillis
                _uiState.update { it.copy(status = TimerStatus.RUNNING) }
            }
            TimerMode.COUNTDOWN -> {
                val startingRemaining = if (current.status == TimerStatus.FINISHED ||
                    current.countdownRemainingMillis <= 0L
                ) {
                    current.countdownTotalMillis
                } else {
                    current.countdownRemainingMillis
                }
                countdownStartRemainingMillis = startingRemaining
                _uiState.update {
                    it.copy(
                        status = TimerStatus.RUNNING,
                        countdownRemainingMillis = startingRemaining,
                    )
                }
            }
        }

        launchTicker()
    }

    fun stop() {
        val current = _uiState.value
        if (current.status != TimerStatus.RUNNING) return

        syncClockAt(timeSource.elapsedRealtimeMillis())
        tickerJob?.cancel()
        tickerJob = null

        _uiState.update { state ->
            if (state.status == TimerStatus.FINISHED) {
                state
            } else {
                state.copy(status = TimerStatus.PAUSED)
            }
        }
    }

    fun reset() {
        tickerJob?.cancel()
        tickerJob = null

        _uiState.update { state ->
            when (state.mode) {
                TimerMode.STOPWATCH -> state.copy(
                    status = TimerStatus.IDLE,
                    elapsedMillis = 0L,
                )
                TimerMode.COUNTDOWN -> state.copy(
                    status = TimerStatus.IDLE,
                    countdownRemainingMillis = state.countdownTotalMillis,
                )
            }
        }
    }

    fun selectMode(mode: TimerMode) {
        if (_uiState.value.mode == mode) return
        tickerJob?.cancel()
        tickerJob = null

        _uiState.update { state ->
            when (mode) {
                TimerMode.STOPWATCH -> state.copy(
                    mode = TimerMode.STOPWATCH,
                    status = if (state.elapsedMillis > 0L) TimerStatus.PAUSED else TimerStatus.IDLE,
                )
                TimerMode.COUNTDOWN -> state.copy(
                    mode = TimerMode.COUNTDOWN,
                    status = TimerStatus.IDLE,
                    countdownRemainingMillis = state.countdownTotalMillis,
                )
            }
        }
    }

    fun selectCountdownPreset(durationMillis: Long) {
        if (durationMillis <= 0L) return
        tickerJob?.cancel()
        tickerJob = null

        _uiState.update { state ->
            state.copy(
                mode = TimerMode.COUNTDOWN,
                status = TimerStatus.IDLE,
                countdownTotalMillis = durationMillis,
                countdownRemainingMillis = durationMillis,
                customDialogVisible = false,
            )
        }
    }

    fun openCustomDurationDialog() {
        if (_uiState.value.status == TimerStatus.RUNNING) return
        _uiState.update { it.copy(customDialogVisible = true) }
    }

    fun dismissCustomDurationDialog() {
        _uiState.update { it.copy(customDialogVisible = false) }
    }

    fun stepTimerForTest() {
        if (_uiState.value.status == TimerStatus.RUNNING) {
            syncClockAt(timeSource.elapsedRealtimeMillis())
        }
    }

    private fun launchTicker() {
        tickerJob?.cancel()
        tickerJob = viewModelScope.launch(tickDispatcher) {
            while (isActive) {
                syncClockAt(timeSource.elapsedRealtimeMillis())
                if (_uiState.value.status != TimerStatus.RUNNING) {
                    break
                }
                delay(TICK_INTERVAL_MILLIS)
            }
        }
    }

    private fun syncClockAt(nowMillis: Long) {
        val delta = (nowMillis - runStartTimestampMillis).coerceAtLeast(0L)
        val current = _uiState.value
        if (current.status != TimerStatus.RUNNING) return

        when (current.mode) {
            TimerMode.STOPWATCH -> {
                val updatedElapsed = baseElapsedAtStartMillis + delta
                _uiState.update { it.copy(elapsedMillis = updatedElapsed) }
            }
            TimerMode.COUNTDOWN -> {
                val remaining = (countdownStartRemainingMillis - delta).coerceAtLeast(0L)
                if (remaining == 0L) {
                    tickerJob?.cancel()
                    tickerJob = null
                    _uiState.update {
                        it.copy(
                            status = TimerStatus.FINISHED,
                            countdownRemainingMillis = 0L,
                        )
                    }
                } else {
                    _uiState.update { it.copy(countdownRemainingMillis = remaining) }
                }
            }
        }
    }

    override fun onCleared() {
        tickerJob?.cancel()
        super.onCleared()
    }

    companion object {
        private const val TICK_INTERVAL_MILLIS = 16L
    }
}
