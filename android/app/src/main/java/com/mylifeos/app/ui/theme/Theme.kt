package com.mylifeos.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColors = lightColorScheme(
    primary = DeepSage,
    onPrimary = PureWhite,
    primaryContainer = SoftSage,
    onPrimaryContainer = DarkText,
    secondary = Teal,
    onSecondary = PureWhite,
    background = WarmMist,
    onBackground = DarkText,
    surface = PureWhite,
    onSurface = DarkText,
    surfaceVariant = SubtleLight,
    onSurfaceVariant = MutedText,
    outline = HairlineLight
)

private val DarkColors = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkSoftSage,
    onPrimaryContainer = DarkTextPrimary,
    secondary = Teal,
    onSecondary = PureWhite,
    background = DarkCanvas,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSubtle,
    onSurfaceVariant = DarkTextMuted,
    outline = DarkHairline
)

@Composable
fun MyLifeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
