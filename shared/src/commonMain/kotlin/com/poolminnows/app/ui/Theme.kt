package com.poolminnows.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * "Pool hall at night": deep navy surfaces with a blue cast, a saturated felt
 * green for the table and wins, polished brass for highlights, and a warm coral
 * for losses. Colourful against the dark, without going neon.
 */
object MinnowsColors {
    val Felt = Color(0xFF34D9A5)
    val Brass = Color(0xFFF5BC45)
    val Win = Color(0xFF34D9A5)
    val Loss = Color(0xFFFF7E6B)

    // The swipe card is drawn as a table: felt cloth inside a brass rail.
    val ClothLight = Color(0xFF1F7A5E)
    val ClothDark = Color(0xFF0F4D3C)
    val Rail = Color(0xFFB98A35)
}

private val scheme = darkColorScheme(
    primary = MinnowsColors.Felt,
    onPrimary = Color(0xFF003828),
    primaryContainer = Color(0xFF0F5644),
    onPrimaryContainer = Color(0xFFA9F5D8),
    secondary = MinnowsColors.Brass,
    onSecondary = Color(0xFF3F2C00),
    secondaryContainer = Color(0xFF5F4410),
    onSecondaryContainer = Color(0xFFFFDEA6),
    tertiary = MinnowsColors.Loss,
    onTertiary = Color(0xFF561409),
    error = Color(0xFFFFB4AB),
    background = Color(0xFF0B1824),
    onBackground = Color(0xFFE1EAF0),
    surface = Color(0xFF0B1824),
    onSurface = Color(0xFFE1EAF0),
    surfaceVariant = Color(0xFF233D52),
    onSurfaceVariant = Color(0xFFA6BACA),
    surfaceContainerLowest = Color(0xFF07111A),
    surfaceContainerLow = Color(0xFF10212F),
    surfaceContainer = Color(0xFF152A3B),
    surfaceContainerHigh = Color(0xFF1B3447),
    surfaceContainerHighest = Color(0xFF233D52),
    outline = Color(0xFF4F6A80),
    outlineVariant = Color(0xFF2A4458),
    inverseSurface = Color(0xFFE1EAF0),
    inverseOnSurface = Color(0xFF152A3B),
    inversePrimary = Color(0xFF006B50),
)

@Composable
fun MinnowsTheme(content: @Composable () -> Unit) = MaterialTheme(colorScheme = scheme, content = content)
