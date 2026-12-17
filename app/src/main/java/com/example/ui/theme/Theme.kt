package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CampusLightColorScheme = lightColorScheme(
    primary = RoyalBlue700,
    onPrimary = PureWhite,
    primaryContainer = RoyalBlue100,
    onPrimaryContainer = Navy900,
    secondary = Navy900,
    onSecondary = PureWhite,
    secondaryContainer = SlateSurfaceVariant,
    onSecondaryContainer = Navy800,
    tertiary = Sky600,
    onTertiary = PureWhite,
    tertiaryContainer = Sky100,
    onTertiaryContainer = Navy900,
    background = SlateBackground,
    onBackground = Navy900,
    surface = PureWhite,
    onSurface = Navy900,
    surfaceVariant = SlateSurfaceVariant,
    onSurfaceVariant = SlateTextSecondary,
    outline = SlateBorder,
    outlineVariant = SlateBorder,
    error = Rose600,
    onError = PureWhite,
    errorContainer = Rose100,
    onErrorContainer = RoseDarkText
)

private val CampusDarkColorScheme = darkColorScheme(
    primary = RoyalBlue500,
    onPrimary = Navy950,
    primaryContainer = RoyalBlue700,
    onPrimaryContainer = PureWhite,
    secondary = RoyalBlue100,
    onSecondary = Navy950,
    secondaryContainer = Navy800,
    onSecondaryContainer = PureWhite,
    tertiary = Sky600,
    onTertiary = PureWhite,
    background = Navy950,
    onBackground = PureWhite,
    surface = Navy900,
    onSurface = PureWhite,
    surfaceVariant = Navy800,
    onSurfaceVariant = SlateBorder,
    outline = Navy700,
    error = Rose600,
    onError = PureWhite
)

val CampusPulseShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun CampusPulseTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) CampusDarkColorScheme else CampusLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = CampusPulseTypography,
        shapes = CampusPulseShapes,
        content = content
    )
}
