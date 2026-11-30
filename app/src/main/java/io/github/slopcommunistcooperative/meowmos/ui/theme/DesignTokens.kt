package io.github.slopcommunistcooperative.meowmos.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
@Immutable
data class KubusExtendedColors(
    val wayfindingContainer: Color,
    val onWayfindingContainer: Color,
    val beaconContainer: Color,
    val onBeaconContainer: Color,
    val cardSurface: Color,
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
        colorScheme.surfaceContainerLow
    } else {
        colorScheme.surfaceContainerLowest
    }
    return KubusExtendedColors(
        wayfindingContainer = colorScheme.tertiaryContainer,
        onWayfindingContainer = colorScheme.onTertiaryContainer,
        beaconContainer = colorScheme.inverseSurface,
        onBeaconContainer = colorScheme.inverseOnSurface,
        cardSurface = cardSurface,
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
