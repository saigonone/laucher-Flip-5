package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val FlipCoverDarkColorScheme = darkColorScheme(
    primary = IceMint,
    onPrimary = AmoledBlack,
    primaryContainer = DeepTealSurface,
    onPrimaryContainer = IceMint,
    secondary = AccentMessages,
    onSecondary = AmoledBlack,
    tertiary = AccentChrome,
    onTertiary = AmoledBlack,
    background = AmoledBlack,
    onBackground = TextPrimary,
    surface = ObsidianBase,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerHigh = ObsidianCardElevated,
    outline = HairlineBorder,
    error = AccentBatteryLow,
)

@Composable
fun FlipCoverTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = FlipCoverDarkColorScheme,
        typography = FlipCoverTypography,
        content = content,
    )
}
