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

private val ArbahiLightColors = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldSoftContainer,
    onPrimaryContainer = EmeraldOnSoftContainer,
    secondary = GoldRich,
    onSecondary = Color.White,
    secondaryContainer = GoldSoftContainer,
    onSecondaryContainer = GoldOnSoftContainer,
    tertiary = SapphireAccent,
    onTertiary = Color.White,
    tertiaryContainer = SapphireSoft,
    onTertiaryContainer = Color(0xFF1E3A8A),
    background = IvoryBackground,
    onBackground = InkDark,
    surface = IvorySurface,
    onSurface = InkDark,
    surfaceVariant = IvorySurfaceVariant,
    onSurfaceVariant = InkMuted,
    outline = OutlineSoft,
    error = CoralAccent,
    onError = Color.White,
    errorContainer = CoralSoft,
    onErrorContainer = Color(0xFF881337)
)

private val ArbahiDarkColors = darkColorScheme(
    primary = EmeraldBright,
    onPrimary = EmeraldOnSoftContainer,
    primaryContainer = EmeraldDeep,
    onPrimaryContainer = EmeraldSoftContainer,
    secondary = GoldBright,
    onSecondary = GoldOnSoftContainer,
    secondaryContainer = Color(0xFF543304),
    onSecondaryContainer = GoldSoftContainer,
    tertiary = Color(0xFF60A5FA),
    onTertiary = Color(0xFF1E3A8A),
    tertiaryContainer = Color(0xFF1E3A8A),
    onTertiaryContainer = SapphireSoft,
    background = ObsidianBackground,
    onBackground = MistLight,
    surface = ObsidianSurface,
    onSurface = MistLight,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = MistMuted,
    outline = OutlineDark,
    error = Color(0xFFFB7185),
    onError = Color(0xFF4C0519),
    errorContainer = Color(0xFF881337),
    onErrorContainer = CoralSoft
)

val ArbahiShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun ArbahiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) ArbahiDarkColors else ArbahiLightColors
    MaterialTheme(
        colorScheme = colorScheme,
        typography = ArbahiTypography,
        shapes = ArbahiShapes,
        content = content
    )
}
