package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.local.ThemeMode

private val IcastsDarkColorScheme = darkColorScheme(
    primary = ApplePodcastsPurple,
    onPrimary = IcastsTextPrimary,
    primaryContainer = IcastsSurfaceElevated,
    onPrimaryContainer = IcastsTextPrimary,
    secondary = ApplePodcastsPurpleBright,
    onSecondary = IcastsVoid,
    secondaryContainer = IcastsSurfaceHighest,
    onSecondaryContainer = IcastsTextPrimary,
    tertiary = IcastsCyan,
    onTertiary = IcastsVoid,
    background = IcastsVoid,
    onBackground = IcastsTextPrimary,
    surface = IcastsCanvas,
    onSurface = IcastsTextPrimary,
    surfaceVariant = IcastsSurfaceElevated,
    onSurfaceVariant = IcastsTextSecondary,
    surfaceContainerLowest = IcastsVoid,
    surfaceContainerLow = IcastsCanvas,
    surfaceContainer = IcastsSurface,
    surfaceContainerHigh = IcastsSurfaceElevated,
    surfaceContainerHighest = IcastsSurfaceHighest,
    outline = IcastsRimBright,
    outlineVariant = IcastsHairline,
    error = IcastsRose,
    onError = IcastsVoid,
)

private val IcastsLightColorScheme = lightColorScheme(
    primary = ApplePodcastsPurpleLightMode,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF3E4FC),
    onPrimaryContainer = IcastsLightTextPrimary,
    secondary = ApplePodcastsPurpleSoft,
    onSecondary = Color.White,
    secondaryContainer = IcastsLightSurfaceHighest,
    onSecondaryContainer = IcastsLightTextPrimary,
    tertiary = Color(0xFF007AFF),
    onTertiary = Color.White,
    background = IcastsLightBackground,
    onBackground = IcastsLightTextPrimary,
    surface = IcastsLightSurface,
    onSurface = IcastsLightTextPrimary,
    surfaceVariant = IcastsLightSurfaceHighest,
    onSurfaceVariant = IcastsLightTextSecondary,
    surfaceContainerLowest = IcastsLightSurface,
    surfaceContainerLow = IcastsLightBackground,
    surfaceContainer = IcastsLightSurface,
    surfaceContainerHigh = IcastsLightSurface,
    surfaceContainerHighest = IcastsLightSurfaceHighest,
    outline = IcastsLightRim,
    outlineVariant = IcastsLightHairline,
    error = Color(0xFFD92D4E),
    onError = Color.White,
)

private val IcastsShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun IcastsTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useLight = when (themeMode) {
        ThemeMode.LIGHT -> true
        ThemeMode.DARK -> false
        ThemeMode.SYSTEM -> !systemDark
    }
    val palette = if (useLight) LightIcastsColors else DarkIcastsColors
    val colorScheme = if (useLight) IcastsLightColorScheme else IcastsDarkColorScheme

    CompositionLocalProvider(LocalIcastsColors provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = IcastsTypography,
            shapes = IcastsShapes,
            content = content,
        )
    }
}
