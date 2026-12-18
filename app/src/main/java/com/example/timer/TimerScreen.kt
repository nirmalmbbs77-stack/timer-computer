package com.example.timer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.R

@Composable
fun TimerScreen(
    uiState: TimerUiState,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onReset: () -> Unit,
    onSelectMode: (TimerMode) -> Unit,
    onSelectPreset: (Long) -> Unit,
    onOpenCustomDialog: () -> Unit,
    onDismissCustomDialog: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val formattedTime = formatTimerMillis(uiState.displayMillis)

    val ambientGlowColor = animateColorAsState(
        targetValue = when (uiState.status) {
            TimerStatus.RUNNING -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
            TimerStatus.PAUSED -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f)
            TimerStatus.FINISHED -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)
            TimerStatus.IDLE -> MaterialTheme.colorScheme.primary.copy(alpha = 0.05f)
        },
        animationSpec = tween(320),
        label = "ambient_glow",
    ).value

    val bgColor = MaterialTheme.colorScheme.background

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = bgColor,
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(ambientGlowColor, bgColor),
                            center = Offset(size.width * 0.5f, size.height * 0.4f),
                            radius = size.maxDimension * 0.68f,
                        ),
                    )
                }
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            val isWideLandscape = maxWidth >= 600.dp && maxWidth > maxHeight
            val canTapDialToEdit = uiState.mode == TimerMode.COUNTDOWN &&
                uiState.status != TimerStatus.RUNNING

            val wrappedStart = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onStart()
            }
            val wrappedStop = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onStop()
            }
            val wrappedReset = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onReset()
            }

            if (isWideLandscape) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 880.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    TimerHeader(
                        selectedMode = uiState.mode,
                        onSelectMode = onSelectMode,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(32.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PrecisionTimerDial(
                            formattedTime = formattedTime,
                            progress = uiState.dialProgress,
                            status = uiState.status,
                            mode = uiState.mode,
                            onDialClick = if (canTapDialToEdit) onOpenCustomDialog else null,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize(),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            AnimatedVisibility(
                                visible = uiState.mode == TimerMode.COUNTDOWN,
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically(),
                            ) {
                                CountdownPresetRow(
                                    selectedMillis = uiState.countdownTotalMillis,
                                    enabled = uiState.status != TimerStatus.RUNNING,
                                    onSelectPreset = onSelectPreset,
                                    onOpenCustom = onOpenCustomDialog,
                                    modifier = Modifier.padding(bottom = 24.dp),
                                )
                            }
                            TimerControlBar(
                                canStart = uiState.canStart,
                                canStop = uiState.canStop,
                                canReset = uiState.canReset,
                                onStart = wrappedStart,
                                onStop = wrappedStop,
                                onReset = wrappedReset,
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 520.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        TimerHeader(
                            selectedMode = uiState.mode,
                            onSelectMode = onSelectMode,
                        )
                    }

                    PrecisionTimerDial(
                        formattedTime = formattedTime,
                        progress = uiState.dialProgress,
                        status = uiState.status,
                        mode = uiState.mode,
                        onDialClick = if (canTapDialToEdit) onOpenCustomDialog else null,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        AnimatedVisibility(
                            visible = uiState.mode == TimerMode.COUNTDOWN,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically(),
                        ) {
                            CountdownPresetRow(
                                selectedMillis = uiState.countdownTotalMillis,
                                enabled = uiState.status != TimerStatus.RUNNING,
                                onSelectPreset = onSelectPreset,
                                onOpenCustom = onOpenCustomDialog,
                                modifier = Modifier.padding(bottom = 18.dp),
                            )
                        }
                        TimerControlBar(
                            canStart = uiState.canStart,
                            canStop = uiState.canStop,
                            canReset = uiState.canReset,
                            onStart = wrappedStart,
                            onStop = wrappedStop,
                            onReset = wrappedReset,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }
    }

    if (uiState.customDialogVisible) {
        CustomDurationDialog(
            initialDurationMillis = uiState.countdownTotalMillis,
            onDismiss = onDismissCustomDialog,
            onConfirm = onSelectPreset,
        )
    }
}

@Composable
private fun TimerHeader(
    selectedMode: TimerMode,
    onSelectMode: (TimerMode) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = stringResource(R.string.cd_app_logo),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        ModeSegmentedSelector(
            selectedMode = selectedMode,
            onModeSelected = onSelectMode,
        )
    }
}

@Composable
private fun CountdownPresetRow(
    selectedMillis: Long,
    enabled: Boolean,
    onSelectPreset: (Long) -> Unit,
    onOpenCustom: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isCustomSelected = selectedMillis !in TimerUiState.PRESET_DURATIONS_MILLIS

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start,
    ) {
        Text(
            text = stringResource(R.string.presets_label).uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(end = 4.dp),
        ) {
            items(TimerUiState.PRESET_DURATIONS_MILLIS) { durationMillis ->
                val minutes = durationMillis / 60_000L
                val isSelected = durationMillis == selectedMillis
                PresetChip(
                    label = "${minutes}m",
                    selected = isSelected,
                    enabled = enabled,
                    onClick = { onSelectPreset(durationMillis) },
                    modifier = Modifier.testTag("preset_${minutes}m"),
                )
            }
            item {
                PresetChip(
                    label = stringResource(R.string.preset_custom),
                    selected = isCustomSelected,
                    enabled = enabled,
                    leadingIcon = Icons.Rounded.Edit,
                    onClick = onOpenCustom,
                    modifier = Modifier.testTag("preset_custom"),
                )
            }
        }
    }
}

@Composable
private fun PresetChip(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    val containerColor = when {
        selected -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surface
    }
    val contentColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
        selected -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    val borderColor = when {
        selected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outline
    }

    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(containerColor)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor,
            maxLines = 1,
            softWrap = false,
        )
    }
}
