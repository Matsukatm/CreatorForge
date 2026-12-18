package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val CreatorForgeDarkColorScheme = darkColorScheme(
    primary = StudioAmber,
    onPrimary = Color(0xFF261900),
    primaryContainer = StudioAmberDim,
    onPrimaryContainer = StudioAmberOnContainer,
    secondary = VerifiedTeal,
    onSecondary = Color(0xFF0A2422),
    secondaryContainer = VerifiedTealContainer,
    onSecondaryContainer = VerifiedTealOnContainer,
    tertiary = WarningCopper,
    onTertiary = Color(0xFF2B1606),
    tertiaryContainer = WarningCopperContainer,
    onTertiaryContainer = Color(0xFFFFD8BA),
    background = ObsidianBg,
    onBackground = TextPrimaryDark,
    surface = SlateSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = SlateSurfaceElevated,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = SlateSurface,
    surfaceContainer = SlateSurfaceElevated,
    surfaceContainerHigh = SlateSurfaceHigh,
    surfaceContainerHighest = Color(0xFF2E3746),
    outline = SlateOutline,
    outlineVariant = SlateOutlineSubtle,
    error = StudioError,
    onError = Color(0xFF2E070A),
    errorContainer = StudioErrorContainer,
    onErrorContainer = Color(0xFFFFC7C9)
)

private val CreatorForgeLightColorScheme = lightColorScheme(
    primary = LightAmberPrimary,
    onPrimary = Color.White,
    primaryContainer = LightAmberContainer,
    onPrimaryContainer = Color(0xFF3E2600),
    secondary = LightTealSecondary,
    onSecondary = Color.White,
    secondaryContainer = LightTealContainer,
    onSecondaryContainer = Color(0xFF0D2D2A),
    tertiary = Color(0xFF9C511F),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF9DEC9),
    onTertiaryContainer = Color(0xFF381A05),
    background = LightBg,
    onBackground = TextPrimaryLight,
    surface = LightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightSurfaceElevated,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAF9F6),
    surfaceContainer = LightSurfaceElevated,
    surfaceContainerHigh = Color(0xFFE3E0D9),
    surfaceContainerHighest = Color(0xFFDAD6CE),
    outline = LightOutline,
    outlineVariant = Color(0xFFE6E3DB),
    error = Color(0xFFB3383C),
    onError = Color.White,
    errorContainer = Color(0xFFFADADA),
    onErrorContainer = Color(0xFF410D0F)
)

private val CreatorForgeShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun CreatorForgeTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) CreatorForgeDarkColorScheme else CreatorForgeLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = CreatorForgeTypography,
        shapes = CreatorForgeShapes,
        content = content
    )
}
