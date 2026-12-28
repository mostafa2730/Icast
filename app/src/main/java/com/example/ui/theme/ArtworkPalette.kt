package com.example.ui.theme

import android.content.Context
import android.graphics.drawable.BitmapDrawable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import androidx.palette.graphics.Palette
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Immutable
data class ArtworkColors(
    val primary: Color = Color(0xFF1F3C63),
    val secondary: Color = Color(0xFF102238),
    val tertiary: Color = Color(0xFF0E3038),
    val accent: Color = IcastsBlue,
) {
    /**
     * Contrast-safe light pastel/vibrant accent guaranteed readable on AMOLED #000000.
     * Falls back to a refined neutral-cool tint when no episode is actively playing.
     */
    fun readableAccent(hasActiveEpisode: Boolean, enabled: Boolean = true): Color {
        if (!hasActiveEpisode || !enabled) return Color(0xFFE4ECF5)
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(accent.toArgb(), hsl)
        hsl[1] = hsl[1].coerceIn(0.26f, 0.72f)
        hsl[2] = hsl[2].coerceIn(0.72f, 0.86f)
        return Color(ColorUtils.HSLToColor(hsl))
    }

    /**
     * Subtle dark tinted pill fill derived from artwork for selected chips & nav indicator.
     */
    fun pillContainerTint(hasActiveEpisode: Boolean, enabled: Boolean = true): Color {
        if (!hasActiveEpisode || !enabled) return Color.White.copy(alpha = 0.14f)
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(primary.toArgb(), hsl)
        hsl[1] = hsl[1].coerceIn(0.18f, 0.48f)
        hsl[2] = 0.24f
        return Color(ColorUtils.HSLToColor(hsl))
    }

    /**
     * Calm, balanced, low-saturation accent derived from artwork for Player bottom icons
     * (AirPlay, Transcript, Queue) and metadata highlights. Never garish or neon.
     */
    fun calmPlayerAccent(enabled: Boolean = true): Color {
        if (!enabled) return Color(0xFFDCDFE6)
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(accent.toArgb(), hsl)
        hsl[1] = hsl[1].coerceIn(0.16f, 0.42f)
        hsl[2] = hsl[2].coerceIn(0.70f, 0.84f)
        return Color(ColorUtils.HSLToColor(hsl))
    }

    /**
     * Calm, tasteful artwork-tinted fill for Timeline and Volume sliders.
     */
    fun calmControlTrackColor(enabled: Boolean = true): Color {
        if (!enabled) return Color(0xFFE6E8EE)
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(accent.toArgb(), hsl)
        hsl[1] = hsl[1].coerceIn(0.18f, 0.44f)
        hsl[2] = hsl[2].coerceIn(0.68f, 0.82f)
        return Color(ColorUtils.HSLToColor(hsl))
    }

    /**
     * Warm/rich muted backdrop color for the minimal Full Player gradient.
     */
    fun playerGradientTop(): Color {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(primary.toArgb(), hsl)
        hsl[1] = hsl[1].coerceIn(0.14f, 0.42f)
        hsl[2] = hsl[2].coerceIn(0.18f, 0.30f)
        return Color(ColorUtils.HSLToColor(hsl))
    }

    fun playerGradientBottom(): Color {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(secondary.toArgb(), hsl)
        hsl[1] = hsl[1].coerceIn(0.12f, 0.36f)
        hsl[2] = hsl[2].coerceIn(0.09f, 0.17f)
        return Color(ColorUtils.HSLToColor(hsl))
    }
}

private val paletteCache = object : LinkedHashMap<String, ArtworkColors>(24, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ArtworkColors>?): Boolean =
        size > 32
}

suspend fun extractArtworkColors(context: Context, imageUrl: String?): ArtworkColors {
    if (imageUrl.isNullOrBlank()) return ArtworkColors()
    synchronized(paletteCache) {
        paletteCache[imageUrl]?.let { return it }
    }
    return withContext(Dispatchers.IO) {
        try {
            val loader = ImageLoader(context)
            val req = ImageRequest.Builder(context)
                .data(imageUrl)
                .size(96)
                .allowHardware(false)
                .build()
            val result = loader.execute(req)
            val bitmap = (result as? SuccessResult)?.drawable
                ?.let { it as? BitmapDrawable }
                ?.bitmap
                ?: return@withContext ArtworkColors()

            val palette = Palette.from(bitmap).maximumColorCount(8).generate()
            val dominant = palette.dominantSwatch?.rgb ?: 0xFF1F3C63.toInt()
            val muted = palette.mutedSwatch?.rgb ?: palette.vibrantSwatch?.rgb ?: dominant
            val darkMuted = palette.darkMutedSwatch?.rgb ?: palette.darkVibrantSwatch?.rgb ?: dominant
            val lightMuted = palette.lightMutedSwatch?.rgb ?: palette.lightVibrantSwatch?.rgb ?: muted

            val extracted = ArtworkColors(
                primary = darkenForGlassBackdrop(Color(muted), 0.38f),
                secondary = darkenForGlassBackdrop(Color(darkMuted), 0.24f),
                tertiary = darkenForGlassBackdrop(Color(dominant), 0.32f),
                accent = ensureReadableAccent(Color(lightMuted)),
            )
            synchronized(paletteCache) { paletteCache[imageUrl] = extracted }
            extracted
        } catch (_: Exception) {
            ArtworkColors()
        }
    }
}

private fun darkenForGlassBackdrop(color: Color, maxLightness: Float): Color {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(color.toArgb(), hsl)
    hsl[1] = (hsl[1] * 0.92f).coerceIn(0.14f, 0.46f)
    hsl[2] = hsl[2].coerceIn(0.13f, maxLightness)
    return Color(ColorUtils.HSLToColor(hsl))
}

private fun ensureReadableAccent(color: Color): Color {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(color.toArgb(), hsl)
    hsl[1] = hsl[1].coerceIn(0.18f, 0.48f)
    hsl[2] = hsl[2].coerceIn(0.64f, 0.80f)
    return Color(ColorUtils.HSLToColor(hsl))
}
