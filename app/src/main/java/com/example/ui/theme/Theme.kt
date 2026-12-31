package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LumenDarkColorScheme = darkColorScheme(
    primary = AccentCyan,
    onPrimary = MidnightDeep,
    primaryContainer = AccentDeepGlow,
    onPrimaryContainer = TextPrimary,
    secondary = AccentIndigo,
    onSecondary = TextPrimary,
    secondaryContainer = MidnightElevated,
    onSecondaryContainer = TextPrimary,
    tertiary = SuccessMint,
    onTertiary = MidnightDeep,
    background = MidnightBg,
    onBackground = TextPrimary,
    surface = MidnightSurface,
    onSurface = TextPrimary,
    surfaceVariant = MidnightElevated,
    onSurfaceVariant = TextSecondary,
    outline = GlassBorderBright,
    outlineVariant = GlassBorderSubtle,
    error = MissedCoral,
    onError = MidnightDeep
)

val LumenShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun LumenTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LumenDarkColorScheme,
        typography = LumenTypography,
        shapes = LumenShapes,
        content = content
    )
}
