package io.github.slopcommunistcooperative.meowmos.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import io.github.slopcommunistcooperative.meowmos.R

private val SchibstedGrotesk = FontFamily(
    listOf(400, 500, 600, 700, 800).flatMap { weight ->
        val fontWeight = FontWeight(weight)
        val settings = FontVariation.Settings(FontVariation.weight(weight))
        listOf(
            Font(R.font.schibsted_grotesk, weight = fontWeight, variationSettings = settings),
            Font(
                R.font.schibsted_grotesk_italic,
                weight = fontWeight,
                style = FontStyle.Italic,
                variationSettings = settings,
            ),
        )
    },
)

internal val KubusMono = FontFamily(
    listOf(400, 500, 600, 700).map { weight ->
        Font(
            R.font.source_code_pro,
            weight = FontWeight(weight),
            variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
        )
    },
)

private fun type(size: Int, height: Int, weight: Int, tracking: Double = 0.0) = TextStyle(
    fontFamily = SchibstedGrotesk,
    fontWeight = FontWeight(weight),
    fontSize = size.sp,
    lineHeight = height.sp,
    letterSpacing = tracking.sp,
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal val KubusTypography = Typography(
    displayLarge = type(40, 44, 800, -1.0),
    displayMedium = type(34, 40, 800, -0.75),
    displaySmall = type(30, 34, 800, -0.75),
    headlineLarge = type(34, 40, 700, -0.5),
    headlineMedium = type(24, 30, 700, -0.25),
    headlineSmall = type(20, 26, 700, -0.2),
    titleLarge = type(20, 26, 700, -0.2),
    titleMedium = type(16, 22, 700),
    titleSmall = type(14, 20, 700),
    bodyLarge = type(16, 24, 400),
    bodyMedium = type(14, 20, 400),
    bodySmall = type(12, 16, 400),
    labelLarge = type(14, 18, 700, 0.25),
    labelMedium = type(12, 16, 600, 0.25),
    labelSmall = type(12, 16, 600, 0.5).copy(fontFamily = KubusMono),
    displayLargeEmphasized = type(40, 44, 800, -1.0),
    displayMediumEmphasized = type(34, 40, 800, -0.75),
    displaySmallEmphasized = type(30, 34, 800, -0.75),
    headlineLargeEmphasized = type(34, 40, 800, -0.5),
    headlineMediumEmphasized = type(24, 30, 800, -0.25),
    headlineSmallEmphasized = type(20, 26, 800, -0.2),
    titleLargeEmphasized = type(20, 26, 800, -0.2),
    titleMediumEmphasized = type(16, 22, 800),
    titleSmallEmphasized = type(14, 20, 800),
    bodyLargeEmphasized = type(16, 24, 600),
    bodyMediumEmphasized = type(14, 20, 600),
    bodySmallEmphasized = type(12, 16, 600),
    labelLargeEmphasized = type(14, 18, 800, 0.25),
    labelMediumEmphasized = type(12, 16, 700, 0.25),
    labelSmallEmphasized = type(12, 16, 700, 0.5).copy(fontFamily = KubusMono),
)
