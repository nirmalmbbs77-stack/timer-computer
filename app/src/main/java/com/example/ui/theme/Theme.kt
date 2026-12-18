package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = SolarAmberDark,
    onPrimary = OnSolarAmberDark,
    primaryContainer = SolarAmberContainerDark,
    onPrimaryContainer = OnSolarAmberContainerDark,
    secondary = CrimsonStopDark,
    onSecondary = OnCrimsonStopDark,
    secondaryContainer = CrimsonStopContainerDark,
    onSecondaryContainer = OnCrimsonStopContainerDark,
    tertiary = MintAccentDark,
    onTertiary = OnMintAccentDark,
    tertiaryContainer = MintContainerDark,
    onTertiaryContainer = OnMintContainerDark,
    background = MidnightBg,
    onBackground = IvoryText,
    surface = SlateSurface,
    onSurface = IvoryText,
    surfaceVariant = SlateSurfaceHigh,
    onSurfaceVariant = SlateTextMuted,
    outline = SlateOutline,
)

private val LightColorScheme = lightColorScheme(
    primary = SolarAmberLight,
    onPrimary = OnSolarAmberLight,
    primaryContainer = SolarAmberContainerLight,
    onPrimaryContainer = OnSolarAmberContainerLight,
    secondary = CrimsonStopLight,
    onSecondary = OnCrimsonStopLight,
    secondaryContainer = CrimsonStopContainerLight,
    onSecondaryContainer = OnCrimsonStopContainerLight,
    tertiary = TealAccentLight,
    onTertiary = OnTealAccentLight,
    tertiaryContainer = TealContainerLight,
    onTertiaryContainer = OnTealContainerLight,
    background = AlabasterBg,
    onBackground = InkText,
    surface = PaperSurface,
    onSurface = InkText,
    surfaceVariant = PaperSurfaceHigh,
    onSurfaceVariant = InkTextMuted,
    outline = PaperOutline,
)

val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

@Composable
fun PulseTimerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content,
    )
}
