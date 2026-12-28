package com.example.ui.player

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.QueueMusic
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.model.EpisodeEntity
import com.example.data.model.PodcastExpansionHelpers
import com.example.ui.components.PodcastArtwork
import com.example.ui.components.formatDurationShort
import com.example.ui.glass.EmptyGlassState
import com.example.ui.glass.LocalAppearanceSettings
import com.example.ui.theme.IcastsHaptics
import com.example.ui.theme.IcastsMotion
import com.example.ui.theme.IcastsRose
import com.example.ui.theme.IcastsTextPrimary
import com.example.ui.theme.IcastsTextSecondary
import com.example.data.local.GlassPreset
import com.example.ui.glass.icastsGlass
import com.example.ui.theme.iosPressScale
import com.kyant.backdrop.Backdrop

/**
 * Playing Next queue view modeled directly after uploaded reference (NexaMusic_862d1bf8):
 * - 4 rounded pill toggles across the top (Shuffle, Repeat, Voice Boost, Speed)
 * - "Playing Next" header + subtitle ("From Queue • N episodes") + Clear + circular Lock button
 * - Sleek rows with active row highlight + animated equalizer bars + trailing "..." Context Menu
 * - Drag-to-reorder enabled when unlocked
 * - Compact "Up Next" preview strip anchored at the bottom
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueView(
    currentEpisode: EpisodeEntity?,
    queue: List<EpisodeEntity>,
    currentPositionMs: Long = 0L,
    isPlaying: Boolean = true,
    shuffleEnabled: Boolean,
    repeatEnabled: Boolean,
    voiceBoostEnabled: Boolean = false,
    playbackSpeed: Float,
    dynamicAccent: Color = Color.White,
    backdrop: Backdrop? = null,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onToggleVoiceBoost: () -> Unit = {},
    onOpenSpeed: () -> Unit,
    onSelectEpisode: (EpisodeEntity) -> Unit,
    onEpisodeMore: (EpisodeEntity) -> Unit = {},
    onMoveItem: (Int, Int) -> Unit,
    onRemoveItem: (String) -> Unit,
    onSwipeRemoveItem: ((EpisodeEntity, Int) -> Unit)? = null,
    onClearQueue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var queueLocked by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var draggedId by remember { mutableStateOf<String?>(null) }
    var dragDeltaPx by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    val itemSpacingPx = remember(density) { with(density) { 8.dp.toPx() } }
    var measuredRowPitchPx by remember(density) { mutableFloatStateOf(with(density) { 74.dp.toPx() }) }
    val currentQueue by rememberUpdatedState(queue)
    val currentOnMoveItem by rememberUpdatedState(onMoveItem)
    val haptics = LocalHapticFeedback.current
    val reduceMotion = LocalAppearanceSettings.current.reduceMotion

    val totalRemainingMs = remember(queue, currentEpisode?.id, currentPositionMs) {
        PodcastExpansionHelpers.computeQueueRemainingMs(
            episodes = queue,
            currentEpisodeId = currentEpisode?.id,
            currentPositionMs = currentPositionMs,
        )
    }

    val nextEpisode = remember(queue, currentEpisode) {
        val currentIdx = queue.indexOfFirst { it.id == currentEpisode?.id }
        if (currentIdx >= 0 && currentIdx + 1 < queue.size) queue[currentIdx + 1]
        else queue.firstOrNull { it.id != currentEpisode?.id }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("queue_view"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 4 rounded pill toggles across top (Shuffle, Repeat, Voice Boost, Speed)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            QueueModePillRes(
                iconRes = R.drawable.ic_sf_shuffle,
                contentDescription = "Shuffle",
                active = shuffleEnabled,
                accent = dynamicAccent,
                backdrop = backdrop,
                onClick = onToggleShuffle,
                modifier = Modifier.weight(1f),
            )
            QueueModePillRes(
                iconRes = R.drawable.ic_sf_repeat,
                contentDescription = "Repeat episode",
                active = repeatEnabled,
                accent = dynamicAccent,
                backdrop = backdrop,
                onClick = onToggleRepeat,
                modifier = Modifier.weight(1f),
            )
            QueueModePill(
                icon = Icons.Outlined.GraphicEq,
                contentDescription = "Voice Boost",
                active = voiceBoostEnabled,
                accent = dynamicAccent,
                backdrop = backdrop,
                onClick = onToggleVoiceBoost,
                modifier = Modifier.weight(1f),
            )
            QueueModePill(
                icon = Icons.Rounded.Speed,
                contentDescription = "Playback speed ${playbackSpeed}x",
                active = playbackSpeed != 1f,
                accent = dynamicAccent,
                backdrop = backdrop,
                onClick = onOpenSpeed,
                modifier = Modifier.weight(1f),
            )
        }

        // Playing Next header + Clear + circular Lock/Unlock toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Playing Next",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    color = IcastsTextPrimary,
                )
                val durationSuffix = if (totalRemainingMs > 0L) " • ${formatDurationShort(totalRemainingMs)} left" else ""
                Text(
                    text = if (queueLocked) {
                        "${queue.size} episodes$durationSuffix"
                    } else {
                        "Unlocked • Drag handles to reorder"
                    },
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = Color.White.copy(alpha = 0.68f),
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (queue.isNotEmpty()) {
                    val clearInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .iosPressScale(clearInteraction, pressedScale = 0.92f, reduceMotion = reduceMotion)
                            .clickable(interactionSource = clearInteraction, indication = null) {
                                IcastsHaptics.tick(haptics)
                                showClearConfirm = true
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Clear",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White.copy(alpha = 0.88f),
                            modifier = Modifier
                                .icastsGlass(
                                    backdrop = backdrop,
                                    shape = RoundedCornerShape(50),
                                    preset = GlassPreset.CLEAR,
                                    customTint = Color.White,
                                    overrideTintAlpha = 0.14f,
                                    useAmbientHighlight = true,
                                    enableLens = false,
                                )
                                .padding(horizontal = 13.dp, vertical = 7.dp),
                        )
                    }
                }
                val lockInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .iosPressScale(lockInteraction, pressedScale = 0.90f, reduceMotion = reduceMotion)
                        .testTag("queue_lock_toggle")
                        .clickable(
                            interactionSource = lockInteraction,
                            indication = null,
                        ) {
                            IcastsHaptics.confirm(haptics)
                            queueLocked = !queueLocked
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .icastsGlass(
                                backdrop = backdrop,
                                shape = CircleShape,
                                preset = GlassPreset.INTERACTIVE,
                                customTint = if (!queueLocked) dynamicAccent else Color.White,
                                overrideTintAlpha = if (!queueLocked) 0.24f else 0.14f,
                                enableLens = true,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (queueLocked) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                            contentDescription = if (queueLocked) "Unlock queue to reorder" else "Lock queue order",
                            tint = if (!queueLocked) dynamicAccent else Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        if (queue.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                EmptyGlassState(
                    icon = Icons.Outlined.QueueMusic,
                    title = "Queue is empty",
                    subtitle = "Add episodes from Home, Library, or any podcast page to build your listening queue.",
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
                itemsIndexed(queue, key = { _, ep -> ep.id }) { index, ep ->
                    val isCurrent = ep.id == currentEpisode?.id
                    val isDragged = draggedId == ep.id
                    val liftedScale by animateFloatAsState(
                        targetValue = if (isDragged) 1.035f else 1f,
                        animationSpec = IcastsMotion.iosSnapSpring(),
                        label = "queue_drag_scale",
                    )
                    val visualTranslationY by animateFloatAsState(
                        targetValue = if (isDragged) dragDeltaPx else 0f,
                        animationSpec = if (isDragged || reduceMotion) snap() else IcastsMotion.iosInteractiveSpring(),
                        label = "queue_drag_translation",
                    )

                    val dismissState = rememberSwipeToDismissBoxState(
                        confirmValueChange = { value ->
                            if (value == SwipeToDismissBoxValue.EndToStart && !isCurrent) {
                                IcastsHaptics.confirm(haptics)
                                if (onSwipeRemoveItem != null) {
                                    onSwipeRemoveItem(ep, index)
                                } else {
                                    onRemoveItem(ep.id)
                                }
                                true
                            } else {
                                false
                            }
                        }
                    )

                    SwipeToDismissBox(
                        state = dismissState,
                        enableDismissFromStartToEnd = false,
                        enableDismissFromEndToStart = !isCurrent && !isDragged,
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (isDragged) Modifier else Modifier.animateItem(placementSpec = IcastsMotion.iosIntOffsetSpring()))
                            .zIndex(if (isDragged) 2f else 0f),
                        backgroundContent = {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(IcastsRose.copy(alpha = 0.88f))
                                    .padding(horizontal = 20.dp),
                                contentAlignment = Alignment.CenterEnd,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Remove from queue",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onSizeChanged { size ->
                                    if (size.height > 0) {
                                        measuredRowPitchPx = size.height.toFloat() + itemSpacingPx
                                    }
                                }
                                .graphicsLayer {
                                    translationY = visualTranslationY
                                    scaleX = liftedScale
                                    scaleY = liftedScale
                                    shadowElevation = if (isDragged) 20f else 0f
                                }
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    when {
                                        isDragged -> Color.White.copy(alpha = 0.22f)
                                        isCurrent -> Color.White.copy(alpha = 0.14f)
                                        else -> Color.White.copy(alpha = 0.08f)
                                    }
                                )
                                .background(
                                    Brush.verticalGradient(
                                        0.0f to Color.White.copy(alpha = if (isDragged || isCurrent) 0.10f else 0.05f),
                                        0.6f to Color.Transparent,
                                    )
                                )
                                .border(
                                    width = if (isDragged || isCurrent) 0.9.dp else 0.6.dp,
                                    brush = when {
                                        isDragged -> Brush.verticalGradient(
                                            listOf(dynamicAccent.copy(alpha = 0.85f), Color.White.copy(alpha = 0.22f))
                                        )
                                        isCurrent -> Brush.verticalGradient(
                                            listOf(Color.White.copy(alpha = 0.34f), Color.White.copy(alpha = 0.12f))
                                        )
                                        else -> Brush.verticalGradient(
                                            listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.05f))
                                        )
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                )
                                .clickable { onSelectEpisode(ep) }
                                .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(modifier = Modifier.size(48.dp)) {
                                PodcastArtwork(
                                    url = ep.artworkUrl,
                                    contentDescription = ep.title,
                                    cornerRadius = 11.dp,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                if (isCurrent) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(Color.Black.copy(alpha = 0.45f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        AnimatedEqualizerBars(
                                            playing = isPlaying,
                                            color = dynamicAccent,
                                        )
                                    }
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = ep.title,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                                    ),
                                    color = if (isCurrent) dynamicAccent else IcastsTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val durText = if (ep.durationMs > 0L) " • ${formatDurationShort(ep.durationMs)}" else ""
                                Text(
                                    text = if (isCurrent) "Now Playing • ${ep.podcastTitle}" else "${ep.podcastTitle}$durText",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = IcastsTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (!queueLocked) {
                                var activeDragIndex by remember(ep.id) { mutableIntStateOf(-1) }
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .pointerInput(ep.id, queueLocked) {
                                            detectVerticalDragGestures(
                                                onDragStart = {
                                                    IcastsHaptics.confirm(haptics)
                                                    activeDragIndex = currentQueue.indexOfFirst { it.id == ep.id }
                                                    draggedId = ep.id
                                                    dragDeltaPx = 0f
                                                },
                                                onDragCancel = {
                                                    draggedId = null
                                                    dragDeltaPx = 0f
                                                    activeDragIndex = -1
                                                },
                                                onDragEnd = {
                                                    draggedId = null
                                                    dragDeltaPx = 0f
                                                    activeDragIndex = -1
                                                },
                                                onVerticalDrag = { change, delta ->
                                                    change.consume()
                                                    dragDeltaPx += delta
                                                    val list = currentQueue
                                                    if (activeDragIndex !in list.indices) {
                                                        activeDragIndex = list.indexOfFirst { it.id == ep.id }
                                                    }
                                                    val step = measuredRowPitchPx.coerceAtLeast(1f)
                                                    val threshold = step * 0.52f
                                                    while (dragDeltaPx > threshold && activeDragIndex in 0 until list.lastIndex) {
                                                        currentOnMoveItem(activeDragIndex, activeDragIndex + 1)
                                                        dragDeltaPx -= step
                                                        activeDragIndex += 1
                                                        IcastsHaptics.tick(haptics)
                                                    }
                                                    while (dragDeltaPx < -threshold && activeDragIndex in 1..list.lastIndex) {
                                                        currentOnMoveItem(activeDragIndex, activeDragIndex - 1)
                                                        dragDeltaPx += step
                                                        activeDragIndex -= 1
                                                        IcastsHaptics.tick(haptics)
                                                    }
                                                },
                                            )
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DragHandle,
                                        contentDescription = "Drag to reorder",
                                        tint = if (isDragged) dynamicAccent else Color.White.copy(alpha = 0.72f),
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable { onEpisodeMore(ep) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_sf_ellipsis),
                                        contentDescription = "Episode options",
                                        tint = Color.White.copy(alpha = 0.74f),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Compact Up Next mini preview strip at bottom matching reference
            if (nextEpisode != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                        .icastsGlass(
                            backdrop = backdrop,
                            shape = RoundedCornerShape(14.dp),
                            preset = GlassPreset.CLEAR,
                            customTint = Color.White,
                            overrideTintAlpha = 0.12f,
                            useAmbientHighlight = true,
                            enableLens = false,
                        )
                        .clickable { onSelectEpisode(nextEpisode) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "UP NEXT",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp,
                        ),
                        color = dynamicAccent,
                    )
                    Text(
                        text = nextEpisode.title,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = Color(0xFF1C1C1E),
            titleContentColor = IcastsTextPrimary,
            textContentColor = IcastsTextSecondary,
            title = { Text("Clear Queue?") },
            text = { Text("Remove all ${queue.size} episodes from your Playing Next queue?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        IcastsHaptics.confirm(haptics)
                        showClearConfirm = false
                        onClearQueue()
                    }
                ) {
                    Text("Clear Queue", color = IcastsRose, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Cancel", color = Color.White)
                }
            },
        )
    }
}

@Composable
private fun AnimatedEqualizerBars(
    playing: Boolean,
    color: Color,
) {
    val transition = rememberInfiniteTransition(label = "eq_bars")
    val bar1 by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse),
        label = "eq_1",
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 0.30f,
        animationSpec = infiniteRepeatable(tween(340, easing = LinearEasing), RepeatMode.Reverse),
        label = "eq_2",
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(490, easing = LinearEasing), RepeatMode.Reverse),
        label = "eq_3",
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.height(18.dp),
    ) {
        listOf(bar1, bar2, bar3).forEach { frac ->
            val h = if (playing) (16f * frac).dp else 5.dp
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .height(h)
                    .clip(RoundedCornerShape(50))
                    .background(color),
            )
        }
    }
}

@Composable
private fun QueueModePill(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    accent: Color,
    backdrop: Backdrop?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val reduceMotion = LocalAppearanceSettings.current.reduceMotion
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .iosPressScale(interaction, pressedScale = 0.92f, reduceMotion = reduceMotion)
            .clickable(interactionSource = interaction, indication = null) {
                IcastsHaptics.tick(haptics)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .icastsGlass(
                    backdrop = backdrop,
                    shape = RoundedCornerShape(50),
                    preset = if (active) GlassPreset.INTERACTIVE else GlassPreset.CLEAR,
                    customTint = if (active) accent else Color.White,
                    overrideTintAlpha = if (active) 0.24f else 0.13f,
                    enableLens = true,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) accent else Color.White,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun QueueModePillRes(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    active: Boolean,
    accent: Color,
    backdrop: Backdrop?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val reduceMotion = LocalAppearanceSettings.current.reduceMotion
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .iosPressScale(interaction, pressedScale = 0.92f, reduceMotion = reduceMotion)
            .clickable(interactionSource = interaction, indication = null) {
                IcastsHaptics.tick(haptics)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .icastsGlass(
                    backdrop = backdrop,
                    shape = RoundedCornerShape(50),
                    preset = if (active) GlassPreset.INTERACTIVE else GlassPreset.CLEAR,
                    customTint = if (active) accent else Color.White,
                    overrideTintAlpha = if (active) 0.24f else 0.13f,
                    enableLens = true,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = contentDescription,
                tint = if (active) accent else Color.White,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
