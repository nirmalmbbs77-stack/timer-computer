package com.example.timer

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.TimerCentisStyle
import com.example.ui.theme.TimerDigitStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ModeSegmentedSelector(
    selectedMode: TimerMode,
    onModeSelected: (TimerMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ModeSegmentPill(
                label = stringResource(R.string.mode_stopwatch),
                selected = selectedMode == TimerMode.STOPWATCH,
                onClick = { onModeSelected(TimerMode.STOPWATCH) },
                modifier = Modifier.testTag("mode_stopwatch_button"),
            )
            ModeSegmentPill(
                label = stringResource(R.string.mode_countdown),
                selected = selectedMode == TimerMode.COUNTDOWN,
                onClick = { onModeSelected(TimerMode.COUNTDOWN) },
                modifier = Modifier.testTag("mode_countdown_button"),
            )
        }
    }
}

@Composable
private fun ModeSegmentPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            Color.Transparent
        },
        animationSpec = tween(220),
        label = "mode_pill_bg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(220),
        label = "mode_pill_fg",
    )

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(bgColor)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
fun PrecisionTimerDial(
    formattedTime: FormattedTime,
    progress: Float,
    status: TimerStatus,
    mode: TimerMode,
    onDialClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val accentColor by animateColorAsState(
        targetValue = when (status) {
            TimerStatus.RUNNING -> MaterialTheme.colorScheme.primary
            TimerStatus.PAUSED -> MaterialTheme.colorScheme.tertiary
            TimerStatus.FINISHED -> MaterialTheme.colorScheme.secondary
            TimerStatus.IDLE -> MaterialTheme.colorScheme.outline
        },
        animationSpec = tween(280),
        label = "dial_accent_color",
    )

    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val tickInactiveColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    val innerSurfaceColor = MaterialTheme.colorScheme.surface

    val infiniteTransition = rememberInfiniteTransition(label = "pulse_transition")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_alpha",
    )

    val dialDescription = "${formattedTime.mainDigits}${formattedTime.centiseconds}"

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        val dialDiameter = min(maxWidth, maxHeight).coerceIn(220.dp, 340.dp)
        val digitSize = when {
            formattedTime.hasHours && dialDiameter < 260.dp -> 34.sp
            formattedTime.hasHours -> 40.sp
            dialDiameter < 260.dp -> 44.sp
            else -> 54.sp
        }
        val centisSize = when {
            dialDiameter < 260.dp -> 20.sp
            else -> 24.sp
        }

        val clickableModifier = if (onDialClick != null) {
            Modifier
                .clip(CircleShape)
                .clickable(onClick = onDialClick)
        } else {
            Modifier
        }

        Box(
            modifier = Modifier
                .size(dialDiameter)
                .then(clickableModifier)
                .semantics { contentDescription = dialDescription },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 10.dp.toPx()
                val tickOuterRadius = size.minDimension / 2f - 6.dp.toPx()
                val ringRadius = size.minDimension / 2f - 26.dp.toPx()
                val center = Offset(size.width / 2f, size.height / 2f)

                // Subtle inner radial surface depth
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            innerSurfaceColor,
                            innerSurfaceColor.copy(alpha = 0.86f),
                        ),
                        center = center,
                        radius = ringRadius,
                    ),
                    radius = ringRadius - strokeWidth * 0.6f,
                    center = center,
                )

                // 60 radial precision tick marks
                val totalTicks = 60
                for (i in 0 until totalTicks) {
                    val angleDeg = -90f + (i * 360f / totalTicks)
                    val angleRad = (angleDeg * PI / 180.0).toFloat()
                    val isMajor = i % 5 == 0
                    val tickLength = if (isMajor) 10.dp.toPx() else 5.dp.toPx()
                    val tickStroke = if (isMajor) 2.2.dp.toPx() else 1.3.dp.toPx()

                    val start = Offset(
                        x = center.x + (tickOuterRadius - tickLength) * cos(angleRad),
                        y = center.y + (tickOuterRadius - tickLength) * sin(angleRad),
                    )
                    val end = Offset(
                        x = center.x + tickOuterRadius * cos(angleRad),
                        y = center.y + tickOuterRadius * sin(angleRad),
                    )

                    val tickFraction = i.toFloat() / totalTicks.toFloat()
                    val isLit = when (status) {
                        TimerStatus.IDLE -> false
                        TimerStatus.FINISHED -> true
                        else -> tickFraction <= progress
                    }
                    drawLine(
                        color = if (isLit) accentColor else tickInactiveColor,
                        start = start,
                        end = end,
                        strokeWidth = tickStroke,
                        cap = StrokeCap.Round,
                    )
                }

                // Track ring
                val arcTopLeft = Offset(center.x - ringRadius, center.y - ringRadius)
                val arcSize = Size(ringRadius * 2f, ringRadius * 2f)
                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )

                // Active arc sweep
                val sweep = when {
                    status == TimerStatus.FINISHED -> 360f
                    mode == TimerMode.COUNTDOWN && status == TimerStatus.IDLE -> 360f
                    else -> 360f * progress
                }
                if (sweep > 0.5f) {
                    val glowAlpha = if (status == TimerStatus.RUNNING) pulseAlpha * 0.28f else 0.16f
                    drawArc(
                        color = accentColor.copy(alpha = glowAlpha),
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth + 8.dp.toPx(), cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = accentColor,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )

                    // Leading indicator dot on the ring
                    val endAngleRad = ((-90f + sweep) * PI / 180.0).toFloat()
                    val dotPos = Offset(
                        x = center.x + ringRadius * cos(endAngleRad),
                        y = center.y + ringRadius * sin(endAngleRad),
                    )
                    drawCircle(
                        color = innerSurfaceColor,
                        radius = 4.dp.toPx(),
                        center = dotPos,
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 32.dp),
            ) {
                StatusIndicatorPill(
                    status = status,
                    accentColor = accentColor,
                    pulseAlpha = if (status == TimerStatus.RUNNING || status == TimerStatus.FINISHED) {
                        pulseAlpha
                    } else {
                        1f
                    },
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = formattedTime.mainDigits,
                        style = TimerDigitStyle.copy(fontSize = digitSize),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.testTag("timer_main_digits"),
                    )
                    Text(
                        text = formattedTime.centiseconds,
                        style = TimerCentisStyle.copy(fontSize = centisSize),
                        color = if (status == TimerStatus.RUNNING) {
                            accentColor
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .padding(bottom = 5.dp, start = 2.dp)
                            .testTag("timer_centis_digits"),
                    )
                }
                if (onDialClick != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.tap_to_edit_duration),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusIndicatorPill(
    status: TimerStatus,
    accentColor: Color,
    pulseAlpha: Float,
) {
    val label = when (status) {
        TimerStatus.IDLE -> stringResource(R.string.status_ready)
        TimerStatus.RUNNING -> stringResource(R.string.status_running)
        TimerStatus.PAUSED -> stringResource(R.string.status_paused)
        TimerStatus.FINISHED -> stringResource(R.string.status_finished)
    }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(accentColor.copy(alpha = 0.14f))
            .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .testTag("timer_status_badge"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = pulseAlpha)),
        )
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = if (status == TimerStatus.IDLE) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                accentColor
            },
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
fun TimerControlBar(
    canStart: Boolean,
    canStop: Boolean,
    canReset: Boolean,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Start button
        Button(
            onClick = onStart,
            enabled = canStart,
            shape = RoundedCornerShape(20.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
            ),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 56.dp)
                .testTag("start_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.action_start),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                softWrap = false,
            )
        }

        // Stop button
        Button(
            onClick = onStop,
            enabled = canStop,
            shape = RoundedCornerShape(20.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
                disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
            ),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 56.dp)
                .testTag("stop_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Stop,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.action_stop),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                softWrap = false,
            )
        }

        // Reset button
        OutlinedButton(
            onClick = onReset,
            enabled = canReset,
            shape = RoundedCornerShape(20.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 14.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
            ),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 56.dp)
                .testTag("reset_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.RestartAlt,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.action_reset),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
fun CustomDurationDialog(
    initialDurationMillis: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit,
) {
    val initialTotalSeconds = (initialDurationMillis / 1000L).coerceAtLeast(0L)
    var minutesInput by remember { mutableStateOf((initialTotalSeconds / 60L).toString()) }
    var secondsInput by remember { mutableStateOf((initialTotalSeconds % 60L).toString().padStart(2, '0')) }

    val parsedMinutes = minutesInput.toLongOrNull()?.coerceIn(0L, 999L) ?: 0L
    val parsedSeconds = secondsInput.toLongOrNull()?.coerceIn(0L, 59L) ?: 0L
    val totalMillis = (parsedMinutes * 60L + parsedSeconds) * 1000L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.custom_dialog_title),
                style = MaterialTheme.typography.titleMedium,
            )
        },
        text = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = minutesInput,
                    onValueChange = { input ->
                        if (input.length <= 3 && input.all { it.isDigit() }) {
                            minutesInput = input
                        }
                    },
                    label = { Text(stringResource(R.string.custom_minutes_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("custom_minutes_input"),
                )
                OutlinedTextField(
                    value = secondsInput,
                    onValueChange = { input ->
                        if (input.length <= 2 && input.all { it.isDigit() }) {
                            secondsInput = input
                        }
                    },
                    label = { Text(stringResource(R.string.custom_seconds_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("custom_seconds_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(totalMillis) },
                enabled = totalMillis > 0L,
                modifier = Modifier.testTag("custom_duration_confirm"),
            ) {
                Text(stringResource(R.string.dialog_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.dialog_cancel))
            }
        },
    )
}
