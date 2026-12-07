package com.iccardwallet.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val OneUiDarkColorScheme = darkColorScheme(
    primary = OneUiBlueDark,
    onPrimary = OneUiOnBlueDark,
    primaryContainer = OneUiBlueContainerDark,
    onPrimaryContainer = OneUiOnBlueContainerDark,
    secondary = OneUiBlueDark,
    onSecondary = OneUiOnBlueDark,
    secondaryContainer = OneUiSurfaceSubtleDark,
    onSecondaryContainer = OneUiTextPrimaryDark,
    tertiary = PositiveDeltaDark,
    background = OneUiCanvasDark,
    onBackground = OneUiTextPrimaryDark,
    surface = OneUiCanvasDark,
    onSurface = OneUiTextPrimaryDark,
    onSurfaceVariant = OneUiTextSecondaryDark,
    surfaceContainerLowest = OneUiBlockDark,
    surfaceContainerLow = OneUiBlockDark,
    surfaceContainer = OneUiSurfaceSubtleDark,
    surfaceContainerHigh = OneUiSurfaceElevatedDark,
    surfaceContainerHighest = OneUiSurfaceElevatedDark,
    outlineVariant = OneUiDividerDark,
    error = OneUiRedDark,
)

private val OneUiLightColorScheme = lightColorScheme(
    primary = OneUiBlueLight,
    onPrimary = OneUiOnBlueLight,
    primaryContainer = OneUiBlueContainerLight,
    onPrimaryContainer = OneUiOnBlueContainerLight,
    secondary = OneUiBlueLight,
    onSecondary = OneUiOnBlueLight,
    secondaryContainer = OneUiSurfaceSubtleLight,
    onSecondaryContainer = OneUiTextPrimaryLight,
    tertiary = PositiveDeltaLight,
    background = OneUiCanvasLight,
    onBackground = OneUiTextPrimaryLight,
    surface = OneUiCanvasLight,
    onSurface = OneUiTextPrimaryLight,
    onSurfaceVariant = OneUiTextSecondaryLight,
    surfaceContainerLowest = OneUiBlockLight,
    surfaceContainerLow = OneUiBlockLight,
    surfaceContainer = OneUiSurfaceSubtleLight,
    surfaceContainerHigh = OneUiSurfaceElevatedLight,
    surfaceContainerHighest = OneUiSurfaceElevatedLight,
    outlineVariant = OneUiDividerLight,
    error = OneUiRedLight,
)

@Composable
fun ICCardWalletTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) OneUiDarkColorScheme else OneUiLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content,
    )
}
