package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.RemoveDone
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.QueuePlayNext
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.EpisodeEntity
import com.example.ui.glass.LocalAppearanceSettings
import com.example.ui.theme.IcastsAmber
import com.example.ui.theme.IcastsEmerald
import com.example.ui.theme.IcastsHaptics
import com.example.ui.theme.IcastsMotion
import com.example.ui.theme.readableOnAccent
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

enum class EpisodeSwipeAction {
    NONE,
    PLAY_NEXT,
    TOGGLE_PLAYED,
}

/**
 * Pure threshold evaluator for episode row swipe gestures.
 * Positive offsetPx = swiped toward end (Play Next). Negative offsetPx = swiped toward start (secondary action).
 */
fun resolveSwipeAction(offsetPx: Float, thresholdPx: Float): EpisodeSwipeAction {
    val safeThreshold = thresholdPx.coerceAtLeast(1f)
    return when {
        offsetPx >= safeThreshold -> EpisodeSwipeAction.PLAY_NEXT
        offsetPx <= -safeThreshold -> EpisodeSwipeAction.TOGGLE_PLAYED
        else -> EpisodeSwipeAction.NONE
    }
}

private fun applyElasticResistance(rawOffset: Float, thresholdPx: Float): Float {
    val absVal = abs(rawOffset)
    val maxBeforeElastic = thresholdPx * 1.15f
    return if (absVal <= maxBeforeElastic) {
        rawOffset
    } else {
        sign(rawOffset) * (maxBeforeElastic + (absVal - maxBeforeElastic) * 0.24f)
    }
}

/**
 * Wraps any episode row with fluid spring-driven horizontal swipe actions (RTL-aware):
 * - Swipe Right (start→end): Play Next (dynamic cover accent pill)
 * - Swipe Left (end→start): Favourite / Starred (when [onToggleFavourite] is supplied), or Played / Unplayed fallback
 * Uses detectHorizontalDragGestures so LazyColumn vertical scrolling remains effortless.
 */
@Composable
fun SwipeableEpisodeRow(
    episode: EpisodeEntity,
    accent: Color,
    onPlayNext: (() -> Unit)?,
    onTogglePlayed: (() -> Unit)? = null,
    onToggleFavourite: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val hasSecondaryAction = onToggleFavourite != null || onTogglePlayed != null
    if (onPlayNext == null && !hasSecondaryAction) {
        Box(modifier = modifier) { content() }
        return
    }

    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val reduceMotion = LocalAppearanceSettings.current.reduceMotion
    val scope = rememberCoroutineScope()
    val thresholdPx = remember(density) { with(density) { 82.dp.toPx() } }
    val offsetX = remember(episode.id) { Animatable(0f) }
    var lastAction by remember(episode.id) { mutableStateOf(EpisodeSwipeAction.NONE) }

    val rawOffset = offsetX.value
    val logicalOffset = if (isRtl) -rawOffset else rawOffset
    val revealProgress = (abs(rawOffset) / thresholdPx).coerceIn(0f, 1f)
    val isForwardSwipe = logicalOffset > 0f
    val forwardInk = remember(accent) { readableOnAccent(accent) }
    val useFavourite = onToggleFavourite != null
    val secondaryBg = if (useFavourite) {
        if (episode.isFavourite) Color(0xFF2B2214) else Color(0xFF33270F)
    } else {
        if (episode.isPlayed) Color(0xFF2B2320) else Color(0xFF173127)
    }
    val secondaryAccent = if (useFavourite) {
        IcastsAmber
    } else {
        if (episode.isPlayed) Color(0xFFF3B88C) else IcastsEmerald
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp)),
    ) {
        // Revealed background action surface
        if (abs(rawOffset) > 2f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        if (isForwardSwipe) accent.copy(alpha = (0.28f + revealProgress * 0.72f).coerceIn(0f, 1f))
                        else secondaryBg.copy(alpha = (0.44f + revealProgress * 0.56f).coerceIn(0f, 1f))
                    )
                    .padding(horizontal = 20.dp),
                contentAlignment = if (isForwardSwipe) Alignment.CenterStart else Alignment.CenterEnd,
            ) {
                if (isForwardSwipe && onPlayNext != null) {
                    val scale = 0.84f + (revealProgress * 0.16f)
                    Row(
                        modifier = Modifier.graphicsLayer {
                            alpha = (0.35f + revealProgress * 0.65f).coerceIn(0f, 1f)
                            scaleX = scale
                            scaleY = scale
                        },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.QueuePlayNext,
                            contentDescription = "Play next",
                            tint = if (revealProgress > 0.6f) forwardInk else Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "Play Next",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (revealProgress > 0.6f) forwardInk else Color.White,
                        )
                    }
                } else if (!isForwardSwipe && hasSecondaryAction) {
                    val scale = 0.84f + (revealProgress * 0.16f)
                    Row(
                        modifier = Modifier.graphicsLayer {
                            alpha = (0.35f + revealProgress * 0.65f).coerceIn(0f, 1f)
                            scaleX = scale
                            scaleY = scale
                        },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (useFavourite) {
                            Text(
                                text = if (episode.isFavourite) "Unstar" else "Favourite",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = secondaryAccent,
                            )
                            Icon(
                                painter = painterResource(
                                    if (episode.isFavourite) R.drawable.ic_sf_star else R.drawable.ic_sf_star_fill
                                ),
                                contentDescription = if (episode.isFavourite) "Remove from favourites" else "Add to favourites",
                                tint = secondaryAccent,
                                modifier = Modifier.size(19.dp),
                            )
                        } else {
                            Text(
                                text = if (episode.isPlayed) "Unplayed" else "Played",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = secondaryAccent,
                            )
                            Icon(
                                imageVector = if (episode.isPlayed) Icons.Outlined.RemoveDone else Icons.Rounded.Check,
                                contentDescription = if (episode.isPlayed) "Mark as unplayed" else "Mark as played",
                                tint = secondaryAccent,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }

        // Foreground draggable content row
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(rawOffset.roundToInt(), 0) }
                .pointerInput(episode.id, isRtl, onPlayNext != null, onToggleFavourite != null, onTogglePlayed != null) {
                    detectHorizontalDragGestures(
                        onDragStart = {
                            lastAction = EpisodeSwipeAction.NONE
                        },
                        onDragCancel = {
                            lastAction = EpisodeSwipeAction.NONE
                            scope.launch {
                                if (reduceMotion) offsetX.snapTo(0f)
                                else offsetX.animateTo(0f, IcastsMotion.iosSnapSpring())
                            }
                        },
                        onDragEnd = {
                            val currentLogical = if (isRtl) -offsetX.value else offsetX.value
                            val committed = resolveSwipeAction(currentLogical, thresholdPx)
                            when (committed) {
                                EpisodeSwipeAction.PLAY_NEXT -> if (onPlayNext != null) {
                                    IcastsHaptics.confirm(haptics)
                                    onPlayNext()
                                }
                                EpisodeSwipeAction.TOGGLE_PLAYED -> {
                                    if (onToggleFavourite != null) {
                                        IcastsHaptics.confirm(haptics)
                                        onToggleFavourite()
                                    } else if (onTogglePlayed != null) {
                                        IcastsHaptics.confirm(haptics)
                                        onTogglePlayed()
                                    }
                                }
                                EpisodeSwipeAction.NONE -> Unit
                            }
                            lastAction = EpisodeSwipeAction.NONE
                            scope.launch {
                                if (reduceMotion) offsetX.snapTo(0f)
                                else offsetX.animateTo(0f, IcastsMotion.iosSnapSpring())
                            }
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            val candidate = offsetX.value + dragAmount
                            val logicalCandidate = if (isRtl) -candidate else candidate
                            val allowForward = onPlayNext != null
                            val allowSecondary = hasSecondaryAction
                            val clampedLogical = when {
                                logicalCandidate > 0f && !allowForward -> 0f
                                logicalCandidate < 0f && !allowSecondary -> 0f
                                else -> logicalCandidate
                            }
                            val resistedLogical = applyElasticResistance(clampedLogical, thresholdPx)
                            val resistedPhysical = if (isRtl) -resistedLogical else resistedLogical
                            if (abs(dragAmount) > 0.25f) {
                                change.consume()
                            }
                            scope.launch { offsetX.snapTo(resistedPhysical) }
                            val currentAction = resolveSwipeAction(resistedLogical, thresholdPx)
                            if (currentAction != lastAction && currentAction != EpisodeSwipeAction.NONE) {
                                IcastsHaptics.tick(haptics)
                            }
                            lastAction = currentAction
                        },
                    )
                },
        ) {
            content()
        }
    }
}
