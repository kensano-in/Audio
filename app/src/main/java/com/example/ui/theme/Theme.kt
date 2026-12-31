package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val VerlynOledColorScheme = darkColorScheme(
    primary = VerlynEmerald,
    onPrimary = VerlynPillWhiteText,
    primaryContainer = VerlynEmeraldContainer,
    onPrimaryContainer = VerlynOnEmeraldContainer,
    secondary = VerlynTextSecondary,
    onSecondary = VerlynBlack,
    secondaryContainer = VerlynSurfaceHigh,
    onSecondaryContainer = VerlynTextPrimary,
    tertiary = VerlynEmeraldBright,
    onTertiary = VerlynBlack,
    tertiaryContainer = VerlynSuccessContainer,
    onTertiaryContainer = VerlynEmeraldBright,
    background = VerlynBlack,
    onBackground = VerlynTextPrimary,
    surface = VerlynZinc,
    onSurface = VerlynTextPrimary,
    surfaceVariant = VerlynElevated,
    onSurfaceVariant = VerlynTextSecondary,
    surfaceContainerLowest = VerlynBlack,
    surfaceContainerLow = VerlynCharcoal,
    surfaceContainer = VerlynZinc,
    surfaceContainerHigh = VerlynElevated,
    surfaceContainerHighest = VerlynSurfaceHigh,
    outline = VerlynOutline,
    outlineVariant = VerlynOutlineSubtle,
    error = VerlynError,
    onError = VerlynTextPrimary,
    errorContainer = VerlynErrorContainer,
    onErrorContainer = VerlynError,
)

val VerlynShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun VerlynTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = VerlynOledColorScheme,
        typography = VerlynTypography,
        shapes = VerlynShapes,
        content = content,
    )
}
