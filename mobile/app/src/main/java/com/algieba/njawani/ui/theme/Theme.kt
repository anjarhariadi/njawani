package com.algieba.njawani.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Light brand scheme only: the original app had no dark design, and dynamic color would hide the brand.
private val ColorScheme = lightColorScheme(
    primary = Orange,
    onPrimary = Color.White,
    primaryContainer = OrangeContainer,
    onPrimaryContainer = OnOrangeContainer,
    secondary = Dark,
    onSecondary = Color.White,
    secondaryContainer = OrangeContainer, // nav bar indicator etc.
    onSecondaryContainer = OnOrangeContainer,
    background = Background,
    onBackground = Dark,
    surface = Background,
    onSurface = Dark,
    onSurfaceVariant = SemiDark,
    surfaceContainerLowest = SurfaceContainerLowest,
    surfaceContainerLow = SurfaceContainerLow,
    surfaceContainer = SurfaceContainer,
    surfaceContainerHigh = SurfaceContainerHigh,
    surfaceContainerHighest = SurfaceContainerHighest,
    error = Red,
    onError = Color.White,
)

@Composable
fun NjawaniTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ColorScheme,
        typography = Typography,
        content = content,
    )
}
