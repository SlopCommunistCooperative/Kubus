package io.github.slopcommunistcooperative.meowmos.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

internal val KubusCobalt = Color(0xFF0047FF)
private val Lime = Color(0xFFB8FD4B)
private val Ink = Color(0xFF141414)
internal val KubusCodeSurface = Ink
private val Canvas = Color(0xFFEAEAEA)
private val Paper = Color(0xFFF2F2F2)
private val Grey = Color(0xFFE2E2E2)
private val DarkCanvas = Color(0xFF121212)
private val PaleCobalt = Color(0xFF95A6FD)
private val DeepCobalt = Color(0xFF001A66)

internal val LightColorScheme = lightColorScheme(
    primary = KubusCobalt,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E0FF),
    onPrimaryContainer = DeepCobalt,
    secondary = Ink,
    onSecondary = Color.White,
    secondaryContainer = Grey,
    onSecondaryContainer = Ink,
    tertiary = Lime,
    onTertiary = Ink,
    tertiaryContainer = Lime,
    onTertiaryContainer = Ink,
    background = Canvas,
    onBackground = Ink,
    surface = Canvas,
    onSurface = Ink,
    surfaceVariant = Grey,
    onSurfaceVariant = Color(0xFF525252),
    surfaceTint = Color.Transparent,
    surfaceDim = Color(0xFFD6D6D6),
    surfaceBright = Color.White,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Paper,
    surfaceContainer = Grey,
    surfaceContainerHigh = Color(0xFFD6D6D6),
    surfaceContainerHighest = Color(0xFFC8C8C8),
    outline = Color(0xFF737373),
    outlineVariant = Color(0xFFD4D4D4),
    inverseSurface = Ink,
    inverseOnSurface = Paper,
    inversePrimary = PaleCobalt,
)

internal val DarkColorScheme = darkColorScheme(
    primary = PaleCobalt,
    onPrimary = DeepCobalt,
    primaryContainer = Color(0xFF0035BD),
    onPrimaryContainer = Color.White,
    secondary = Grey,
    onSecondary = Ink,
    secondaryContainer = Color(0xFF2A2A2A),
    onSecondaryContainer = Paper,
    tertiary = Lime,
    onTertiary = Ink,
    tertiaryContainer = Lime,
    onTertiaryContainer = Ink,
    background = DarkCanvas,
    onBackground = Paper,
    surface = DarkCanvas,
    onSurface = Paper,
    surfaceVariant = Color(0xFF2C2C2C),
    onSurfaceVariant = Color(0xFFA3A3A3),
    surfaceTint = Color.Transparent,
    surfaceDim = DarkCanvas,
    surfaceBright = Color(0xFF2C2C2C),
    surfaceContainerLowest = Color(0xFF0A0A0A),
    surfaceContainerLow = Color(0xFF1A1A1A),
    surfaceContainer = Color(0xFF222222),
    surfaceContainerHigh = Color(0xFF2C2C2C),
    surfaceContainerHighest = Color(0xFF363636),
    outline = Color(0xFF737373),
    outlineVariant = Color(0xFF3A3A3A),
    inverseSurface = Paper,
    inverseOnSurface = Ink,
    inversePrimary = KubusCobalt,
)
