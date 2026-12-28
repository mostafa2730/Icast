package com.example.player

import kotlin.math.roundToInt

/**
 * Real podcast-tuned 5-band Equalizer presets applied via android.media.audiofx.Equalizer.
 * Values are normalized in range -1.0f..1.0f (where 1.0f maps to +6 dB or the device band max).
 */
enum class AudioEqPreset(
    val label: String,
    val description: String,
    val normalizedBands: List<Float>,
) {
    FLAT(
        label = "Flat",
        description = "Balanced studio output",
        normalizedBands = listOf(0f, 0f, 0f, 0f, 0f),
    ),
    VOICE_CLARITY(
        label = "Voice Clarity",
        description = "Tight lows, crisp speech mids",
        normalizedBands = listOf(-0.35f, 0.10f, 0.65f, 0.50f, 0.15f),
    ),
    PODCAST_WARM(
        label = "Warm",
        description = "Full radio host tone",
        normalizedBands = listOf(0.40f, 0.35f, 0.15f, -0.05f, -0.15f),
    ),
    BASS_BOOST(
        label = "Bass Boost",
        description = "Deeper low-end presence",
        normalizedBands = listOf(0.75f, 0.45f, 0f, -0.10f, -0.05f),
    ),
    TREBLE_LIFT(
        label = "Treble Lift",
        description = "Airy detail & articulation",
        normalizedBands = listOf(-0.15f, -0.05f, 0.15f, 0.55f, 0.70f),
    ),
    LATE_NIGHT(
        label = "Late Night",
        description = "Soft rumble, easy dialogue",
        normalizedBands = listOf(-0.55f, -0.10f, 0.45f, 0.30f, -0.25f),
    ),
}

enum class LoudnessBoostLevel(
    val label: String,
    val gainMb: Int,
) {
    OFF("Off", 0),
    SUBTLE("+4 dB", 400),
    STRONG("+6.5 dB", 650),
    MAX("+9 dB", 900);

    companion object {
        fun fromGainMb(gainMb: Int): LoudnessBoostLevel =
            entries.minByOrNull { kotlin.math.abs(it.gainMb - gainMb) } ?: OFF
    }
}

/**
 * Pure helper mapping a 5-band normalized EQ curve onto any device equalizer band count
 * and clamping strictly to the hardware [minLevelMb, maxLevelMb] range.
 */
fun mapPresetBandLevels(
    preset: AudioEqPreset,
    bandCount: Int,
    minLevelMb: Short,
    maxLevelMb: Short,
): List<Short> {
    if (bandCount <= 0) return emptyList()
    val curve = preset.normalizedBands
    val safeMaxPositive = maxLevelMb.toInt().coerceAtMost(800)
    val safeMaxNegative = minLevelMb.toInt().coerceAtLeast(-800)

    return List(bandCount) { bandIndex ->
        val t = if (bandCount == 1) 0.5f else bandIndex.toFloat() / (bandCount - 1).toFloat()
        val pos = t * (curve.size - 1)
        val lo = pos.toInt().coerceIn(0, curve.lastIndex)
        val hi = (lo + 1).coerceIn(0, curve.lastIndex)
        val frac = pos - lo
        val interpolated = curve[lo] + (curve[hi] - curve[lo]) * frac
        val targetMb = if (interpolated >= 0f) {
            (interpolated * safeMaxPositive).roundToInt()
        } else {
            (-interpolated * safeMaxNegative).roundToInt()
        }
        targetMb.coerceIn(minLevelMb.toInt(), maxLevelMb.toInt()).toShort()
    }
}
