package com.example

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.timer.TimerScreen
import com.example.timer.TimerStatus
import com.example.timer.TimerViewModel
import com.example.ui.theme.PulseTimerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PulseTimerTheme {
                val timerViewModel: TimerViewModel = viewModel()
                val uiState by timerViewModel.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(uiState.status) {
                    if (uiState.status == TimerStatus.FINISHED) {
                        val toneGenerator = runCatching {
                            ToneGenerator(AudioManager.STREAM_NOTIFICATION, 75).apply {
                                startTone(ToneGenerator.TONE_PROP_BEEP2, 350)
                            }
                        }.getOrNull()
                        if (toneGenerator != null) {
                            kotlinx.coroutines.delay(450L)
                            runCatching { toneGenerator.release() }
                        }
                    }
                }

                TimerScreen(
                    uiState = uiState,
                    onStart = timerViewModel::start,
                    onStop = timerViewModel::stop,
                    onReset = timerViewModel::reset,
                    onSelectMode = timerViewModel::selectMode,
                    onSelectPreset = timerViewModel::selectCountdownPreset,
                    onOpenCustomDialog = timerViewModel::openCustomDurationDialog,
                    onDismissCustomDialog = timerViewModel::dismissCustomDurationDialog,
                )
            }
        }
    }
}
