package com.postcraft.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColors = darkColorScheme(
    primary = AccentWarm,
    onPrimary = OnDarkPrimary,
    secondary = AccentSecondary,
    background = StudioDarkBg,
    onBackground = Color(0xFFF3F3F5),
    surface = StudioDarkSurface,
    onSurface = Color(0xFFF3F3F5),
    surfaceContainerHigh = StudioDarkSurfaceHigh,
    surfaceVariant = StudioDarkSurfaceHigh,
    onSurfaceVariant = Color(0xFFB3B3BE),
    outline = OutlineSubtleDark
)

private val LightColors = lightColorScheme(
    primary = AccentWarmDark,
    onPrimary = OnLightPrimary,
    secondary = AccentSecondary,
    background = StudioLightBg,
    onBackground = Color(0xFF18181D),
    surface = StudioLightSurface,
    onSurface = Color(0xFF18181D),
    surfaceContainerHigh = StudioLightSurfaceHigh,
    surfaceVariant = StudioLightSurfaceHigh,
    onSurfaceVariant = Color(0xFF5A5A66),
    outline = OutlineSubtleLight
)

@Composable
fun PostCraftTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colorScheme,
        typography = PostCraftTypography,
        content = content
    )
}
