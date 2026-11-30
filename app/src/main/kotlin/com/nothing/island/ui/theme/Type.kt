package com.nothing.island.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Typography tokens extracted from Stitch "Monolith Matrix" design system:
 * - Display / Headlines: Dot-matrix / Monospace aesthetic (DotGothic16 proportions)
 * - Body: Clean Sans-Serif (Inter proportions)
 * - Technical Labels: Tabular Monospace (JetBrains Mono proportions)
 */
val DotMatrixFontFamily = FontFamily.Monospace
val BodyFontFamily = FontFamily.SansSerif
val MonoFontFamily = FontFamily.Monospace

data class NothingTypography(
    val displayLgMobile: TextStyle = TextStyle(
        fontFamily = DotMatrixFontFamily,
        fontSize = 32.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 36.sp,
        letterSpacing = 0.64.sp,
    ),
    val headlineLg: TextStyle = TextStyle(
        fontFamily = DotMatrixFontFamily,
        fontSize = 28.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 34.sp,
        letterSpacing = 0.56.sp,
    ),
    val headlineMd: TextStyle = TextStyle(
        fontFamily = DotMatrixFontFamily,
        fontSize = 22.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 28.sp,
        letterSpacing = 0.44.sp,
    ),
    val headlineSm: TextStyle = TextStyle(
        fontFamily = DotMatrixFontFamily,
        fontSize = 18.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 24.sp,
        letterSpacing = 0.54.sp,
    ),
    val bodyLg: TextStyle = TextStyle(
        fontFamily = BodyFontFamily,
        fontSize = 16.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 24.sp,
        letterSpacing = 0.sp,
    ),
    val bodyMd: TextStyle = TextStyle(
        fontFamily = BodyFontFamily,
        fontSize = 14.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 20.sp,
        letterSpacing = 0.sp,
    ),
    val bodySm: TextStyle = TextStyle(
        fontFamily = BodyFontFamily,
        fontSize = 12.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 18.sp,
        letterSpacing = 0.12.sp,
    ),
    val labelLg: TextStyle = TextStyle(
        fontFamily = MonoFontFamily,
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 20.sp,
        letterSpacing = 0.56.sp,
    ),
    val labelMd: TextStyle = TextStyle(
        fontFamily = MonoFontFamily,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 16.sp,
        letterSpacing = 0.60.sp,
    ),
    val labelSm: TextStyle = TextStyle(
        fontFamily = MonoFontFamily,
        fontSize = 10.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 14.sp,
        letterSpacing = 0.60.sp,
    ),
)

val NothingType = NothingTypography()

val LocalNothingTypography = staticCompositionLocalOf { NothingType }
