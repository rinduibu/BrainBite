package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = VioletPrimary,
    onPrimary = Color.White,
    primaryContainer = VioletContainerLight,
    onPrimaryContainer = Color(0xFF21106B),
    secondary = IndigoSecondary,
    onSecondary = Color.White,
    secondaryContainer = IndigoContainerLight,
    onSecondaryContainer = Color(0xFF26185E),
    tertiary = AmberAccent,
    onTertiary = Color.White,
    tertiaryContainer = AmberContainerLight,
    onTertiaryContainer = Color(0xFF4A2E00),
    background = WarmBackgroundLight,
    onBackground = TextPrimaryLight,
    surface = WarmSurfaceLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = WarmSurfaceVariantLight,
    onSurfaceVariant = TextSecondaryLight,
    outline = OutlineLight,
    error = ErrorCoral,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = Color(0xFF5F1410)
)

private val DarkColorScheme = darkColorScheme(
    primary = VioletPrimaryDark,
    onPrimary = Color(0xFF21106B),
    primaryContainer = VioletContainerDark,
    onPrimaryContainer = Color(0xFFE7DEFF),
    secondary = IndigoSecondaryDark,
    onSecondary = Color(0xFF1F164D),
    secondaryContainer = IndigoContainerDark,
    onSecondaryContainer = Color(0xFFE1DAFF),
    tertiary = AmberAccentDark,
    onTertiary = Color(0xFF3A2400),
    tertiaryContainer = AmberContainerDark,
    onTertiaryContainer = Color(0xFFFFE09E),
    background = DarkBackground,
    onBackground = TextPrimaryDark,
    surface = DarkSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = TextSecondaryDark,
    outline = OutlineDark,
    error = ErrorCoralDark,
    onError = Color(0xFF4D0D09),
    errorContainer = ErrorContainerDark,
    onErrorContainer = Color(0xFFFFD8D5)
)

val BrainBiteShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BrainBiteTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = BrainBiteTypography,
        shapes = BrainBiteShapes,
        content = content
    )
}
