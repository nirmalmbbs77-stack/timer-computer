package com.example

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.timer.TimeSource
import com.example.timer.TimerMode
import com.example.timer.TimerScreen
import com.example.timer.TimerStatus
import com.example.timer.TimerViewModel
import com.example.timer.formatTimerMillis
import com.example.ui.theme.PulseTimerTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TimerTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `formatTimerMillis formats seconds and hours cleanly`() {
        val zero = formatTimerMillis(0L)
        assertEquals("00:00", zero.mainDigits)
        assertEquals(".00", zero.centiseconds)
        assertFalse(zero.hasHours)

        val subHour = formatTimerMillis(65_430L)
        assertEquals("01:05", subHour.mainDigits)
        assertEquals(".43", subHour.centiseconds)
        assertFalse(subHour.hasHours)

        val overHour = formatTimerMillis(3_661_090L)
        assertEquals("01:01:01", overHour.mainDigits)
        assertEquals(".09", overHour.centiseconds)
        assertTrue(overHour.hasHours)
    }

    @Test
    fun `stopwatch start stop and reset flow tracks elapsed time accurately`() {
        var now = 1_000L
        val viewModel = TimerViewModel(
            timeSource = TimeSource { now },
            tickDispatcher = testDispatcher,
        )

        assertEquals(TimerStatus.IDLE, viewModel.uiState.value.status)
        assertEquals(0L, viewModel.uiState.value.elapsedMillis)

        viewModel.start()
        assertEquals(TimerStatus.RUNNING, viewModel.uiState.value.status)

        now = 3_750L
        viewModel.stepTimerForTest()
        assertEquals(2_750L, viewModel.uiState.value.elapsedMillis)

        now = 4_250L
        viewModel.stop()
        assertEquals(TimerStatus.PAUSED, viewModel.uiState.value.status)
        assertEquals(3_250L, viewModel.uiState.value.elapsedMillis)

        // Resume from paused time
        now = 10_000L
        viewModel.start()
        now = 11_500L
        viewModel.stop()
        assertEquals(4_750L, viewModel.uiState.value.elapsedMillis)

        viewModel.reset()
        assertEquals(TimerStatus.IDLE, viewModel.uiState.value.status)
        assertEquals(0L, viewModel.uiState.value.elapsedMillis)
    }

    @Test
    fun `countdown reaches finished state and resets to preset duration`() {
        var now = 5_000L
        val viewModel = TimerViewModel(
            timeSource = TimeSource { now },
            tickDispatcher = testDispatcher,
        )

        viewModel.selectMode(TimerMode.COUNTDOWN)
        viewModel.selectCountdownPreset(60_000L)
        assertEquals(60_000L, viewModel.uiState.value.countdownRemainingMillis)

        viewModel.start()
        now = 25_000L
        viewModel.stepTimerForTest()
        assertEquals(40_000L, viewModel.uiState.value.countdownRemainingMillis)

        now = 70_000L
        viewModel.stepTimerForTest()
        assertEquals(TimerStatus.FINISHED, viewModel.uiState.value.status)
        assertEquals(0L, viewModel.uiState.value.countdownRemainingMillis)

        viewModel.reset()
        assertEquals(TimerStatus.IDLE, viewModel.uiState.value.status)
        assertEquals(60_000L, viewModel.uiState.value.countdownRemainingMillis)
    }

    @Test
    fun `timer ui buttons toggle start stop and reset states`() {
        var now = 0L
        val viewModel = TimerViewModel(
            timeSource = TimeSource { now },
            tickDispatcher = testDispatcher,
        )

        composeTestRule.setContent {
            PulseTimerTheme {
                val state by viewModel.uiState.collectAsState()
                TimerScreen(
                    uiState = state,
                    onStart = viewModel::start,
                    onStop = viewModel::stop,
                    onReset = viewModel::reset,
                    onSelectMode = viewModel::selectMode,
                    onSelectPreset = viewModel::selectCountdownPreset,
                    onOpenCustomDialog = viewModel::openCustomDurationDialog,
                    onDismissCustomDialog = viewModel::dismissCustomDurationDialog,
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("timer_main_digits").assertTextEquals("00:00")
        composeTestRule.onNodeWithTag("start_button").assertIsEnabled()
        composeTestRule.onNodeWithTag("stop_button").assertIsNotEnabled()
        composeTestRule.onNodeWithTag("reset_button").assertIsNotEnabled()

        composeTestRule.onNodeWithTag("start_button").performClick()
        now = 2_500L
        viewModel.stepTimerForTest()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("start_button").assertIsNotEnabled()
        composeTestRule.onNodeWithTag("stop_button").assertIsEnabled()
        composeTestRule.onNodeWithTag("reset_button").assertIsEnabled()
        composeTestRule.onNodeWithTag("timer_main_digits").assertTextEquals("00:02")

        composeTestRule.onNodeWithTag("stop_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("start_button").assertIsEnabled()
        composeTestRule.onNodeWithTag("stop_button").assertIsNotEnabled()

        composeTestRule.onNodeWithTag("reset_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("timer_main_digits").assertTextEquals("00:00")
        composeTestRule.onNodeWithTag("reset_button").assertIsNotEnabled()

        // Switch to countdown and pick 1m preset
        composeTestRule.onNodeWithTag("mode_countdown_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("preset_1m").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("timer_main_digits", useUnmergedTree = true).assertTextEquals("01:00")
    }
}
