package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val VoleyDarkColorScheme = darkColorScheme(
    primary = CourtSky,
    onPrimary = OnCourtSky,
    primaryContainer = CourtSkyContainer,
    onPrimaryContainer = OnCourtSkyContainer,
    secondary = CourtGreen,
    onSecondary = OnCourtGreen,
    secondaryContainer = CourtGreenDark,
    onSecondaryContainer = OnCourtGreenContainer,
    tertiary = CourtRoyalBlue,
    onTertiary = IceWhite,
    tertiaryContainer = NavySurfaceContainerHigh,
    onTertiaryContainer = OnCourtSkyContainer,
    background = NavyBackground,
    onBackground = IceWhite,
    surface = NavySurface,
    onSurface = IceWhite,
    surfaceVariant = NavySurfaceContainer,
    onSurfaceVariant = SlateText,
    surfaceContainerLowest = NavyBackground,
    surfaceContainerLow = NavySurface,
    surfaceContainer = NavySurfaceContainer,
    surfaceContainerHigh = NavySurfaceContainerHigh,
    surfaceContainerHighest = NavySurfaceContainerHighest,
    outline = NavyOutline,
    outlineVariant = NavyOutlineVariant,
    error = CourtAlertRed,
    onError = OnCourtSky
)

val VoleyShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun VoleyPlanTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = VoleyDarkColorScheme,
        typography = VoleyTypography,
        shapes = VoleyShapes,
        content = content
    )
}
