package com.example.ui.components

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PlaylistAdd
import androidx.compose.material.icons.outlined.PlaylistPlay
import androidx.compose.material.icons.outlined.Podcasts
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.GlassPreset
import com.example.data.model.EpisodeEntity
import com.example.data.model.PodcastEntity
import com.example.player.SleepTimerOption
import com.example.ui.glass.LocalAppearanceSettings
import com.example.ui.glass.icastsGlass
import com.example.ui.theme.DarkIcastsColors
import com.example.ui.theme.IcastsHaptics
import com.example.ui.theme.IcastsMotion
import com.example.ui.theme.LocalIcastsColors
import com.example.ui.theme.iosPressScale
import com.kyant.backdrop.Backdrop
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

enum class ContextMenuStyle {
    COMPACT_ROW,
    FEATURED_CARD,
}

fun inferContextMenuStyle(
    originBounds: Rect?,
    fallback: ContextMenuStyle,
): ContextMenuStyle {
    if (originBounds == null || originBounds.isEmpty || originBounds.height <= 1f) return fallback
    val aspect = originBounds.width / originBounds.height
    return if (aspect >= 2.15f) ContextMenuStyle.COMPACT_ROW else ContextMenuStyle.FEATURED_CARD
}

sealed class ContextMenuTarget {
    abstract val originBounds: Rect?
    abstract val style: ContextMenuStyle
    abstract val sourceFocusRequester: FocusRequester?
    abstract val sessionId: Long

    data class Episode(
        val episode: EpisodeEntity,
        override val originBounds: Rect? = null,
        override val style: ContextMenuStyle = ContextMenuStyle.COMPACT_ROW,
        override val sourceFocusRequester: FocusRequester? = null,
        override val sessionId: Long = System.nanoTime(),
    ) : ContextMenuTarget()

    data class Podcast(
        val podcast: PodcastEntity,
        override val originBounds: Rect? = null,
        override val style: ContextMenuStyle = ContextMenuStyle.FEATURED_CARD,
        override val sourceFocusRequester: FocusRequester? = null,
        override val sessionId: Long = System.nanoTime(),
    ) : ContextMenuTarget()
}

/**
 * Apple Music / BitChord-style card-anchored Liquid Glass context menu overlay.
 *
 * Intentionally anchors the elevated preview directly over the source card's window bounds
 * (`originBounds`), unfolds a dark translucent Kyant0 Liquid Glass menu underneath (or flipped
 * upward when near the bottom inset), blocks background taps & scrolling, supports swipe-down
 * dismissal, internal scrolling when height-constrained, and TalkBack focus restoration.
 */
@Composable
fun IcastsContextMenuOverlay(
    target: ContextMenuTarget,
    backdrop: Backdrop?,
    dynamicAccent: Color,
    sleepTimerOption: SleepTimerOption = SleepTimerOption.OFF,
    sleepTimerRemainingSec: Int = 0,
    isSleepTimerFading: Boolean = false,
    downloadProgressFraction: Float? = null,
    onDismiss: () -> Unit,
    onPlayNext: (EpisodeEntity) -> Unit,
    onAddToQueue: (EpisodeEntity) -> Unit,
    onGoToShow: (feedUrl: String, title: String, artwork: String) -> Unit,
    onToggleFavourite: (EpisodeEntity) -> Unit,
    onTogglePlayed: (EpisodeEntity) -> Unit,
    onDownload: (EpisodeEntity) -> Unit,
    onDeleteDownload: (EpisodeEntity) -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenMoreOptions: (EpisodeEntity) -> Unit,
    onOpenPodcast: (PodcastEntity) -> Unit,
    onToggleSubscribe: (PodcastEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Always dark translucent Apple Music glass regardless of underlying app theme
    CompositionLocalProvider(LocalIcastsColors provides DarkIcastsColors) {
        val context = LocalContext.current
        val haptics = LocalHapticFeedback.current
        val density = LocalDensity.current
        val layoutDirection = LocalLayoutDirection.current
        val settings = LocalAppearanceSettings.current
        val palette = LocalIcastsColors.current
        val scope = rememberCoroutineScope()

        val menuSurfaceTint = Color(0xFF151820)
        val menuCardTint = Color(0xFF12151C)
        val dividerColor = Color.White.copy(alpha = 0.09f)
        val strongDividerColor = Color.White.copy(alpha = 0.13f)

        val revealAnim = remember { Animatable(0f) }
        val dragOffsetY = remember { Animatable(0f) }
        var isDismissing by remember { mutableStateOf(false) }
        var overlayBoundsInWindow by remember(target.sessionId) { mutableStateOf<Rect?>(null) }
        var measuredMenuHeightPx by remember(target.sessionId) { mutableFloatStateOf(0f) }
        val scrollState = rememberScrollState()
        val menuFocusRequester = remember { FocusRequester() }
        val currentTarget by rememberUpdatedState(target)

        fun restoreSourceFocus() {
            currentTarget.sourceFocusRequester?.let { requester ->
                runCatching { requester.requestFocus() }
            }
        }

        fun dismissWithAnimation(after: () -> Unit = {}) {
            if (isDismissing) return
            isDismissing = true
            scope.launch {
                if (settings.reduceMotion) {
                    revealAnim.snapTo(0f)
                    dragOffsetY.snapTo(0f)
                } else {
                    revealAnim.animateTo(
                        targetValue = 0f,
                        animationSpec = IcastsMotion.iosInteractiveSpring(),
                    )
                    dragOffsetY.snapTo(0f)
                }
                restoreSourceFocus()
                onDismiss()
                after()
            }
        }

        LaunchedEffect(target.sessionId) {
            isDismissing = false
            dragOffsetY.snapTo(0f)
            scrollState.scrollTo(0)
            IcastsHaptics.confirm(haptics)
            if (settings.reduceMotion) {
                revealAnim.snapTo(1f)
            } else {
                revealAnim.snapTo(0f)
                revealAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = IcastsMotion.iosOverlaySpring(),
                )
            }
            runCatching { menuFocusRequester.requestFocus() }
        }

        BackHandler { dismissWithAnimation() }

        val artworkUrl = when (target) {
            is ContextMenuTarget.Episode -> target.episode.artworkUrl
            is ContextMenuTarget.Podcast -> target.podcast.artworkUrl
        }
        val title = when (target) {
            is ContextMenuTarget.Episode -> target.episode.title
            is ContextMenuTarget.Podcast -> target.podcast.title
        }
        val subtitle = when (target) {
            is ContextMenuTarget.Episode -> buildString {
                append(target.episode.podcastTitle)
                if (target.episode.durationMs > 0L) append(" • ${formatDurationShort(target.episode.durationMs)}")
            }
            is ContextMenuTarget.Podcast -> target.podcast.author.ifBlank { target.podcast.category }
        }
        val eyebrow = when (target) {
            is ContextMenuTarget.Episode -> target.episode.podcastTitle
            is ContextMenuTarget.Podcast -> target.podcast.category.ifBlank { target.podcast.author }
        }

        val sleepTimerSubtitle = when {
            isSleepTimerFading -> "Fading out…"
            sleepTimerOption == SleepTimerOption.END_OF_EPISODE -> "End of Episode"
            sleepTimerOption != SleepTimerOption.OFF && sleepTimerRemainingSec > 0 ->
                formatSleepCountdownShort(sleepTimerRemainingSec)
            sleepTimerOption != SleepTimerOption.OFF -> sleepTimerOption.label
            else -> "Off"
        }
        val isSleepTimerActive = sleepTimerOption != SleepTimerOption.OFF || isSleepTimerFading

        val safeInsets = WindowInsets.safeDrawing.union(WindowInsets.ime).asPaddingValues()
        val dismissThresholdPx = with(density) { 108.dp.toPx() }
        val gapPx = with(density) { 10.dp.toPx() }
        val edgeMarginPx = with(density) { 16.dp.toPx() }
        val minMenuRoomPx = with(density) { 180.dp.toPx() }
        val maxDragVisualPx = with(density) { 260.dp.toPx() }

        val p = revealAnim.value.coerceIn(0f, 1.12f)
        val clampedAlpha = revealAnim.value.coerceIn(0f, 1f)
        val dragFraction = (dragOffsetY.value / maxDragVisualPx).coerceIn(0f, 1f)
        val scrimAlpha = (0.58f * clampedAlpha * (1f - dragFraction * 0.65f)).coerceIn(0f, 1f)
        val menuProgress = ((clampedAlpha - 0.14f) / 0.86f).coerceIn(0f, 1f)

        BoxWithConstraints(
            modifier = modifier
                .fillMaxSize()
                .onGloballyPositioned { coords ->
                    overlayBoundsInWindow = coords.boundsInWindow()
                }
                .background(Color.Black.copy(alpha = scrimAlpha))
                // Block background scrolling & multi-touch passthrough while allowing swipe-down dismiss
                .pointerInput(target.sessionId) {
                    detectVerticalDragGestures(
                        onVerticalDrag = { change, dragAmount ->
                            if (isDismissing) return@detectVerticalDragGestures
                            val canDragDismiss = scrollState.value == 0 || dragOffsetY.value > 0f
                            if (!canDragDismiss) return@detectVerticalDragGestures
                            val next = (dragOffsetY.value + dragAmount).coerceAtLeast(0f)
                            if (next > 0f || dragAmount > 0f) {
                                change.consume()
                                scope.launch { dragOffsetY.snapTo(next) }
                            }
                        },
                        onDragEnd = {
                            if (isDismissing) return@detectVerticalDragGestures
                            if (dragOffsetY.value > dismissThresholdPx) {
                                dismissWithAnimation()
                            } else {
                                scope.launch {
                                    dragOffsetY.animateTo(
                                        targetValue = 0f,
                                        animationSpec = IcastsMotion.iosInteractiveSpring(),
                                    )
                                }
                            }
                        },
                        onDragCancel = {
                            if (isDismissing) return@detectVerticalDragGestures
                            scope.launch {
                                dragOffsetY.animateTo(
                                    targetValue = 0f,
                                    animationSpec = IcastsMotion.iosInteractiveSpring(),
                                )
                            }
                        },
                    )
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { dismissWithAnimation() },
                )
                .semantics {
                    isTraversalGroup = true
                    contentDescription = "Context menu for $title"
                }
                .testTag("cover_context_menu_overlay"),
        ) {
            val containerWidthPx = constraints.maxWidth.toFloat()
            val containerHeightPx = constraints.maxHeight.toFloat()
            val safeLeftPx = with(density) { safeInsets.calculateLeftPadding(layoutDirection).toPx() } + edgeMarginPx
            val safeRightPx = containerWidthPx - with(density) { safeInsets.calculateRightPadding(layoutDirection).toPx() } - edgeMarginPx
            val safeTopPx = with(density) { safeInsets.calculateTopPadding().toPx() } + with(density) { 12.dp.toPx() }
            val safeBottomPx = containerHeightPx - with(density) { safeInsets.calculateBottomPadding().toPx() } - with(density) { 14.dp.toPx() }
            val safeWidthPx = (safeRightPx - safeLeftPx).coerceAtLeast(with(density) { 220.dp.toPx() })
            val safeHeightPx = (safeBottomPx - safeTopPx).coerceAtLeast(with(density) { 260.dp.toPx() })

            val overlayRect = overlayBoundsInWindow
            val localOrigin = remember(target.originBounds, overlayRect) {
                val origin = target.originBounds
                if (origin != null && !origin.isEmpty && overlayRect != null && !overlayRect.isEmpty) {
                    Rect(
                        left = origin.left - overlayRect.left,
                        top = origin.top - overlayRect.top,
                        right = origin.right - overlayRect.left,
                        bottom = origin.bottom - overlayRect.top,
                    )
                } else {
                    null
                }
            }

            // Compute exact preview card geometry anchored directly over the origin card
            val isFeatured = target.style == ContextMenuStyle.FEATURED_CARD
            val previewWidthPx: Float
            val previewHeightPx: Float
            val previewCornerStart = if (isFeatured) 20.dp else 14.dp
            val previewCornerEnd = if (isFeatured) 22.dp else 18.dp
            val previewCorner = lerp(previewCornerStart, previewCornerEnd, clampedAlpha)

            if (isFeatured) {
                val minCardW = with(density) { 216.dp.toPx() }
                val maxCardW = minOf(with(density) { 274.dp.toPx() }, safeWidthPx)
                val targetW = localOrigin?.width?.coerceIn(minCardW, maxCardW) ?: minOf(with(density) { 246.dp.toPx() }, safeWidthPx)
                val originAspect = if (localOrigin != null && localOrigin.height > 1f) {
                    (localOrigin.width / localOrigin.height).coerceIn(0.76f, 1.08f)
                } else {
                    0.86f
                }
                val maxCardH = (safeHeightPx * 0.44f).coerceAtLeast(with(density) { 188.dp.toPx() })
                previewWidthPx = targetW
                previewHeightPx = (targetW / originAspect).coerceIn(with(density) { 180.dp.toPx() }, maxCardH)
            } else {
                val minRowW = minOf(with(density) { 268.dp.toPx() }, safeWidthPx)
                val maxRowW = minOf(with(density) { 384.dp.toPx() }, safeWidthPx)
                previewWidthPx = localOrigin?.width?.coerceIn(minRowW, maxRowW) ?: maxRowW
                previewHeightPx = with(density) { 72.dp.toPx() }
            }

            val menuWidthPx = if (isFeatured) {
                maxOf(previewWidthPx, with(density) { 248.dp.toPx() }).coerceAtMost(safeWidthPx)
            } else {
                (previewWidthPx * 0.78f).coerceIn(
                    minOf(with(density) { 252.dp.toPx() }, safeWidthPx),
                    minOf(with(density) { 296.dp.toPx() }, safeWidthPx),
                )
            }

            val desiredLeftPx = when {
                localOrigin != null -> localOrigin.left
                else -> safeLeftPx + (safeWidthPx - previewWidthPx) * 0.5f
            }
            val maxBlockWidthPx = maxOf(previewWidthPx, menuWidthPx)
            val anchoredLeftPx = desiredLeftPx.coerceIn(
                safeLeftPx,
                (safeRightPx - maxBlockWidthPx).coerceAtLeast(safeLeftPx),
            )

            // Vertical anchor covers tapped card in-place; flips upward if bottom space is cramped
            val rawTopPx = if (localOrigin != null) {
                if (isFeatured) localOrigin.top
                else localOrigin.center.y - previewHeightPx * 0.5f
            } else {
                safeTopPx + (safeHeightPx - (previewHeightPx + gapPx + with(density) { 280.dp.toPx() })) * 0.35f
            }
            val estimatedMenuH = if (measuredMenuHeightPx > 1f) {
                measuredMenuHeightPx
            } else {
                with(density) { if (target is ContextMenuTarget.Episode) 396.dp.toPx() else 172.dp.toPx() }
            }
            val previewTopClampedBase = rawTopPx.coerceIn(
                safeTopPx,
                (safeBottomPx - previewHeightPx).coerceAtLeast(safeTopPx),
            )
            val spaceBelowPx = (safeBottomPx - (previewTopClampedBase + previewHeightPx + gapPx)).coerceAtLeast(0f)
            val spaceAbovePx = (previewTopClampedBase - gapPx - safeTopPx).coerceAtLeast(0f)

            val placeMenuBelow: Boolean
            val anchoredPreviewTopPx: Float
            val maxMenuHeightPx: Float

            if (spaceBelowPx >= estimatedMenuH) {
                placeMenuBelow = true
                anchoredPreviewTopPx = previewTopClampedBase
                maxMenuHeightPx = spaceBelowPx
            } else if (spaceBelowPx >= minMenuRoomPx || spaceBelowPx >= spaceAbovePx) {
                placeMenuBelow = true
                // Nudge upward gently only as far as needed so the menu breathes while staying near the card
                val neededShift = (estimatedMenuH - spaceBelowPx).coerceAtLeast(0f)
                val maxShiftUp = (previewTopClampedBase - safeTopPx).coerceAtLeast(0f)
                val appliedShift = minOf(neededShift, maxShiftUp * 0.85f)
                anchoredPreviewTopPx = (previewTopClampedBase - appliedShift).coerceAtLeast(safeTopPx)
                maxMenuHeightPx = (safeBottomPx - (anchoredPreviewTopPx + previewHeightPx + gapPx)).coerceAtLeast(minOf(minMenuRoomPx, safeHeightPx * 0.52f))
            } else {
                placeMenuBelow = false
                val neededShiftDown = (estimatedMenuH - spaceAbovePx).coerceAtLeast(0f)
                val maxShiftDown = ((safeBottomPx - previewHeightPx) - previewTopClampedBase).coerceAtLeast(0f)
                val appliedShift = minOf(neededShiftDown, maxShiftDown * 0.6f)
                anchoredPreviewTopPx = (previewTopClampedBase + appliedShift).coerceAtMost(safeBottomPx - previewHeightPx)
                maxMenuHeightPx = (anchoredPreviewTopPx - gapPx - safeTopPx).coerceAtLeast(minOf(minMenuRoomPx, safeHeightPx * 0.52f))
            }

            val menuTopPx = if (placeMenuBelow) {
                anchoredPreviewTopPx + previewHeightPx + gapPx
            } else {
                (anchoredPreviewTopPx - gapPx - minOf(estimatedMenuH, maxMenuHeightPx)).coerceAtLeast(safeTopPx)
            }

            // Continuous origin-to-anchored interpolation
            val originDeltaX = if (localOrigin != null) localOrigin.center.x - (anchoredLeftPx + previewWidthPx * 0.5f) else 0f
            val originDeltaY = if (localOrigin != null) localOrigin.center.y - (anchoredPreviewTopPx + previewHeightPx * 0.5f) else 0f
            val originScale = if (localOrigin != null && previewWidthPx > 1f) {
                (localOrigin.width / previewWidthPx).coerceIn(0.65f, 1.0f)
            } else {
                0.94f
            }

            val previewDpW = with(density) { previewWidthPx.toDp() }
            val previewDpH = with(density) { previewHeightPx.toDp() }
            val menuDpW = with(density) { menuWidthPx.toDp() }
            val maxMenuDpH = with(density) { maxMenuHeightPx.toDp() }
            val dragPx = dragOffsetY.value

            // 1. Elevated Preview Card covering the exact source card
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = anchoredLeftPx.roundToInt(),
                            y = (anchoredPreviewTopPx + dragPx).roundToInt(),
                        )
                    }
                    .size(width = previewDpW, height = previewDpH)
                    .graphicsLayer {
                        val inv = 1f - p
                        translationX = originDeltaX * inv
                        translationY = originDeltaY * inv
                        val s = (originScale + (1f - originScale) * p) * (1f - dragFraction * 0.05f)
                        scaleX = s
                        scaleY = s
                        alpha = (clampedAlpha * 1.45f).coerceIn(0f, 1f)
                    }
                    .semantics {
                        role = Role.Button
                        traversalIndex = 0f
                        contentDescription = "$title preview. Tap to close."
                        onClick(label = "Close menu") {
                            dismissWithAnimation()
                            true
                        }
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { dismissWithAnimation() },
                    )
                    .testTag("context_menu_preview_card"),
            ) {
                if (isFeatured) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .shadow(
                                elevation = 26.dp,
                                shape = RoundedCornerShape(previewCorner),
                                ambientColor = Color.Black,
                                spotColor = Color.Black,
                            )
                            .clip(RoundedCornerShape(previewCorner))
                            .border(0.7.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(previewCorner)),
                    ) {
                        PodcastArtwork(
                            url = artworkUrl,
                            contentDescription = null,
                            cornerRadius = 0.dp,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.0f to Color.Transparent,
                                        0.48f to Color.Black.copy(alpha = 0.14f),
                                        0.76f to Color.Black.copy(alpha = 0.68f),
                                        1.0f to Color.Black.copy(alpha = 0.90f),
                                    )
                                ),
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(horizontal = 15.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            if (eyebrow.isNotBlank()) {
                                Text(
                                    text = eyebrow,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = Color.White.copy(alpha = 0.80f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                ),
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (subtitle.isNotBlank() && subtitle != eyebrow) {
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                                    color = Color.White.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .icastsGlass(
                                backdrop = backdrop,
                                shape = RoundedCornerShape(previewCorner),
                                preset = GlassPreset.FLOATING,
                                customTint = menuSurfaceTint,
                                overrideTintAlpha = 0.76f,
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        PodcastArtwork(
                            url = artworkUrl,
                            contentDescription = null,
                            cornerRadius = 10.dp,
                            modifier = Modifier
                                .size(48.dp)
                                .border(0.5.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(10.dp)),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // 2. Left-aligned Dark Translucent Kyant0 Liquid Glass Menu Card
            Column(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = anchoredLeftPx.roundToInt(),
                            y = (menuTopPx + dragPx * 1.04f).roundToInt(),
                        )
                    }
                    .width(menuDpW)
                    .heightIn(max = maxMenuDpH)
                    .onSizeChanged { sz ->
                        if (sz.height > 0) measuredMenuHeightPx = sz.height.toFloat()
                    }
                    .graphicsLayer {
                        val s = (0.90f + 0.10f * menuProgress) * (1f - dragFraction * 0.04f)
                        scaleX = s
                        scaleY = s
                        translationY = (1f - menuProgress) * (if (placeMenuBelow) -18f else 18f)
                        alpha = menuProgress
                        transformOrigin = TransformOrigin(0.18f, if (placeMenuBelow) 0f else 1f)
                    }
                    .icastsGlass(
                        backdrop = backdrop,
                        shape = RoundedCornerShape(24.dp),
                        preset = GlassPreset.FLOATING,
                        customTint = menuCardTint,
                        overrideTintAlpha = 0.78f,
                    )
                    .focusRequester(menuFocusRequester)
                    .semantics {
                        isTraversalGroup = true
                        traversalIndex = 1f
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .verticalScroll(scrollState)
                    .testTag("context_menu_card"),
            ) {
                when (target) {
                    is ContextMenuTarget.Episode -> {
                        val ep = target.episode
                        val isDownloaded = !ep.localFilePath.isNullOrBlank()
                        val isDownloading = downloadProgressFraction != null && downloadProgressFraction in 0f..0.999f
                        val canShare = ep.audioUrl.isNotBlank() || ep.podcastFeedUrl.isNotBlank()

                        // Top 3-column bar (Favourite | Played | Share) matching reference screenshot
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            ContextTopActionRes(
                                iconRes = if (ep.isFavourite) R.drawable.ic_sf_star_fill else R.drawable.ic_sf_star,
                                label = if (ep.isFavourite) "Starred" else "Favourite",
                                tint = if (ep.isFavourite) dynamicAccent else palette.textPrimary,
                                selected = ep.isFavourite,
                                onClick = {
                                    IcastsHaptics.tick(haptics)
                                    dismissWithAnimation { onToggleFavourite(ep) }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("context_action_favourite"),
                            )
                            ContextTopAction(
                                icon = if (ep.isPlayed) Icons.Rounded.CheckCircle else Icons.Outlined.CheckCircle,
                                label = if (ep.isPlayed) "Played" else "Mark",
                                tint = if (ep.isPlayed) dynamicAccent else palette.textPrimary,
                                selected = ep.isPlayed,
                                onClick = {
                                    IcastsHaptics.tick(haptics)
                                    dismissWithAnimation { onTogglePlayed(ep) }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("context_action_played"),
                            )
                            ContextTopAction(
                                icon = Icons.Outlined.Share,
                                label = "Share",
                                tint = palette.textPrimary,
                                enabled = canShare,
                                onClick = {
                                    IcastsHaptics.tick(haptics)
                                    val link = ep.audioUrl.ifBlank { ep.podcastFeedUrl }
                                    dismissWithAnimation {
                                        sharePodcastText(context, ep.title, "${ep.title} — ${ep.podcastTitle}\n$link")
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("context_action_share"),
                            )
                        }
                        HorizontalDivider(color = strongDividerColor)

                        // Quick Sleep Timer row opening the existing SleepTimerSheet
                        ContextMenuRow(
                            icon = Icons.Outlined.Bedtime,
                            label = "Sleep Timer",
                            subtitle = sleepTimerSubtitle,
                            tint = if (isSleepTimerActive) dynamicAccent else palette.textPrimary,
                            subtitleColor = if (isSleepTimerActive) dynamicAccent.copy(alpha = 0.92f) else palette.textSecondary,
                            selected = isSleepTimerActive,
                            trailingChevron = true,
                            onClick = {
                                IcastsHaptics.tick(haptics)
                                dismissWithAnimation { onOpenSleepTimer() }
                            },
                            modifier = Modifier.testTag("context_action_sleep_timer"),
                        )
                        HorizontalDivider(color = dividerColor)

                        // Grouped queue & download actions
                        ContextMenuRow(
                            icon = Icons.Outlined.PlaylistPlay,
                            label = "Play next",
                            onClick = {
                                IcastsHaptics.tick(haptics)
                                dismissWithAnimation { onPlayNext(ep) }
                            },
                            modifier = Modifier.testTag("context_action_play_next"),
                        )
                        ContextMenuRow(
                            icon = Icons.Outlined.PlaylistAdd,
                            label = "Add to queue",
                            onClick = {
                                IcastsHaptics.tick(haptics)
                                dismissWithAnimation { onAddToQueue(ep) }
                            },
                            modifier = Modifier.testTag("context_action_add_queue"),
                        )
                        when {
                            isDownloading -> {
                                val pct = ((downloadProgressFraction ?: 0f) * 100f).roundToInt().coerceIn(0, 99)
                                ContextMenuRow(
                                    icon = Icons.Outlined.Download,
                                    label = "Downloading…",
                                    subtitle = "$pct%",
                                    enabled = false,
                                    isLoading = true,
                                    loadingAccent = dynamicAccent,
                                    onClick = {},
                                    modifier = Modifier.testTag("context_action_download"),
                                )
                            }
                            isDownloaded -> {
                                ContextMenuRow(
                                    icon = Icons.Outlined.DeleteOutline,
                                    label = "Remove download",
                                    onClick = {
                                        IcastsHaptics.tick(haptics)
                                        dismissWithAnimation { onDeleteDownload(ep) }
                                    },
                                    modifier = Modifier.testTag("context_action_download"),
                                )
                            }
                            else -> {
                                ContextMenuRow(
                                    icon = Icons.Outlined.Download,
                                    label = "Download",
                                    enabled = ep.audioUrl.isNotBlank(),
                                    onClick = {
                                        IcastsHaptics.tick(haptics)
                                        dismissWithAnimation { onDownload(ep) }
                                    },
                                    modifier = Modifier.testTag("context_action_download"),
                                )
                            }
                        }
                        HorizontalDivider(color = strongDividerColor)

                        // Navigation & details section matching reference subtitle rows
                        ContextMenuRow(
                            icon = Icons.Outlined.Podcasts,
                            label = "Go to Show",
                            subtitle = ep.podcastTitle.takeIf { it.isNotBlank() },
                            enabled = ep.podcastFeedUrl.isNotBlank(),
                            onClick = {
                                IcastsHaptics.tick(haptics)
                                dismissWithAnimation {
                                    onGoToShow(ep.podcastFeedUrl, ep.podcastTitle, ep.artworkUrl)
                                }
                            },
                            modifier = Modifier.testTag("context_action_go_to_show"),
                        )
                        ContextMenuRow(
                            icon = Icons.Outlined.Info,
                            label = "Episode Info",
                            onClick = {
                                IcastsHaptics.tick(haptics)
                                dismissWithAnimation { onOpenMoreOptions(ep) }
                            },
                            modifier = Modifier.testTag("context_action_more_options"),
                        )
                    }

                    is ContextMenuTarget.Podcast -> {
                        val show = target.podcast
                        val canShare = show.feedUrl.isNotBlank()
                        ContextMenuRow(
                            icon = Icons.Outlined.Podcasts,
                            label = "Open Show",
                            trailingChevron = true,
                            onClick = {
                                IcastsHaptics.tick(haptics)
                                dismissWithAnimation { onOpenPodcast(show) }
                            },
                            modifier = Modifier.testTag("context_action_open_show"),
                        )
                        HorizontalDivider(color = dividerColor)
                        ContextMenuRowRes(
                            iconRes = if (show.isSubscribed) R.drawable.ic_sf_checkmark_circle_fill else R.drawable.ic_sf_star,
                            label = if (show.isSubscribed) "Following Show" else "Follow Show",
                            tint = if (show.isSubscribed) dynamicAccent else palette.textPrimary,
                            selected = show.isSubscribed,
                            onClick = {
                                IcastsHaptics.tick(haptics)
                                dismissWithAnimation { onToggleSubscribe(show) }
                            },
                            modifier = Modifier.testTag("context_action_follow"),
                        )
                        HorizontalDivider(color = strongDividerColor)
                        ContextMenuRow(
                            icon = Icons.Outlined.Share,
                            label = "Share",
                            enabled = canShare,
                            onClick = {
                                IcastsHaptics.tick(haptics)
                                dismissWithAnimation {
                                    sharePodcastText(context, show.title, "${show.title}\n${show.feedUrl}")
                                }
                            },
                            modifier = Modifier.testTag("context_action_share"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContextTopAction(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
) {
    val reduceMotion = LocalAppearanceSettings.current.reduceMotion
    val textPrimary = LocalIcastsColors.current.textPrimary
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val alpha = if (enabled) 1f else 0.38f

    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer { this.alpha = alpha }
            .iosPressScale(interaction, pressedScale = 0.92f, reduceMotion = reduceMotion)
            .clip(RoundedCornerShape(14.dp))
            .background(
                when {
                    pressed && enabled -> Color.White.copy(alpha = 0.12f)
                    selected -> tint.copy(alpha = 0.14f)
                    else -> Color.Transparent
                }
            )
            .semantics {
                role = Role.Button
                this.selected = selected
                if (!enabled) disabled()
            }
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(21.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold),
            color = if (selected) tint else textPrimary,
            maxLines = 1,
        )
    }
}

@Composable
private fun ContextTopActionRes(
    @DrawableRes iconRes: Int,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
) {
    val reduceMotion = LocalAppearanceSettings.current.reduceMotion
    val textPrimary = LocalIcastsColors.current.textPrimary
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val alpha = if (enabled) 1f else 0.38f

    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer { this.alpha = alpha }
            .iosPressScale(interaction, pressedScale = 0.92f, reduceMotion = reduceMotion)
            .clip(RoundedCornerShape(14.dp))
            .background(
                when {
                    pressed && enabled -> Color.White.copy(alpha = 0.12f)
                    selected -> tint.copy(alpha = 0.14f)
                    else -> Color.Transparent
                }
            )
            .semantics {
                role = Role.Button
                this.selected = selected
                if (!enabled) disabled()
            }
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(painter = painterResource(iconRes), contentDescription = null, tint = tint, modifier = Modifier.size(21.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold),
            color = if (selected) tint else textPrimary,
            maxLines = 1,
        )
    }
}

@Composable
private fun ContextMenuRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    tint: Color = LocalIcastsColors.current.textPrimary,
    subtitleColor: Color = LocalIcastsColors.current.textSecondary,
    selected: Boolean = false,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    loadingAccent: Color = LocalIcastsColors.current.accent,
    trailingChevron: Boolean = false,
) {
    val reduceMotion = LocalAppearanceSettings.current.reduceMotion
    val palette = LocalIcastsColors.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val rowAlpha = if (enabled || isLoading) 1f else 0.40f
    val rowBg = when {
        pressed && enabled -> Color.White.copy(alpha = 0.09f)
        selected -> lerpColor(Color.Transparent, tint, 0.09f)
        else -> Color.Transparent
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .graphicsLayer { alpha = rowAlpha }
            .iosPressScale(interaction, pressedScale = 0.98f, reduceMotion = reduceMotion)
            .background(rowBg)
            .semantics {
                role = Role.Button
                this.selected = selected
                if (!enabled) disabled()
            }
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = if (subtitle != null) 10.dp else 12.dp),
        horizontalArrangement = Arrangement.spacedBy(13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                color = loadingAccent,
                strokeWidth = 2.dp,
                modifier = Modifier.size(18.dp),
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 15.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = if (selected) tint else palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        fontFeatureSettings = "tnum",
                    ),
                    color = subtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailingChevron) {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = palette.textTertiary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun ContextMenuRowRes(
    @DrawableRes iconRes: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    tint: Color = LocalIcastsColors.current.textPrimary,
    selected: Boolean = false,
    enabled: Boolean = true,
) {
    val reduceMotion = LocalAppearanceSettings.current.reduceMotion
    val palette = LocalIcastsColors.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val rowBg = when {
        pressed && enabled -> Color.White.copy(alpha = 0.09f)
        selected -> lerpColor(Color.Transparent, tint, 0.09f)
        else -> Color.Transparent
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.40f }
            .iosPressScale(interaction, pressedScale = 0.98f, reduceMotion = reduceMotion)
            .background(rowBg)
            .semantics {
                role = Role.Button
                this.selected = selected
                if (!enabled) disabled()
            }
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 15.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = if (selected) tint else palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private fun formatSleepCountdownShort(remainingSec: Int): String {
    val safe = remainingSec.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return if (mins >= 60) {
        val hrs = mins / 60
        val remMins = mins % 60
        "${hrs}h ${remMins}m left"
    } else if (mins > 0) {
        String.format(Locale.US, "%d:%02d left", mins, secs)
    } else {
        "${secs}s left"
    }
}

fun sharePodcastText(context: Context, title: String, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "Share $title"))
}
