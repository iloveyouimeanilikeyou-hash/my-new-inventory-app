package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = NeonTeal,
    onPrimary = SlateDark,
    secondary = NeonTealLight,
    onSecondary = SlateDark,
    tertiary = CoralAccent,
    background = SlateDark,
    onBackground = OffWhite,
    surface = SlateSurface,
    onSurface = OffWhite,
    surfaceVariant = SlateBorder,
    onSurfaceVariant = SlateTextMuted
)

private val LightColorScheme = lightColorScheme(
    primary = NeonTeal,
    onPrimary = OffWhite,
    secondary = SlateSurface,
    onSecondary = OffWhite,
    tertiary = CoralAccent,
    background = OffWhite,
    onBackground = SlateDark,
    surface = OffWhite,
    onSurface = SlateDark,
    surfaceVariant = SlateBorder,
    onSurfaceVariant = SlateTextMuted
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
