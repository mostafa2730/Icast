package com.example.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.unit.IntOffset

/**
 * Centralized fluid iOS-like spring physics tokens and semantic haptic cues for icasts.
 * Keeps motion cohesive across tabs, cards, overlays, Glass Lens, and scroll morphs.
 */
object IcastsMotion {
    // Fluid, responsive, softly damped iOS-style springs
    const val InteractiveDamping = 0.86f
    const val InteractiveStiffness = 560f

    const val OverlayDamping = 0.80f
    const val OverlayStiffness = 380f

    const val SnapDamping = 0.72f
    const val SnapStiffness = 460f

    const val MorphDamping = 0.84f
    const val MorphStiffness = 320f

    fun <T> iosInteractiveSpring() = spring<T>(
        dampingRatio = InteractiveDamping,
        stiffness = InteractiveStiffness,
    )

    fun <T> iosOverlaySpring() = spring<T>(
        dampingRatio = OverlayDamping,
        stiffness = OverlayStiffness,
    )

    fun <T> iosSnapSpring() = spring<T>(
        dampingRatio = SnapDamping,
        stiffness = SnapStiffness,
    )

    fun <T> iosMorphSpring() = spring<T>(
        dampingRatio = MorphDamping,
        stiffness = MorphStiffness,
    )

    fun <T> iosCoverMorphSpring() = spring<T>(
        dampingRatio = 0.88f,
        stiffness = 340f,
    )

    fun <T> iosLensSpring() = spring<T>(
        dampingRatio = 0.78f,
        stiffness = 440f,
    )

    fun iosIntOffsetSpring() = spring<IntOffset>(
        dampingRatio = OverlayDamping,
        stiffness = OverlayStiffness,
    )

    fun <T> iosBouncySpring() = spring<T>(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = 420f,
    )
}

/**
 * Tactile spring press scale modifier for interactive buttons, pills, and cards.
 */
@Composable
fun Modifier.iosPressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.94f,
    reduceMotion: Boolean = false,
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) pressedScale else 1f,
        animationSpec = IcastsMotion.iosSnapSpring(),
        label = "ios_press_scale",
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Semantic haptic feedback cues used consistently across drags, snaps, and taps.
 */
object IcastsHaptics {
    fun tick(haptics: HapticFeedback) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    fun confirm(haptics: HapticFeedback) {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }
}

/**
 * Picks crisp dark or white text ink for readable contrast over any dynamic artwork pill fill.
 */
fun readableOnAccent(accent: Color): Color =
    if (accent.luminance() > 0.48f) Color(0xFF0A0C0F) else Color.White

/**
 * Incrementally clamps the continuous bottom-chrome collapse progress (0f = expanded, 1f = collapsed)
 * directly from vertical scroll consumption deltas (negative dy = scrolling down into content).
 */
fun clampCollapseFraction(
    current: Float,
    consumedDeltaY: Float,
    collapseRangePx: Float = 180f,
): Float {
    val safeRange = collapseRangePx.coerceAtLeast(1f)
    return (current - (consumedDeltaY / safeRange)).coerceIn(0f, 1f)
}

/**
 * Resolves the resting endpoint (0f or 1f) when a scroll fling ends, favoring velocity intent
 * before falling back to nearest midpoint.
 */
fun settleCollapseTarget(
    currentFraction: Float,
    velocityY: Float,
): Float = when {
    velocityY < -420f -> 1f
    velocityY > 420f -> 0f
    currentFraction >= 0.45f -> 1f
    else -> 0f
}
