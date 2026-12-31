package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Luxury Royal Emerald, Forest Obsidian & Burnished Gold Palette
val EmeraldPrimary = Color(0xFF0A5C3E)
val EmeraldDeep = Color(0xFF063D29)
val EmeraldRich = Color(0xFF0F7650)
val EmeraldVibrant = Color(0xFF10B981)
val EmeraldOnPrimary = Color(0xFFFFFFFF)
val EmeraldPrimaryContainer = Color(0xFFD1FAE5)
val EmeraldOnPrimaryContainer = Color(0xFF022C1D)

val GoldSecondary = Color(0xFFB5831A)
val GoldBright = Color(0xFFF59E0B)
val GoldChampagne = Color(0xFFFDE68A)
val GoldOnSecondary = Color(0xFFFFFFFF)
val GoldSecondaryContainer = Color(0xFFFEF3C7)
val GoldOnSecondaryContainer = Color(0xFF3F2800)

val TealTertiary = Color(0xFF0E6478)
val AcademyTeal = TealTertiary
val GoldDark = GoldSecondary
val TealOnTertiary = Color(0xFFFFFFFF)
val TealTertiaryContainer = Color(0xFFCFFAFE)
val TealOnTertiaryContainer = Color(0xFF042630)

val NeutralBackground = Color(0xFFF4F7F4)
val NeutralOnBackground = Color(0xFF111C17)
val NeutralSurface = Color(0xFFFFFFFF)
val NeutralSurfaceElevated = Color(0xFFFAFDFB)
val NeutralOnSurface = Color(0xFF111C17)
val SurfaceVariant = Color(0xFFE6EEE8)
val OnSurfaceVariant = Color(0xFF44544C)
val OutlineColor = Color(0xFF94A89B)
val HairlineBorder = Color(0xFFDCE6DF)

// Dark Theme Palette (Forest Obsidian & Luminous Emerald)
val EmeraldPrimaryDark = Color(0xFF6EE7B7)
val EmeraldOnPrimaryDark = Color(0xFF003823)
val EmeraldPrimaryContainerDark = Color(0xFF064E35)
val EmeraldOnPrimaryContainerDark = Color(0xFFD1FAE5)

val GoldSecondaryDark = Color(0xFFFCD34D)
val GoldOnSecondaryDark = Color(0xFF422C00)
val GoldSecondaryContainerDark = Color(0xFF5E4100)
val GoldOnSecondaryContainerDark = Color(0xFFFEF3C7)

val TealTertiaryDark = Color(0xFF67E8F9)
val TealOnTertiaryDark = Color(0xFF003642)
val TealTertiaryContainerDark = Color(0xFF004E5F)
val TealOnTertiaryContainerDark = Color(0xFFCFFAFE)

val BackgroundDark = Color(0xFF0B130F)
val OnBackgroundDark = Color(0xFFE5EDE8)
val SurfaceDark = Color(0xFF111C16)
val OnSurfaceDark = Color(0xFFE5EDE8)
val SurfaceVariantDark = Color(0xFF1C2C23)
val OnSurfaceVariantDark = Color(0xFFB4C6BB)
val HairlineBorderDark = Color(0xFF283D31)

// Deep Teal & Luminous Amber Islamic Dashboard Tokens (Matched to Reference UI)
val DeepTealHeroStart = Color(0xFF073234)
val DeepTealHeroEnd = Color(0xFF0F5655)
val DeepTealSurface = Color(0xFF0C3D3F)
val DeepTealCard = Color(0xFF124D4F)
val DeepTealMuted = Color(0xFF1A6262)

val AmberPromoStart = Color(0xFFFFB74D)
val AmberPromoMid = Color(0xFFFFA726)
val AmberPromoEnd = Color(0xFFF59E0B)
val AmberCounterGlow = Color(0xFFFFB300)
val WarmAlabasterBg = Color(0xFFF5F9F7)

// HD Light Theme Luxury Surface & Ink Tokens
val LightPrimaryEmerald = Color(0xFF065F46)
val LightPrimaryContainerMint = Color(0xFFD6F3E8)
val LightAntiqueGold = Color(0xFFB47808)
val LightAntiqueGoldBg = Color(0xFFFEF6DE)
val LightInkDeep = Color(0xFF0D2824)
val LightInkMuted = Color(0xFF42605C)
val LightSurfaceTint = Color(0xFFEAF3F0)
val LightHairline = Color(0xFFD2E2DD)
val LightOutlineCrisp = Color(0xFF8AA8A2)
val LightEmeraldHeroStart = Color(0xFF055A44)
val LightEmeraldHeroEnd = Color(0xFF0E7A5F)
val LightEmeraldHeroAccent = Color(0xFF149172)
val LightTasbihBgStart = Color(0xFFF3FAF7)
val LightTasbihBgEnd = Color(0xFFE1F1EB)

// Quran & Semantic Status Colors
val QuranGold = Color(0xFFD4AF37)
val StatusPresent = Color(0xFF15803D)
val StatusAbsent = Color(0xFFDC2626)
val StatusLate = Color(0xFFD97706)
val StatusLeave = Color(0xFF2563EB)

val FeePaid = Color(0xFF16A34A)
val FeePending = Color(0xFFEAB308)
val FeeOverdue = Color(0xFFE11D48)
val FeePartial = Color(0xFF7C3AED)

// Dark/Light Semantic Helpers (used with LocalIsDarkTheme)
@androidx.compose.runtime.Composable
@androidx.compose.runtime.ReadOnlyComposable
fun adaptiveSuccessBg(isDark: Boolean): Color =
    if (isDark) Color(0xFF064E3B) else Color(0xFFD1FAE5)

@androidx.compose.runtime.Composable
@androidx.compose.runtime.ReadOnlyComposable
fun adaptiveSuccessFg(isDark: Boolean): Color =
    if (isDark) Color(0xFF6EE7B7) else Color(0xFF065F46)

@androidx.compose.runtime.Composable
@androidx.compose.runtime.ReadOnlyComposable
fun adaptiveErrorBg(isDark: Boolean): Color =
    if (isDark) Color(0xFF4C1118) else Color(0xFFFEE2E2)

@androidx.compose.runtime.Composable
@androidx.compose.runtime.ReadOnlyComposable
fun adaptiveErrorFg(isDark: Boolean): Color =
    if (isDark) Color(0xFFFCA5A5) else Color(0xFF991B1B)

@androidx.compose.runtime.Composable
@androidx.compose.runtime.ReadOnlyComposable
fun adaptiveWarningBg(isDark: Boolean): Color =
    if (isDark) Color(0xFF4A3006) else Color(0xFFFEF3C7)

@androidx.compose.runtime.Composable
@androidx.compose.runtime.ReadOnlyComposable
fun adaptiveWarningFg(isDark: Boolean): Color =
    if (isDark) Color(0xFFFCD34D) else Color(0xFF92400E)

@androidx.compose.runtime.Composable
@androidx.compose.runtime.ReadOnlyComposable
fun adaptiveInfoBg(isDark: Boolean): Color =
    if (isDark) Color(0xFF0F2F57) else Color(0xFFDBEAFE)

@androidx.compose.runtime.Composable
@androidx.compose.runtime.ReadOnlyComposable
fun adaptiveInfoFg(isDark: Boolean): Color =
    if (isDark) Color(0xFF93C5FD) else Color(0xFF1D4ED8)

@androidx.compose.runtime.Composable
@androidx.compose.runtime.ReadOnlyComposable
fun adaptivePurpleBg(isDark: Boolean): Color =
    if (isDark) Color(0xFF331B61) else Color(0xFFEDE9FE)

@androidx.compose.runtime.Composable
@androidx.compose.runtime.ReadOnlyComposable
fun adaptivePurpleFg(isDark: Boolean): Color =
    if (isDark) Color(0xFFD8B4FE) else Color(0xFF5B21B6)

@androidx.compose.runtime.Composable
@androidx.compose.runtime.ReadOnlyComposable
fun adaptiveOrangeBg(isDark: Boolean): Color =
    if (isDark) Color(0xFF4A250C) else Color(0xFFFFEDD5)

@androidx.compose.runtime.Composable
@androidx.compose.runtime.ReadOnlyComposable
fun adaptiveOrangeFg(isDark: Boolean): Color =
    if (isDark) Color(0xFFFDBA74) else Color(0xFF9A3412)

@androidx.compose.runtime.Composable
@androidx.compose.runtime.ReadOnlyComposable
fun adaptiveNeutralChipBg(isDark: Boolean): Color =
    if (isDark) Color(0xFF1F2B25) else Color(0xFFE5E7EB)

@androidx.compose.runtime.Composable
@androidx.compose.runtime.ReadOnlyComposable
fun adaptiveNeutralChipFg(isDark: Boolean): Color =
    if (isDark) Color(0xFFD1D5DB) else Color(0xFF374151)

fun adaptiveAccentInk(isDark: Boolean, lightColor: Color, darkColor: Color): Color =
    if (isDark) darkColor else lightColor
