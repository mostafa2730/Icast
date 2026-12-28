package com.example.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.GlassPreset
import com.example.data.local.MiniPlayerStyle
import com.example.player.PlayerUiState
import com.example.ui.components.ExplicitMiniBadge
import com.example.ui.components.PodcastArtwork
import com.example.ui.glass.LiveMeshGradientBackground
import com.example.ui.glass.LocalAppearanceSettings
import com.example.ui.glass.icastsGlass
import com.example.ui.theme.ArtworkColors
import com.example.ui.theme.IcastsHaptics
import com.example.ui.theme.IcastsMotion
import com.example.ui.theme.IcastsTextPrimary
import com.example.ui.theme.iosPressScale
import com.kyant.backdrop.Backdrop
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedRectangle

@Composable
fun MiniPlayerBar(
    playerState: PlayerUiState,
    artworkColors: ArtworkColors,
    backdrop: Backdrop?,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit = {},
    onArtworkClick: ((Rect?) -> Unit)? = null,
    onExpandDragProgress: (Float) -> Unit = {},
    onExpandDragFinish: (Boolean) -> Unit = {},
    onArtworkBoundsChanged: (Rect) -> Unit = {},
    hideArtworkForHeroMorph: Boolean = false,
    collapseFraction: Float = 0f,
    modifier: Modifier = Modifier,
) {
    val episode = playerState.currentEpisode ?: return
    val settings = LocalAppearanceSettings.current
    val haptics = LocalHapticFeedback.current
    val capsuleShape = Capsule()
    var artworkBounds by remember { mutableStateOf<Rect?>(null) }

    val cf = collapseFraction.coerceIn(0f, 1f)
    val barHeight = lerp(62.dp, 54.dp, cf)
    val artworkSize = lerp(44.dp, 38.dp, cf)
    val artworkCorner = lerp(12.dp, 10.5.dp, cf)
    val nextAlpha = (1f - cf * 2.1f).coerceIn(0f, 1f)

    val playInteraction = remember { MutableInteractionSource() }
    val nextInteraction = remember { MutableInteractionSource() }

    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    var isVerticalDragging by remember { mutableStateOf(false) }

    val animatedOffsetX by animateFloatAsState(
        targetValue = dragOffsetX.coerceIn(-110f, 110f),
        animationSpec = IcastsMotion.iosInteractiveSpring(),
        label = "mini_drag_x",
    )
    val subtleLiftY by animateFloatAsState(
        targetValue = if (isVerticalDragging) (dragOffsetY * 0.08f).coerceIn(-14f, 6f) else 0f,
        animationSpec = IcastsMotion.iosInteractiveSpring(),
        label = "mini_subtle_lift",
    )

    val warmTint = if (settings.dynamicArtworkColors) {
        artworkColors.playerGradientTop()
    } else {
        settings.glassTint.color
    }
    val blurDp = (30f + settings.blurIntensity * 22f).dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(barHeight)
            .graphicsLayer {
                translationY = subtleLiftY
                translationX = animatedOffsetX
            }
            .testTag("mini_player_bar")
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = {
                        isVerticalDragging = true
                        dragOffsetY = 0f
                    },
                    onDragEnd = {
                        val shouldExpand = dragOffsetY < -64f
                        if (shouldExpand) {
                            IcastsHaptics.confirm(haptics)
                        }
                        isVerticalDragging = false
                        dragOffsetY = 0f
                        onExpandDragFinish(shouldExpand)
                    },
                    onDragCancel = {
                        isVerticalDragging = false
                        dragOffsetY = 0f
                        onExpandDragFinish(false)
                    },
                    onVerticalDrag = { _, delta ->
                        dragOffsetY = (dragOffsetY + delta).coerceIn(-460f, 24f)
                        val progress = ((-dragOffsetY) / 360f).coerceIn(0f, 1f)
                        onExpandDragProgress(progress)
                    },
                )
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        when {
                            dragOffsetX < -85f -> {
                                IcastsHaptics.confirm(haptics)
                                onSkipNext()
                            }
                            dragOffsetX > 85f -> {
                                IcastsHaptics.confirm(haptics)
                                onSkipPrevious()
                            }
                        }
                        dragOffsetX = 0f
                    },
                    onDragCancel = { dragOffsetX = 0f },
                    onHorizontalDrag = { _, delta ->
                        dragOffsetX += delta
                    },
                )
            }
            .then(
                when (settings.miniPlayerStyle) {
                    MiniPlayerStyle.DEFAULT_BLUR -> Modifier.icastsGlass(
                        backdrop = backdrop,
                        shape = capsuleShape,
                        preset = GlassPreset.FLOATING,
                        customTint = warmTint.copy(alpha = 0.90f),
                        overrideBlurDp = blurDp,
                        overrideTintAlpha = 0.50f,
                    )
                    MiniPlayerStyle.TRANSPARENT_GLASS -> Modifier.icastsGlass(
                        backdrop = backdrop,
                        shape = capsuleShape,
                        preset = GlassPreset.CLEAR,
                        customTint = warmTint,
                        overrideBlurDp = (22f + settings.blurIntensity * 14f).dp,
                        overrideTintAlpha = 0.28f,
                    )
                    MiniPlayerStyle.ALBUM_GRADIENT -> Modifier
                        .clip(capsuleShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    artworkColors.playerGradientTop().copy(alpha = 0.94f),
                                    artworkColors.playerGradientBottom().copy(alpha = 0.94f),
                                )
                            )
                        )
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.White.copy(alpha = 0.14f),
                                0.55f to Color.Transparent,
                            )
                        )
                        .border(
                            width = 0.85.dp,
                            brush = Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.42f),
                                    Color.White.copy(alpha = 0.12f),
                                    Color.White.copy(alpha = 0.24f),
                                )
                            ),
                            shape = capsuleShape,
                        )
                    MiniPlayerStyle.LIVE_MESH_GRADIENT -> Modifier
                        .clip(capsuleShape)
                        .border(
                            width = 0.85.dp,
                            brush = Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.44f),
                                    Color.White.copy(alpha = 0.14f),
                                    Color.White.copy(alpha = 0.26f),
                                )
                            ),
                            shape = capsuleShape,
                        )
                    MiniPlayerStyle.SOLID_COLOR -> Modifier
                        .clip(capsuleShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xFF1A1D26),
                                    Color(0xFF12141A),
                                )
                            )
                        )
                        .border(
                            width = 0.8.dp,
                            brush = Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.28f),
                                    Color.White.copy(alpha = 0.08f),
                                    Color.White.copy(alpha = 0.16f),
                                )
                            ),
                            shape = capsuleShape,
                        )
                }
            )
            .clickable(onClick = onExpand),
    ) {
        if (settings.miniPlayerStyle == MiniPlayerStyle.LIVE_MESH_GRADIENT) {
            LiveMeshGradientBackground(
                colors = artworkColors,
                animate = settings.gradientAnimation && !settings.reduceMotion && !settings.batterySaverOptimization,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(capsuleShape),
            )
        }

        // Subtle swipe skip affordance reveal on edges
        if (animatedOffsetX > 28f) {
            Icon(
                painter = painterResource(R.drawable.ic_sf_backward_fill),
                contentDescription = null,
                tint = Color.White.copy(alpha = ((animatedOffsetX - 28f) / 60f).coerceIn(0f, 0.78f)),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 12.dp)
                    .size(20.dp),
            )
        } else if (animatedOffsetX < -28f) {
            Icon(
                painter = painterResource(R.drawable.ic_sf_forward_fill),
                contentDescription = null,
                tint = Color.White.copy(alpha = ((-animatedOffsetX - 28f) / 60f).coerceIn(0f, 0.78f)),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 12.dp)
                    .size(20.dp),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = lerp(9.dp, 8.dp, cf), end = lerp(6.dp, 4.dp, cf)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(lerp(11.dp, 9.dp, cf)),
        ) {
            AnimatedContent(
                targetState = episode,
                contentKey = { it.id },
                transitionSpec = {
                    if (settings.reduceMotion) {
                        fadeIn(tween(1)) togetherWith fadeOut(tween(1))
                    } else {
                        (fadeIn(tween(220)) + scaleIn(tween(220), initialScale = 0.94f)) togetherWith
                            fadeOut(tween(160))
                    }
                },
                label = "mini_player_episode_transition",
                modifier = Modifier.weight(1f),
            ) { ep ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(lerp(11.dp, 9.dp, cf)),
                ) {
                    PodcastArtwork(
                        url = ep.artworkUrl,
                        contentDescription = ep.title,
                        cornerRadius = artworkCorner,
                        modifier = Modifier
                            .size(artworkSize)
                            .onGloballyPositioned { coords ->
                                val b = coords.boundsInWindow()
                                artworkBounds = b
                                onArtworkBoundsChanged(b)
                            }
                            .graphicsLayer {
                                alpha = if (hideArtworkForHeroMorph) 0f else 1f
                            }
                            .border(0.5.dp, Color.White.copy(alpha = 0.18f), RoundedRectangle(artworkCorner))
                            .then(
                                if (onArtworkClick != null) Modifier.clickable { onArtworkClick(artworkBounds) }
                                else Modifier
                            ),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(if (cf > 0.5f) 1.dp else 2.dp),
                    ) {
                        Text(
                            text = ep.title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = (15.5f - cf * 1.8f).sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = IcastsTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            if (ep.explicit) {
                                ExplicitMiniBadge()
                            }
                            Text(
                                text = ep.podcastTitle,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = (13f - cf * 1.5f).sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = Color.White.copy(alpha = 0.76f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .iosPressScale(playInteraction, pressedScale = 0.84f, reduceMotion = settings.reduceMotion)
                    .testTag("mini_player_play_pause")
                    .clickable(
                        interactionSource = playInteraction,
                        indication = null,
                        onClick = {
                            IcastsHaptics.tick(haptics)
                            onTogglePlayPause()
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (playerState.isBuffering) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.2.dp,
                        modifier = Modifier.size(lerp(22.dp, 19.dp, cf)),
                    )
                } else {
                    Icon(
                        painter = painterResource(
                            if (playerState.isPlaying) R.drawable.ic_sf_pause_fill else R.drawable.ic_sf_play_fill
                        ),
                        contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                        tint = Color.White,
                        modifier = Modifier.size(lerp(24.dp, 21.dp, cf)),
                    )
                }
            }
            if (nextAlpha > 0.02f) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .iosPressScale(nextInteraction, pressedScale = 0.84f, reduceMotion = settings.reduceMotion)
                        .graphicsLayer {
                            alpha = nextAlpha
                            scaleX = nextAlpha
                            scaleY = nextAlpha
                        }
                        .testTag("mini_player_next")
                        .clickable(
                            interactionSource = nextInteraction,
                            indication = null,
                            onClick = {
                                IcastsHaptics.tick(haptics)
                                onSkipNext()
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_sf_forward_fill),
                        contentDescription = "Next episode",
                        tint = Color.White,
                        modifier = Modifier.size(23.dp),
                    )
                }
            }
        }

        // Ultra-subtle inset progress hairline along the bottom curve (quiet like BitChord reference)
        val progress = if (playerState.durationMs > 0L) {
            (playerState.positionMs.toFloat() / playerState.durationMs.toFloat()).coerceIn(0f, 1f)
        } else 0f
        if (progress > 0f && nextAlpha > 0.1f) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 26.dp)
                    .height(1.5.dp)
                    .graphicsLayer { alpha = nextAlpha * 0.55f }
                    .clip(Capsule())
                    .background(Color.White.copy(alpha = 0.12f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(1.5.dp)
                        .clip(Capsule())
                        .background(artworkColors.calmControlTrackColor(settings.dynamicArtworkColors).copy(alpha = 0.85f)),
                )
            }
        }
    }
}
