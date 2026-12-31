package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.dp

val LocalIsDarkTheme = compositionLocalOf { false }

private val DarkColorScheme = darkColorScheme(
    primary = androidx.compose.ui.graphics.Color(0xFF5EEAD4),
    onPrimary = DeepTealHeroStart,
    primaryContainer = DeepTealMuted,
    onPrimaryContainer = androidx.compose.ui.graphics.Color(0xFFCCFBF1),
    secondary = AmberCounterGlow,
    onSecondary = DeepTealHeroStart,
    secondaryContainer = androidx.compose.ui.graphics.Color(0xFF4A3006),
    onSecondaryContainer = GoldChampagne,
    tertiary = TealTertiaryDark,
    onTertiary = TealOnTertiaryDark,
    tertiaryContainer = DeepTealCard,
    onTertiaryContainer = TealOnTertiaryContainerDark,
    background = androidx.compose.ui.graphics.Color(0xFF061E20),
    onBackground = androidx.compose.ui.graphics.Color(0xFFE6F1F0),
    surface = DeepTealSurface,
    onSurface = androidx.compose.ui.graphics.Color(0xFFEBF5F4),
    surfaceVariant = DeepTealCard,
    onSurfaceVariant = androidx.compose.ui.graphics.Color(0xFF9AC0BE),
    outline = DeepTealMuted,
    outlineVariant = DeepTealMuted
)

private val LightColorScheme = lightColorScheme(
    primary = LightPrimaryEmerald,
    onPrimary = androidx.compose.ui.graphics.Color.White,
    primaryContainer = LightPrimaryContainerMint,
    onPrimaryContainer = DeepTealHeroStart,
    secondary = LightAntiqueGold,
    onSecondary = androidx.compose.ui.graphics.Color.White,
    secondaryContainer = LightAntiqueGoldBg,
    onSecondaryContainer = androidx.compose.ui.graphics.Color(0xFF4A2C00),
    tertiary = TealTertiary,
    onTertiary = TealOnTertiary,
    tertiaryContainer = TealTertiaryContainer,
    onTertiaryContainer = TealOnTertiaryContainer,
    background = WarmAlabasterBg,
    onBackground = LightInkDeep,
    surface = androidx.compose.ui.graphics.Color.White,
    onSurface = LightInkDeep,
    surfaceVariant = LightSurfaceTint,
    onSurfaceVariant = LightInkMuted,
    outline = LightOutlineCrisp,
    outlineVariant = LightHairline,
    surfaceContainerLowest = androidx.compose.ui.graphics.Color.White,
    surfaceContainerLow = androidx.compose.ui.graphics.Color(0xFFFAFDFB),
    surfaceContainer = androidx.compose.ui.graphics.Color(0xFFF2F7F5),
    surfaceContainerHigh = androidx.compose.ui.graphics.Color(0xFFEAF2EF),
    surfaceContainerHighest = androidx.compose.ui.graphics.Color(0xFFE1ECE8)
)

val AcademyShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun HafizQuranAcademyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(LocalIsDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AcademyShapes,
            content = content
        )
    }
}
