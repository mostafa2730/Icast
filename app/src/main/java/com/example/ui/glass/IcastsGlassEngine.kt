package com.example.ui.glass

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.AppearanceSettings
import com.example.data.local.GlassPreset
import com.example.data.local.GlassQuality
import com.example.ui.theme.LocalIcastsColors
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow

val LocalAppearanceSettings = compositionLocalOf { AppearanceSettings() }
val LocalBackdrop = compositionLocalOf<Backdrop?> { null }

@Composable
fun rememberIcastsBackdrop(): LayerBackdrop = rememberLayerBackdrop()

fun Modifier.captureIcastsBackdrop(backdrop: LayerBackdrop): Modifier =
    this.layerBackdrop(backdrop)

@Immutable
data class GlassMaterialSpec(
    val blurRadius: Dp,
    val tintColor: Color,
    val tintAlpha: Float,
    val saturation: Float,
    val refractionHeight: Dp,
    val refractionAmount: Dp,
    val depthEffect: Boolean,
    val highlightAlpha: Float,
    val highlightWidth: Dp,
    val innerShadowRadius: Dp,
    val innerShadowAlpha: Float,
    val shadowElevation: Dp,
    val chromaticAberration: Boolean,
)

fun resolveGlassSpec(
    preset: GlassPreset,
    settings: AppearanceSettings,
    customTint: Color? = null,
): GlassMaterialSpec {
    val qualityMultiplier = when {
        settings.batterySaverOptimization -> 0.55f
        settings.glassQuality == GlassQuality.PERFORMANCE -> 0.45f
        settings.glassQuality == GlassQuality.BALANCED -> 0.94f
        else -> 1.12f
    }
    val userBlurScale = (0.40f + settings.blurIntensity * 1.10f) * qualityMultiplier
    // Restrained Apple Podcasts optical lens scale (calm edge bending, never exaggerated/warped)
    val userRefractionScale = if (settings.batterySaverOptimization || settings.glassQuality == GlassQuality.PERFORMANCE) {
        0f
    } else {
        (settings.refractionStrength.coerceIn(0f, 1f) * 0.62f) * qualityMultiplier
    }
    val baseTint = customTint ?: settings.glassTint.color
    val alphaScale = (1f - settings.glassTransparency * 0.52f).coerceIn(0.24f, 0.92f)
    val rimScale = settings.highlightIntensity.coerceIn(0f, 1f)

    return when (preset) {
        GlassPreset.CLEAR -> GlassMaterialSpec(
            blurRadius = (16f * userBlurScale).dp,
            tintColor = baseTint,
            tintAlpha = 0.22f * alphaScale,
            saturation = 1.20f,
            refractionHeight = (9f * userRefractionScale).dp,
            refractionAmount = (14f * userRefractionScale).dp,
            depthEffect = false,
            highlightAlpha = 0.34f * rimScale,
            highlightWidth = 0.75.dp,
            innerShadowRadius = 8.dp,
            innerShadowAlpha = 0.14f,
            shadowElevation = 8.dp,
            chromaticAberration = false,
        )
        GlassPreset.STANDARD -> GlassMaterialSpec(
            blurRadius = (22f * userBlurScale).dp,
            tintColor = baseTint,
            tintAlpha = 0.42f * alphaScale,
            saturation = 1.14f,
            refractionHeight = (8f * userRefractionScale).dp,
            refractionAmount = (12f * userRefractionScale).dp,
            depthEffect = false,
            highlightAlpha = 0.26f * rimScale,
            highlightWidth = 0.75.dp,
            innerShadowRadius = 10.dp,
            innerShadowAlpha = 0.16f,
            shadowElevation = 8.dp,
            chromaticAberration = false,
        )
        GlassPreset.THICK -> GlassMaterialSpec(
            blurRadius = (30f * userBlurScale).dp,
            tintColor = baseTint,
            tintAlpha = 0.64f * alphaScale,
            saturation = 1.12f,
            refractionHeight = (10f * userRefractionScale).dp,
            refractionAmount = (16f * userRefractionScale).dp,
            depthEffect = true,
            highlightAlpha = 0.30f * rimScale,
            highlightWidth = 0.85.dp,
            innerShadowRadius = 14.dp,
            innerShadowAlpha = 0.18f,
            shadowElevation = 14.dp,
            chromaticAberration = false,
        )
        GlassPreset.FROSTED -> GlassMaterialSpec(
            blurRadius = (32f * userBlurScale).dp,
            tintColor = baseTint,
            tintAlpha = 0.54f * alphaScale,
            saturation = 1.16f,
            refractionHeight = (7f * userRefractionScale).dp,
            refractionAmount = (11f * userRefractionScale).dp,
            depthEffect = false,
            highlightAlpha = 0.28f * rimScale,
            highlightWidth = 0.75.dp,
            innerShadowRadius = 10.dp,
            innerShadowAlpha = 0.14f,
            shadowElevation = 10.dp,
            chromaticAberration = false,
        )
        GlassPreset.DARK -> GlassMaterialSpec(
            blurRadius = (26f * userBlurScale).dp,
            tintColor = baseTint,
            tintAlpha = 0.68f * alphaScale,
            saturation = 1.10f,
            refractionHeight = (7f * userRefractionScale).dp,
            refractionAmount = (11f * userRefractionScale).dp,
            depthEffect = false,
            highlightAlpha = 0.22f * rimScale,
            highlightWidth = 0.7.dp,
            innerShadowRadius = 10.dp,
            innerShadowAlpha = 0.20f,
            shadowElevation = 10.dp,
            chromaticAberration = false,
        )
        GlassPreset.INTERACTIVE -> GlassMaterialSpec(
            blurRadius = (22f * userBlurScale).dp,
            tintColor = baseTint,
            tintAlpha = 0.32f * alphaScale,
            saturation = 1.24f,
            refractionHeight = (10f * userRefractionScale).dp,
            refractionAmount = (16f * userRefractionScale).dp,
            depthEffect = true,
            highlightAlpha = 0.42f * rimScale,
            highlightWidth = 0.85.dp,
            innerShadowRadius = 10.dp,
            innerShadowAlpha = 0.16f,
            shadowElevation = 12.dp,
            chromaticAberration = false,
        )
        GlassPreset.FLOATING -> GlassMaterialSpec(
            // Signature calm Apple Podcasts Liquid Glass for floating bars, popovers & sheets
            blurRadius = (32f * userBlurScale).coerceAtLeast(18f).dp,
            tintColor = baseTint,
            tintAlpha = 0.46f * alphaScale,
            saturation = 1.24f,
            refractionHeight = (11f * userRefractionScale).dp,
            refractionAmount = (18f * userRefractionScale).dp,
            depthEffect = true,
            highlightAlpha = 0.38f * rimScale,
            highlightWidth = 0.85.dp,
            innerShadowRadius = 14.dp,
            innerShadowAlpha = 0.16f,
            shadowElevation = 18.dp,
            chromaticAberration = false,
        )
    }
}

/**
 * Core ICasts Liquid Glass modifier backed by Kyant0 AndroidLiquidGlass (io.github.kyant0:backdrop:2.0.2).
 *
 * Platform honesty & graceful fallback:
 * - API 33+ (balanced/high quality): vibrancy + colorControls + blur + subtle AGSL lens + Highlight + InnerShadow + Shadow.
 * - API 31-32 (balanced/high quality): vibrancy + colorControls + blur + Highlight + InnerShadow + Shadow (no AGSL lens).
 * - API 24-30, Battery Saver, or Performance mode: smooth tinted frosted surface with crisp specular rim and elevation shadow.
 *
 * Active Kyant0 surfaces rely strictly on native drawBackdrop shape, Highlight, InnerShadow, and Shadow
 * without redundant trailing Compose borders or clip() calls that would double-stroke rims or clip shadows.
 */
@Composable
fun Modifier.icastsGlass(
    backdrop: Backdrop?,
    shape: Shape,
    preset: GlassPreset = GlassPreset.STANDARD,
    settings: AppearanceSettings = LocalAppearanceSettings.current,
    customTint: Color? = null,
    overrideBlurDp: Dp? = null,
    overrideTintAlpha: Float? = null,
    drawSpecularEdge: Boolean = true,
    enableLens: Boolean = true,
    useAmbientHighlight: Boolean = false,
    extraSurfaceDraw: (DrawScope.() -> Unit)? = null,
): Modifier {
    val isLightPalette = LocalIcastsColors.current.isLight
    val isLightDefaultSurface = isLightPalette && customTint == null
    val effectiveCustomTint = if (isLightDefaultSurface) Color(0xFFF9F9FC) else customTint
    val spec = resolveGlassSpec(preset, settings, effectiveCustomTint)
    val finalBlur = overrideBlurDp ?: spec.blurRadius
    val baseTintAlpha = overrideTintAlpha ?: spec.tintAlpha
    val finalTintAlpha = if (isLightDefaultSurface) {
        (baseTintAlpha + 0.24f).coerceIn(0.50f, 0.90f)
    } else {
        baseTintAlpha.coerceIn(0.08f, 0.96f)
    }
    val supportsRealBackdrop = backdrop != null &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        !settings.batterySaverOptimization &&
        settings.glassQuality != GlassQuality.PERFORMANCE

    if (!supportsRealBackdrop || backdrop == null) {
        val fallbackBodyAlpha = if (isLightDefaultSurface) {
            (finalTintAlpha + 0.14f).coerceIn(0.84f, 0.97f)
        } else {
            (finalTintAlpha + 0.22f).coerceIn(0.36f, 0.90f)
        }
        val borderColors = if (isLightDefaultSurface) {
            listOf(
                Color.White.copy(alpha = 0.96f),
                Color.Black.copy(alpha = 0.05f),
                Color.Black.copy(alpha = 0.14f),
            )
        } else {
            listOf(
                Color.White.copy(alpha = (spec.highlightAlpha * 1.15f).coerceIn(0.22f, 0.56f)),
                Color.White.copy(alpha = (spec.highlightAlpha * 0.14f).coerceIn(0.04f, 0.12f)),
                Color.White.copy(alpha = (spec.highlightAlpha * 0.48f).coerceIn(0.12f, 0.34f)),
            )
        }
        return this
            .shadow(
                elevation = spec.shadowElevation,
                shape = shape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = if (isLightPalette) 0.12f else 0.72f),
                spotColor = Color.Black.copy(alpha = if (isLightPalette) 0.20f else 0.76f),
            )
            .clip(shape)
            .background(spec.tintColor.copy(alpha = fallbackBodyAlpha), shape)
            .then(
                if (drawSpecularEdge) {
                    Modifier
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = (if (isLightPalette) 0.40f else 0.16f) * settings.highlightIntensity.coerceAtLeast(0.28f)),
                                    Color.Transparent,
                                    Color.White.copy(alpha = (if (isLightPalette) 0.12f else 0.08f) * settings.highlightIntensity.coerceAtLeast(0.24f)),
                                )
                            ),
                            shape = shape,
                        )
                        .border(
                            width = 0.8.dp,
                            brush = Brush.verticalGradient(colors = borderColors),
                            shape = shape,
                        )
                } else Modifier
            )
    }

    return this.drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            vibrancy()
            colorControls(saturation = if (isLightDefaultSurface) (spec.saturation * 0.96f) else spec.saturation)
            val blurPx = finalBlur.toPx()
            if (blurPx > 0.5f) {
                blur(blurPx)
            }
            val minDim = size.minDimension
            if (enableLens && minDim > 8f && spec.refractionHeight > 0.dp && spec.refractionAmount > 0.dp &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
            ) {
                val safeRefractionHeight = spec.refractionHeight.toPx().coerceIn(0f, minDim * 0.34f)
                val safeRefractionAmount = spec.refractionAmount.toPx().coerceIn(0f, minDim * 0.36f)
                if (safeRefractionHeight > 1f && safeRefractionAmount > 1f) {
                    lens(
                        refractionHeight = safeRefractionHeight,
                        refractionAmount = safeRefractionAmount,
                        depthEffect = spec.depthEffect,
                        chromaticAberration = spec.chromaticAberration,
                    )
                }
            }
        },
        highlight = if (drawSpecularEdge) {
            {
                val base = if (useAmbientHighlight) Highlight.Ambient else Highlight.Default
                base.copy(
                    width = spec.highlightWidth,
                    alpha = if (isLightDefaultSurface) {
                        (spec.highlightAlpha * 1.18f).coerceAtMost(0.68f)
                    } else {
                        (spec.highlightAlpha * 1.10f).coerceAtMost(0.60f)
                    },
                )
            }
        } else null,
        shadow = {
            Shadow(
                radius = spec.shadowElevation,
                color = Color.Black.copy(alpha = if (isLightPalette) 0.14f else 0.48f),
            )
        },
        innerShadow = {
            InnerShadow.Default.copy(
                radius = spec.innerShadowRadius,
                color = if (isLightDefaultSurface) Color.White else Color.Black,
                alpha = if (isLightDefaultSurface) {
                    (spec.innerShadowAlpha * 0.72f).coerceAtMost(0.16f)
                } else {
                    spec.innerShadowAlpha.coerceAtMost(0.24f)
                },
            )
        },
        onDrawSurface = {
            drawRect(color = spec.tintColor.copy(alpha = finalTintAlpha))
            if (drawSpecularEdge) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = (if (isLightDefaultSurface) 0.42f else 0.16f) * settings.highlightIntensity),
                            Color.White.copy(alpha = (if (isLightDefaultSurface) 0.06f else 0.02f) * settings.highlightIntensity),
                            Color.Transparent,
                            Color.White.copy(alpha = (if (isLightDefaultSurface) 0.14f else 0.08f) * settings.highlightIntensity),
                        ),
                    )
                )
            }
            extraSurfaceDraw?.invoke(this)
        },
    )
}

