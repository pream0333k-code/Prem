package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ProEduDarkColors = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = Color(0xFF041A2B),
    primaryContainer = DeepCobaltContainer,
    onPrimaryContainer = SoftCyanOnContainer,
    secondary = AuroraViolet,
    onSecondary = Color(0xFF0E1030),
    secondaryContainer = AuroraVioletContainer,
    onSecondaryContainer = Color(0xFFE0E7FF),
    tertiary = EmeraldSignal,
    onTertiary = Color(0xFF032318),
    background = ObsidianBg,
    onBackground = TextPrimaryDark,
    surface = ObsidianSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    outline = ObsidianOutline,
    error = CrimsonError,
    onError = Color.White
)

private val ProEduLightColors = lightColorScheme(
    primary = DaylightPrimary,
    onPrimary = Color.White,
    primaryContainer = DaylightPrimaryContainer,
    onPrimaryContainer = DaylightOnPrimaryContainer,
    secondary = Color(0xFF4F46E5),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0E7FF),
    onSecondaryContainer = Color(0xFF1E1B4B),
    tertiary = Color(0xFF059669),
    onTertiary = Color.White,
    background = DaylightBg,
    onBackground = TextPrimaryLight,
    surface = DaylightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = DaylightSurfaceElevated,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerHigh = Color(0xFFE2E8F0),
    outline = DaylightOutline,
    error = Color(0xFFDC2626),
    onError = Color.White
)

private val ProEduShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun ProEduTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) ProEduDarkColors else ProEduLightColors,
        typography = ProEduTypography,
        shapes = ProEduShapes,
        content = content
    )
}
