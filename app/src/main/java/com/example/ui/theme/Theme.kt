package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val KaveriDarkColorScheme = darkColorScheme(
    primary = CyanPulse,
    onPrimary = DeepNavyVoid,
    primaryContainer = CyanContainer,
    onPrimaryContainer = CyanPulse,
    secondary = LavenderGlow,
    onSecondary = DeepNavyVoid,
    secondaryContainer = LavenderContainer,
    onSecondaryContainer = LavenderGlow,
    tertiary = RoseWarmth,
    onTertiary = DeepNavyVoid,
    tertiaryContainer = RoseContainer,
    onTertiaryContainer = RoseWarmth,
    background = MidnightCanvas,
    onBackground = TextPrimary,
    surface = DeepSlateSurface,
    onSurface = TextPrimary,
    surfaceVariant = ElevatedGlass,
    onSurfaceVariant = TextSecondary,
    outline = GlassBorder,
    outlineVariant = HairlineDivider,
    error = CrimsonAlert,
    onError = Color.White,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonAlert,
    surfaceContainerLowest = DeepNavyVoid,
    surfaceContainerLow = ObsidianNight,
    surfaceContainer = DeepSlateSurface,
    surfaceContainerHigh = ElevatedGlass,
    surfaceContainerHighest = Color(0xFF1F2D5C)
)

private val KaveriLightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCFF6FC),
    onPrimaryContainer = Color(0xFF00363D),
    secondary = LightSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEBE4FF),
    onSecondaryContainer = Color(0xFF2E1065),
    tertiary = Color(0xFFC23A72),
    onTertiary = Color.White,
    background = LightCanvas,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = Color(0xFFC7D3E8),
    outlineVariant = Color(0xFFDDE5F2),
    error = Color(0xFFBA1A1A),
    onError = Color.White
)

private val KaveriShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KaveriTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) KaveriDarkColorScheme else KaveriLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = KaveriTypography,
        shapes = KaveriShapes,
        content = content
    )
}
