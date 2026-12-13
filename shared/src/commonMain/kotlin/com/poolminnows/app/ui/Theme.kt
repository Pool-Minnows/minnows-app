package com.poolminnows.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * "Tournament cloth": deep blue-teal surfaces like a pool table under low light,
 * a soft felt-green accent, and brass for highlights. Muted, but with real hue
 * in every surface so it doesn't read as grey.
 */
object MinnowsColors {
    val Felt = Color(0xFF63D2B0)
    val Brass = Color(0xFFE9B862)
    val Win = Color(0xFF63D2B0)
    val Loss = Color(0xFFEE8B7A)
}

private val scheme = darkColorScheme(
    primary = MinnowsColors.Felt,
    onPrimary = Color(0xFF00382B),
    primaryContainer = Color(0xFF16473D),
    onPrimaryContainer = Color(0xFFB4F2DC),
    secondary = MinnowsColors.Brass,
    onSecondary = Color(0xFF3F2C00),
    secondaryContainer = Color(0xFF4D3B14),
    onSecondaryContainer = Color(0xFFFFDDA4),
    tertiary = MinnowsColors.Loss,
    onTertiary = Color(0xFF4F120A),
    error = Color(0xFFFFB4AB),
    background = Color(0xFF0B171C),
    onBackground = Color(0xFFDDE8E6),
    surface = Color(0xFF0B171C),
    onSurface = Color(0xFFDDE8E6),
    surfaceVariant = Color(0xFF223940),
    onSurfaceVariant = Color(0xFFA3B8B6),
    surfaceContainerLowest = Color(0xFF071116),
    surfaceContainerLow = Color(0xFF0F1F25),
    surfaceContainer = Color(0xFF13252C),
    surfaceContainerHigh = Color(0xFF1A2F36),
    surfaceContainerHighest = Color(0xFF223940),
    outline = Color(0xFF4B6467),
    outlineVariant = Color(0xFF2A4147),
    inverseSurface = Color(0xFFDDE8E6),
    inverseOnSurface = Color(0xFF13252C),
    inversePrimary = Color(0xFF006B55),
)

@Composable
fun MinnowsTheme(content: @Composable () -> Unit) = MaterialTheme(colorScheme = scheme, content = content)
