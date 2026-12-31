package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SecretCinemaDarkColorScheme = darkColorScheme(
    primary = CinemaGold,
    onPrimary = CinemaObsidian,
    primaryContainer = CinemaGoldTint,
    onPrimaryContainer = CinemaBrightGold,
    secondary = CinemaBrightGold,
    onSecondary = CinemaObsidian,
    secondaryContainer = CinemaCharcoalElevated,
    onSecondaryContainer = CinemaWhite,
    tertiary = CinemaDeepGold,
    onTertiary = CinemaObsidian,
    background = CinemaObsidian,
    onBackground = CinemaWhite,
    surface = CinemaObsidian,
    onSurface = CinemaWhite,
    surfaceVariant = CinemaCharcoal,
    onSurfaceVariant = CinemaSecondaryText,
    surfaceContainerLowest = CinemaObsidian,
    surfaceContainerLow = ColorTokens.SurfaceLow,
    surfaceContainer = CinemaCharcoal,
    surfaceContainerHigh = CinemaCharcoalElevated,
    surfaceContainerHighest = ColorTokens.SurfaceHighest,
    outline = CinemaCardBorder,
    outlineVariant = ColorTokens.OutlineVariant,
    error = CinemaError,
    onError = CinemaObsidian,
    errorContainer = CinemaErrorContainer,
    onErrorContainer = CinemaWhite
)

private object ColorTokens {
    val SurfaceLow = androidx.compose.ui.graphics.Color(0xFF0E0E0E)
    val SurfaceHighest = androidx.compose.ui.graphics.Color(0xFF262626)
    val OutlineVariant = androidx.compose.ui.graphics.Color(0xFF222222)
}

val SecretCinemaShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun SecretCinemaTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SecretCinemaDarkColorScheme,
        typography = SecretCinemaTypography,
        shapes = SecretCinemaShapes,
        content = content
    )
}
