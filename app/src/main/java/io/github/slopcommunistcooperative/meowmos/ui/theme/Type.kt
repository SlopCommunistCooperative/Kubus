package io.github.slopcommunistcooperative.meowmos.ui.theme

import android.content.Context
import android.graphics.Typeface
import android.graphics.fonts.Font.Builder
import android.graphics.fonts.FontFamily as AndroidFontFamily
import android.icu.util.ULocale
import androidx.annotation.FontRes
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.AndroidFont
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontLoadingStrategy
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import io.github.slopcommunistcooperative.meowmos.R
import java.util.Locale

internal fun kubusTypography(locale: Locale): Typography = when {
    locale.language == "ja" -> SarasaRegion.Japanese
    locale.language == "zh" && ULocale.addLikelySubtags(ULocale.forLocale(locale)).script == "Hant" ->
        SarasaRegion.TraditionalChinese
    else -> SarasaRegion.SimplifiedChinese
}.typography

private enum class SarasaRegion(val ttcIndex: Int) {
    SimplifiedChinese(0),
    TraditionalChinese(1),
    Japanese(2);

    val typography by lazy {
        createTypography(
            FontFamily(
                SarasaFont(R.font.sarasa_mono_regular, ttcIndex, FontWeight.Normal),
                SarasaFont(R.font.sarasa_mono_bold, ttcIndex, FontWeight.Bold),
            )
        )
    }
}

private data class SarasaFont(
    @FontRes val resource: Int,
    val ttcIndex: Int,
    override val weight: FontWeight,
) : AndroidFont(FontLoadingStrategy.Blocking, Loader, FontVariation.Settings()) {
    override val style = FontStyle.Normal

    private object Loader : TypefaceLoader {
        override fun loadBlocking(context: Context, font: AndroidFont): Typeface {
            font as SarasaFont
            val face = Builder(context.resources, font.resource).setTtcIndex(font.ttcIndex).build()
            return Typeface.CustomFallbackBuilder(AndroidFontFamily.Builder(face).build())
                .setStyle(face.style)
                .setSystemFallback("sans-serif")
                .build()
        }

        override suspend fun awaitLoad(context: Context, font: AndroidFont): Typeface =
            loadBlocking(context, font)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun createTypography(family: FontFamily): Typography {
    fun type(size: Int, height: Int, weight: Int, tracking: Double = 0.0) = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight(weight),
        fontSize = size.sp,
        lineHeight = height.sp,
        letterSpacing = tracking.sp,
    )
    return Typography(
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
        labelSmall = type(12, 16, 600, 0.5),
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
        labelSmallEmphasized = type(12, 16, 700, 0.5),
    )
}
