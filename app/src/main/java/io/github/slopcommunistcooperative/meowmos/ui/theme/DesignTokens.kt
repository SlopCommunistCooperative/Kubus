package io.github.slopcommunistcooperative.meowmos.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp

internal object KubusSpacing {
    val Xs = 4.dp
    val Sm = 8.dp
    val Md = 12.dp
    val Lg = 16.dp
    val PageInset = Lg
}

@Immutable
data class KubusExtendedColors(
    val wayfindingContainer: Color,
    val onWayfindingContainer: Color,
    val cardSurface: Color,
    val menuSurface: Color,
    val heatmapEmpty: Color,
    val heatmapLevel1: Color,
    val heatmapLevel2: Color,
    val heatmapLevel3: Color,
    val heatmapLevel4: Color,
)

internal fun kubusExtendedColorsFor(
    colorScheme: ColorScheme,
    darkTheme: Boolean,
): KubusExtendedColors {
    val heatmapEmpty = colorScheme.surfaceContainer
    val heatmapPeak = colorScheme.onSurface
    val cardSurface = if (darkTheme) {
        colorScheme.surfaceContainer
    } else {
        lerp(colorScheme.surfaceContainerLowest, colorScheme.surfaceContainerLow, 0.65f)
    }
    val menuSurface = if (darkTheme) {
        colorScheme.surfaceContainerHighest
    } else {
        Color.White
    }
    return KubusExtendedColors(
        wayfindingContainer = colorScheme.tertiaryContainer,
        onWayfindingContainer = colorScheme.onTertiaryContainer,
        cardSurface = cardSurface,
        menuSurface = menuSurface,
        heatmapEmpty = heatmapEmpty,
        heatmapLevel1 = lerp(heatmapEmpty, heatmapPeak, 0.22f),
        heatmapLevel2 = lerp(heatmapEmpty, heatmapPeak, 0.44f),
        heatmapLevel3 = lerp(heatmapEmpty, heatmapPeak, 0.7f),
        heatmapLevel4 = heatmapPeak,
    )
}

val LocalKubusColors = staticCompositionLocalOf {
    kubusExtendedColorsFor(
        colorScheme = LightColorScheme,
        darkTheme = false,
    )
}
