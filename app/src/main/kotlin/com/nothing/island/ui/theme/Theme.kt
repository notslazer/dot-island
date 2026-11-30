package com.nothing.island.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

private val NothingDarkColorScheme = darkColorScheme(
    primary = NothingWhite,
    onPrimary = NothingBlack,
    secondary = NothingRed,
    onSecondary = NothingWhite,
    secondaryContainer = NothingRedContainer,
    onSecondaryContainer = NothingWhite,
    background = NothingBlack,
    onBackground = NothingOnSurface,
    surface = NothingBlack,
    onSurface = NothingOnSurface,
    surfaceVariant = NothingSurfaceContainerHigh,
    onSurfaceVariant = NothingOnSurfaceVariant,
    outline = NothingOutline,
    outlineVariant = NothingBorder,
    error = NothingRed,
    onError = NothingWhite,
)

private val NothingMaterialTypography = Typography(
    displaySmall = NothingType.displayLgMobile,
    headlineLarge = NothingType.headlineLg,
    headlineMedium = NothingType.headlineMd,
    headlineSmall = NothingType.headlineSm,
    bodyLarge = NothingType.bodyLg,
    bodyMedium = NothingType.bodyMd,
    bodySmall = NothingType.bodySm,
    labelLarge = NothingType.labelLg,
    labelMedium = NothingType.labelMd,
    labelSmall = NothingType.labelSm,
)

@Composable
fun NothingIslandTheme(
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalNothingTypography provides NothingType) {
        MaterialTheme(
            colorScheme = NothingDarkColorScheme,
            typography = NothingMaterialTypography,
            content = content,
        )
    }
}
