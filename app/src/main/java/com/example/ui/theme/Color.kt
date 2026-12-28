package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Primary dark obsidian canvas — AMOLED void with Apple Podcasts dark inset surfaces
val IcastsVoid = Color(0xFF000000)
val IcastsCanvas = Color(0xFF050608)
val IcastsSurface = Color(0xFF141416)
val IcastsSurfaceElevated = Color(0xFF1C1C1E)
val IcastsSurfaceHighest = Color(0xFF2C2C2E)
val IcastsHairline = Color(0x1CFFFFFF)
val IcastsRimBright = Color(0x3DFFFFFF)
val IcastsRimSubtle = Color(0x18FFFFFF)

// Apple Podcasts Light grouped surfaces
val IcastsLightBackground = Color(0xFFF2F2F7)
val IcastsLightSurface = Color(0xFFFFFFFF)
val IcastsLightSurfaceHighest = Color(0xFFE5E5EA)
val IcastsLightHairline = Color(0x1C000000)
val IcastsLightRim = Color(0x2E000000)

// Foreground text hierarchy
val IcastsTextPrimary = Color(0xFFF7F8FA)
val IcastsTextSecondary = Color(0xFFAEAEB2)
val IcastsTextTertiary = Color(0xFF6E7685)
val IcastsLightTextPrimary = Color(0xFF111216)
val IcastsLightTextSecondary = Color(0xFF5A5A60)
val IcastsLightTextTertiary = Color(0xFF8E8E93)

// Apple Podcasts signature purple + refined secondary accents
val ApplePodcastsPurple = Color(0xFFBF5AF2)
val ApplePodcastsPurpleLightMode = Color(0xFF9E36DB)
val ApplePodcastsPurpleBright = Color(0xFFD08BFF)
val ApplePodcastsPurpleSoft = Color(0xFFA048E0)
val ApplePodcastsPurpleTint = Color(0x2EBF5AF2)

val IcastsBlue = Color(0xFF2D9CFF)
val IcastsCyan = Color(0xFF39D0E8)
val IcastsEmerald = Color(0xFF30D158)
val IcastsPurple = ApplePodcastsPurple
val IcastsAmber = Color(0xFFFFB340)
val IcastsRose = Color(0xFFFF4D6D)

// Smoked dark glass tint options for Appearance Settings
val GlassTintNeutral = Color(0xFF111318)
val GlassTintMidnight = Color(0xFF0A1424)
val GlassTintCyan = Color(0xFF081F26)
val GlassTintForest = Color(0xFF0B1F16)
val GlassTintPlum = Color(0xFF1B1026)

// Category tile accents for Explore grid (subtle refined tones)
val CategoryTech = Color(0xFF2563EB)
val CategoryNews = Color(0xFFDC2626)
val CategoryScience = Color(0xFF0D9488)
val CategoryBusiness = Color(0xFFCA8A04)
val CategoryCulture = Color(0xFF7C3AED)
val CategoryComedy = Color(0xFFEA580C)
val CategoryHistory = Color(0xFF78716C)
val CategoryHealth = Color(0xFF16A34A)
val CategoryTrueCrime = Color(0xFF9F1239)
val CategoryArabic = Color(0xFF0284C7)

@Immutable
data class IcastsThemePalette(
    val isLight: Boolean,
    val void: Color,
    val canvas: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceHighest: Color,
    val chipFill: Color,
    val hairline: Color,
    val rimBright: Color,
    val rimSubtle: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
)

val DarkIcastsColors = IcastsThemePalette(
    isLight = false,
    void = IcastsVoid,
    canvas = IcastsCanvas,
    surface = IcastsSurface,
    surfaceElevated = IcastsSurfaceElevated,
    surfaceHighest = IcastsSurfaceHighest,
    chipFill = Color(0xFF1B1E27),
    hairline = Color(0x20FFFFFF),
    rimBright = IcastsRimBright,
    rimSubtle = IcastsRimSubtle,
    textPrimary = IcastsTextPrimary,
    textSecondary = IcastsTextSecondary,
    textTertiary = IcastsTextTertiary,
    accent = ApplePodcastsPurple,
)

val LightIcastsColors = IcastsThemePalette(
    isLight = true,
    void = IcastsLightBackground,
    canvas = IcastsLightBackground,
    surface = IcastsLightSurface,
    surfaceElevated = IcastsLightSurface,
    surfaceHighest = IcastsLightSurfaceHighest,
    chipFill = Color(0xFFEAEAF2),
    hairline = IcastsLightHairline,
    rimBright = IcastsLightRim,
    rimSubtle = Color(0x14000000),
    textPrimary = IcastsLightTextPrimary,
    textSecondary = IcastsLightTextSecondary,
    textTertiary = IcastsLightTextTertiary,
    accent = ApplePodcastsPurpleLightMode,
)

val LocalIcastsColors = staticCompositionLocalOf { DarkIcastsColors }
