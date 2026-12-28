package com.example.ui.player

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.annotation.DrawableRes
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlin.math.abs
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.FullPlayerStyle
import com.example.data.local.GlassPreset
import com.example.data.model.BookmarkEntity
import com.example.data.model.ChapterItem
import com.example.data.model.EpisodeEntity
import com.example.data.model.TranscriptSegment
import com.example.data.model.UiState
import com.example.player.PlayerUiState
import com.example.ui.components.ExplicitMiniBadge
import com.example.ui.components.PodcastArtwork
import com.example.ui.components.formatTimeMs
import com.example.ui.glass.GlassSlider
import com.example.ui.glass.LiveMeshGradientBackground
import com.example.ui.glass.LocalAppearanceSettings
import com.example.ui.glass.icastsGlass
import com.example.ui.theme.ArtworkColors
import com.example.ui.theme.IcastsHaptics
import com.example.ui.theme.IcastsMotion
import com.example.ui.theme.IcastsTextPrimary
import com.example.ui.theme.IcastsVoid
import com.example.ui.theme.iosPressScale
import androidx.compose.runtime.CompositionLocalProvider
import com.example.ui.glass.LocalBackdrop
import com.example.ui.glass.captureIcastsBackdrop
import com.example.ui.glass.rememberIcastsBackdrop
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import androidx.media3.common.Player
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.VideocamOff
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.ChevronRight
import com.example.ui.components.SkipIntervalIcon
import com.example.ui.components.formatEpisodeDateLabel
import com.example.ui.components.formatSpeedLabel
import com.kyant.shapes.RoundedRectangle

private enum class FullPlayerPane {
    ARTWORK,
    TRANSCRIPT,
    QUEUE,
}

@Composable
fun FullPlayerSheet(
    playerState: PlayerUiState,
    artworkColors: ArtworkColors,
    queue: List<EpisodeEntity>,
    transcriptState: UiState<List<TranscriptSegment>>,
    chapters: List<ChapterItem>,
    bookmarks: List<BookmarkEntity> = emptyList(),
    volumeFraction: Float,
    activeDeviceName: String,
    backdrop: Backdrop? = null,
    canvasBackdrop: LayerBackdrop = rememberIcastsBackdrop(),
    onDismiss: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipBack: () -> Unit = onSkipPrevious,
    onSkipForward: () -> Unit = onSkipNext,
    rememberSpeedForShow: Boolean = false,
    onToggleFavourite: (EpisodeEntity) -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSelectQueueEpisode: (EpisodeEntity) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onRemoveQueueItem: (String) -> Unit,
    onRemoveMultipleQueueItems: (Set<String>) -> Unit,
    onClearQueue: () -> Unit,
    onOpenAudioOutput: () -> Unit,
    onOpenSpeed: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenMoreOptions: (EpisodeEntity) -> Unit,
    onOpenChapters: () -> Unit,
    activePlayer: Player? = null,
    onSetVideoMode: (Boolean) -> Unit = {},
    onExpandVideoFullscreen: () -> Unit = {},
    onToggleVoiceBoost: () -> Unit = {},
    onDownloadEpisode: (EpisodeEntity) -> Unit = {},
    onAddToQueue: (EpisodeEntity, Boolean) -> Unit = { _, _ -> },
    onGoToShow: (EpisodeEntity) -> Unit = {},
    onOpenCoverContextMenu: (EpisodeEntity, Rect?) -> Unit = { _, _ -> },
    dynamicAccent: Color = Color.White,
    onSaveQuoteBookmark: (TranscriptSegment) -> Unit = {},
    onBookmarkWithNote: ((TranscriptSegment) -> Unit)? = null,
    onShareQuote: ((TranscriptSegment) -> Unit)? = null,
    onTranscriptGenerated: ((List<TranscriptSegment>) -> Unit)? = null,
    onRetryTranscript: (() -> Unit)? = null,
    onTogglePlayed: (EpisodeEntity) -> Unit = {},
    onOpenEpisodeDetail: (EpisodeEntity) -> Unit = {},
    onRemoveQueueItemWithUndo: ((EpisodeEntity, Int) -> Unit)? = null,
    onShowMessage: ((String) -> Unit)? = null,
    onExtendSleepTimer: () -> Unit = {},
    onClearIntroTrimmedBadge: () -> Unit = {},
    expandProgress: Float = 1f,
    hideArtworkForHeroMorph: Boolean = false,
    onArtworkBoundsChanged: (Rect) -> Unit = {},
    onDismissDragProgress: (Float) -> Unit = {},
    onDismissDragFinish: (Boolean) -> Unit = {},
    onCanMorphArtworkChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val episode = playerState.currentEpisode ?: return
    val hasRealVideo = !episode.videoUrl.isNullOrBlank()
    val settings = LocalAppearanceSettings.current
    val haptics = LocalHapticFeedback.current
    var activePane by remember { mutableStateOf(FullPlayerPane.ARTWORK) }
    var showMorePopover by remember { mutableStateOf(false) }
    var dragY by remember { mutableFloatStateOf(0f) }
    var showRemainingTime by remember { mutableStateOf(false) }
    var coverBounds by remember { mutableStateOf<Rect?>(null) }
    var skipPillDelta by remember { mutableIntStateOf(0) }
    var skipPillToken by remember { mutableIntStateOf(0) }

    val canMorphArtwork = activePane == FullPlayerPane.ARTWORK && !(hasRealVideo && playerState.isVideoModeEnabled)
    LaunchedEffect(canMorphArtwork) {
        onCanMorphArtworkChanged(canMorphArtwork)
    }

    LaunchedEffect(skipPillToken) {
        if (skipPillDelta != 0) {
            delay(850L)
            skipPillDelta = 0
        }
    }
    LaunchedEffect(playerState.lastIntroTrimmedSec) {
        if (playerState.lastIntroTrimmedSec > 0) {
            delay(3200L)
            onClearIntroTrimmedBadge()
        }
    }

    val p = expandProgress.coerceIn(0f, 1f)
    val sheetScale = 0.94f + 0.06f * p
    val sheetCornerRadius = ((1f - p) * 32f).dp
    val chromeRevealAlpha = ((p - 0.14f) / 0.66f).coerceIn(0f, 1f)

    BackHandler {
        when {
            showMorePopover -> showMorePopover = false
            activePane != FullPlayerPane.ARTWORK -> activePane = FullPlayerPane.ARTWORK
            else -> onDismiss()
        }
    }

    val isScrubbing = remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }
    val displayProgress = if (isScrubbing.value) {
        scrubFraction
    } else if (playerState.durationMs > 0L) {
        (playerState.positionMs.toFloat() / playerState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val effectivePosMs = if (isScrubbing.value && playerState.durationMs > 0L) {
        (scrubFraction * playerState.durationMs).toLong()
    } else playerState.positionMs
    val remainingMs = (playerState.durationMs - effectivePosMs).coerceAtLeast(0L)

    val gradientTop by animateColorAsState(
        targetValue = artworkColors.playerGradientTop(),
        animationSpec = tween(durationMillis = 540),
        label = "player_gradient_top",
    )
    val gradientBottom by animateColorAsState(
        targetValue = artworkColors.playerGradientBottom(),
        animationSpec = tween(durationMillis = 540),
        label = "player_gradient_bottom",
    )
    val calmAccent by animateColorAsState(
        targetValue = artworkColors.calmPlayerAccent(settings.dynamicArtworkColors),
        animationSpec = tween(durationMillis = 540),
        label = "player_calm_accent",
    )
    val calmSliderColor by animateColorAsState(
        targetValue = artworkColors.calmControlTrackColor(settings.dynamicArtworkColors),
        animationSpec = tween(durationMillis = 540),
        label = "player_calm_slider",
    )

    // Scrim backdrop visible as sheet expands or drags down smoothly
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = (0.72f * p).coerceIn(0f, 0.72f))),
    ) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                translationY = (1f - p) * 110.dp.toPx()
                scaleX = sheetScale
                scaleY = sheetScale
                alpha = if (canMorphArtwork) ((p - 0.04f) / 0.42f).coerceIn(0f, 1f) else p
                shape = RoundedCornerShape(topStart = sheetCornerRadius, topEnd = sheetCornerRadius)
                clip = p < 0.995f
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { dragY = 0f },
                    onDragEnd = {
                        val shouldDismiss = dragY > 115f
                        if (shouldDismiss) {
                            IcastsHaptics.confirm(haptics)
                        }
                        dragY = 0f
                        onDismissDragFinish(shouldDismiss)
                    },
                    onDragCancel = {
                        dragY = 0f
                        onDismissDragFinish(false)
                    },
                    onVerticalDrag = { _, delta ->
                        if (delta > 0f || dragY > 0f) {
                            dragY = (dragY + delta).coerceAtLeast(0f)
                            onDismissDragProgress((dragY / 420f).coerceIn(0f, 1f))
                        }
                    },
                )
            }
            .testTag("full_player_sheet"),
    ) {
        // Artwork-derived canvas captured strictly into its own local LayerBackdrop
        // (LocalBackdrop is explicitly null inside this recording subtree to prevent HWUI cycles).
        Box(
            modifier = Modifier
                .fillMaxSize()
                .captureIcastsBackdrop(canvasBackdrop),
        ) {
            CompositionLocalProvider(LocalBackdrop provides null) {
                when (settings.fullPlayerStyle) {
                    FullPlayerStyle.ALBUM_GRADIENT -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.0f to gradientTop,
                                        0.55f to gradientTop.copy(alpha = 0.96f),
                                        1.0f to gradientBottom,
                                    )
                                )
                        )
                    }
                    FullPlayerStyle.DEFAULT_BLUR -> {
                        Box(modifier = Modifier.fillMaxSize().background(gradientBottom))
                        AsyncImage(
                            model = episode.artworkUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .blur((56f + settings.blurIntensity * 38f).dp),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.0f to gradientTop.copy(alpha = 0.52f),
                                        0.65f to gradientTop.copy(alpha = 0.64f),
                                        1.0f to gradientBottom.copy(alpha = 0.86f),
                                    )
                                )
                        )
                    }
                    FullPlayerStyle.LIVE_MESH_GRADIENT -> {
                        LiveMeshGradientBackground(
                            colors = artworkColors,
                            animate = settings.gradientAnimation && !settings.reduceMotion && !settings.batterySaverOptimization,
                        )
                    }
                    FullPlayerStyle.SOLID_COLOR -> {
                        Box(modifier = Modifier.fillMaxSize().background(IcastsVoid))
                    }
                    FullPlayerStyle.LIQUID_GLASS -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .icastsGlass(
                                    backdrop = backdrop,
                                    shape = RoundedCornerShape(0.dp),
                                    preset = GlassPreset.THICK,
                                    customTint = gradientTop,
                                    overrideBlurDp = (36f + settings.blurIntensity * 26f).dp,
                                    drawSpecularEdge = false,
                                    enableLens = false,
                                )
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(bottom = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Minimal centered grabber pill + clean borderless "Playing from ..." header matching reference
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .width(42.dp)
                    .height(4.5.dp)
                    .graphicsLayer { alpha = chromeRevealAlpha }
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.42f))
                    .clickable(onClick = onDismiss),
            )
            if (activePane == FullPlayerPane.ARTWORK) {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 24.dp, vertical = 4.dp)
                        .graphicsLayer { alpha = chromeRevealAlpha }
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            IcastsHaptics.tick(haptics)
                            onGoToShow(episode)
                        }
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Playing from ${episode.podcastTitle}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 280.dp),
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(6.dp))
            }

            val sleepHeaderActive = playerState.sleepTimerRemainingSec > 0 || playerState.sleepTimerOption.minutes == -1
            val speedHeaderActive = playerState.playbackSpeed != 1.0f || rememberSpeedForShow
            if (sleepHeaderActive || speedHeaderActive || playerState.lastIntroTrimmedSec > 0) {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 24.dp, vertical = 2.dp)
                        .graphicsLayer { alpha = chromeRevealAlpha },
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (speedHeaderActive) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.14f))
                                .border(0.6.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(50))
                                .testTag("player_speed_button")
                                .clickable {
                                    IcastsHaptics.tick(haptics)
                                    onOpenSpeed()
                                }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = formatSpeedLabel(playerState.playbackSpeed),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = calmAccent,
                            )
                        }
                    }
                    if (sleepHeaderActive) {
                        val sleepStatusText = when {
                            playerState.isSleepTimerFading && playerState.sleepTimerRemainingSec > 0 ->
                                "Fading ${playerState.sleepTimerRemainingSec}s"
                            playerState.sleepTimerRemainingSec > 0 ->
                                formatTimeMs(playerState.sleepTimerRemainingSec * 1000L)
                            else -> "End of Ep"
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.14f))
                                .border(0.6.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(50))
                                .testTag("full_player_sleep_pill")
                                .clickable {
                                    IcastsHaptics.tick(haptics)
                                    onOpenSleepTimer()
                                }
                                .padding(horizontal = 11.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bedtime,
                                    contentDescription = "Sleep timer active",
                                    tint = calmAccent,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = sleepStatusText,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = Color.White,
                                )
                            }
                        }
                        if (playerState.sleepTimerRemainingSec > 0) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(calmAccent.copy(alpha = 0.20f))
                                    .border(0.6.dp, calmAccent.copy(alpha = 0.42f), RoundedCornerShape(50))
                                    .testTag("full_player_sleep_extend_pill")
                                    .clickable {
                                        IcastsHaptics.confirm(haptics)
                                        onExtendSleepTimer()
                                    }
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "+5m",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = Color.White,
                                )
                            }
                        }
                    }
                    AnimatedVisibility(
                        visible = playerState.lastIntroTrimmedSec > 0,
                        enter = fadeIn() + scaleIn(initialScale = 0.88f),
                        exit = fadeOut() + scaleOut(targetScale = 0.9f),
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.16f))
                                .border(0.6.dp, Color.White.copy(alpha = 0.26f), RoundedCornerShape(50))
                                .testTag("full_player_intro_skip_pill")
                                .padding(horizontal = 11.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_sf_forward_fill),
                                contentDescription = null,
                                tint = calmAccent,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = "Skipped ${playerState.lastIntroTrimmedSec}s intro",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = Color.White,
                            )
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = activePane,
                transitionSpec = {
                    val forward = targetState.ordinal > initialState.ordinal
                    (fadeIn(IcastsMotion.iosOverlaySpring()) + slideInHorizontally(IcastsMotion.iosIntOffsetSpring()) {
                        if (forward) it / 8 else -it / 8
                    }) togetherWith (fadeOut(IcastsMotion.iosInteractiveSpring()) + slideOutHorizontally(IcastsMotion.iosIntOffsetSpring()) {
                        if (forward) -it / 8 else it / 8
                    })
                },
                label = "full_player_pane_morph",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) { pane ->
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (pane == FullPlayerPane.ARTWORK) {
                        // Real podcast video preview OR framed square rounded artwork (tap cover for origin-zoom Context Menu!)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .widthIn(max = 520.dp)
                                .padding(horizontal = 24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (hasRealVideo && playerState.isVideoModeEnabled) {
                                PodcastVideoPreview(
                                    player = activePlayer,
                                    isBuffering = playerState.isBuffering,
                                    skipBackSeconds = playerState.skipBackSeconds,
                                    skipForwardSeconds = playerState.skipForwardSeconds,
                                    onSkipBack = onSkipBack,
                                    onSkipForward = onSkipForward,
                                    onTogglePlayPause = onTogglePlayPause,
                                    onExpandFullscreen = onExpandVideoFullscreen,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            } else {
                                var horizAccum by remember { mutableFloatStateOf(0f) }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    AnimatedContent(
                                        targetState = episode.id,
                                        transitionSpec = {
                                            if (settings.reduceMotion) {
                                                fadeIn(tween(1)) togetherWith fadeOut(tween(1))
                                            } else {
                                                (fadeIn(tween(260)) + scaleIn(tween(260), initialScale = 0.94f)) togetherWith
                                                    fadeOut(tween(180))
                                            }
                                        },
                                        label = "player_artwork_transition",
                                    ) { _ ->
                                        PodcastArtwork(
                                            url = episode.artworkUrl,
                                            contentDescription = episode.title,
                                            cornerRadius = 20.dp,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .onGloballyPositioned { coords ->
                                                    val b = coords.boundsInWindow()
                                                    coverBounds = b
                                                    if (p > 0.985f) {
                                                        onArtworkBoundsChanged(b)
                                                    }
                                                }
                                                .graphicsLayer {
                                                    alpha = if (hideArtworkForHeroMorph) 0f else 1f
                                                }
                                            .shadow(
                                                elevation = if (hideArtworkForHeroMorph) 0.dp else 24.dp,
                                                shape = RoundedCornerShape(20.dp),
                                                ambientColor = Color.Black.copy(alpha = 0.45f),
                                                spotColor = Color.Black.copy(alpha = 0.55f),
                                            )
                                            .border(0.6.dp, Color.White.copy(alpha = if (hideArtworkForHeroMorph) 0f else 0.14f), RoundedCornerShape(20.dp))
                                            .pointerInput(playerState.skipBackSeconds, playerState.skipForwardSeconds) {
                                                detectTapGestures(
                                                    onTap = {
                                                        IcastsHaptics.tick(haptics)
                                                        onOpenCoverContextMenu(episode, coverBounds)
                                                    },
                                                    onDoubleTap = { offset ->
                                                        val w = size.width.coerceAtLeast(1)
                                                        if (offset.x < w * 0.42f) {
                                                            IcastsHaptics.tick(haptics)
                                                            onSkipBack()
                                                            skipPillDelta = if (skipPillDelta < 0) {
                                                                skipPillDelta - playerState.skipBackSeconds
                                                            } else {
                                                                -playerState.skipBackSeconds
                                                            }
                                                            skipPillToken++
                                                        } else if (offset.x > w * 0.58f) {
                                                            IcastsHaptics.tick(haptics)
                                                            onSkipForward()
                                                            skipPillDelta = if (skipPillDelta > 0) {
                                                                skipPillDelta + playerState.skipForwardSeconds
                                                            } else {
                                                                playerState.skipForwardSeconds
                                                            }
                                                            skipPillToken++
                                                        } else {
                                                            IcastsHaptics.tick(haptics)
                                                            onTogglePlayPause()
                                                        }
                                                    },
                                                )
                                            }
                                            .pointerInput(chapters, playerState.positionMs) {
                                                detectHorizontalDragGestures(
                                                    onDragStart = { horizAccum = 0f },
                                                    onDragEnd = {
                                                        if (abs(horizAccum) > 120f) {
                                                            val forward = horizAccum < 0f
                                                            IcastsHaptics.confirm(haptics)
                                                            if (chapters.isNotEmpty()) {
                                                                val curIdx = chapters.indexOfLast { it.startMs <= playerState.positionMs }
                                                                val target = if (forward) {
                                                                    (curIdx + 1).coerceAtMost(chapters.lastIndex)
                                                                } else {
                                                                    (curIdx - 1).coerceAtLeast(0)
                                                                }
                                                                onSeek(chapters[target].startMs)
                                                            } else {
                                                                if (forward) onSkipNext() else onSkipPrevious()
                                                            }
                                                        }
                                                        horizAccum = 0f
                                                    },
                                                    onHorizontalDrag = { _, dx -> horizAccum += dx },
                                                )
                                            },
                                    )
                                    }
                                    androidx.compose.animation.AnimatedVisibility(
                                        visible = skipPillDelta != 0,
                                        enter = fadeIn() + scaleIn(initialScale = 0.85f),
                                        exit = fadeOut() + scaleOut(targetScale = 0.9f),
                                        modifier = Modifier
                                            .align(if (skipPillDelta < 0) Alignment.CenterStart else Alignment.CenterEnd)
                                            .padding(horizontal = 20.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(Color.Black.copy(alpha = 0.72f))
                                                .border(0.75.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(50))
                                                .padding(horizontal = 16.dp, vertical = 9.dp),
                                        ) {
                                            Text(
                                                text = if (skipPillDelta > 0) "+${skipPillDelta}s" else "${skipPillDelta}s",
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontFeatureSettings = "tnum",
                                                ),
                                                color = Color.White,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Title block + circular Star & More buttons
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 560.dp)
                                .padding(horizontal = 26.dp, vertical = 6.dp)
                                .graphicsLayer { alpha = chromeRevealAlpha },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Text(
                                    text = episode.title,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = (-0.4).sp,
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    if (episode.explicit) {
                                        ExplicitMiniBadge(tint = Color.White.copy(alpha = 0.78f))
                                    }
                                    Text(
                                        text = episode.podcastTitle,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontSize = 16.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = Color.White.copy(alpha = 0.76f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            CircleTranslucentAction(
                                iconRes = if (episode.isFavourite) R.drawable.ic_sf_star_fill else R.drawable.ic_sf_star,
                                contentDescription = "Favourite episode",
                                active = episode.isFavourite,
                                backdrop = canvasBackdrop,
                                onClick = {
                                    IcastsHaptics.tick(haptics)
                                    onToggleFavourite(episode)
                                },
                            )
                            CircleTranslucentAction(
                                iconRes = R.drawable.ic_sf_ellipsis,
                                contentDescription = "More options and playback tools",
                                backdrop = canvasBackdrop,
                                onClick = {
                                    IcastsHaptics.tick(haptics)
                                    showMorePopover = true
                                },
                                testTag = "full_player_more_button",
                            )
                        }

                        // Live Single-Line Synced Transcript Preview Pill (or active chapter strip)
                        val liveSegments = (transcriptState as? UiState.Success)?.data.orEmpty()
                        val liveSegment = remember(liveSegments, playerState.positionMs) {
                            if (liveSegments.isEmpty()) null
                            else liveSegments.lastOrNull { it.startMs <= playerState.positionMs } ?: liveSegments.firstOrNull()
                        }
                        val activeChapterTitle = remember(chapters, playerState.positionMs) {
                            if (chapters.isEmpty()) null
                            else chapters.lastOrNull { it.startMs <= playerState.positionMs }?.title
                        }
                        val livePreviewText = liveSegment?.text ?: activeChapterTitle
                        if (!livePreviewText.isNullOrBlank()) {
                            val livePillInteraction = remember { MutableInteractionSource() }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 560.dp)
                                    .padding(horizontal = 26.dp, vertical = 4.dp)
                                    .graphicsLayer { alpha = chromeRevealAlpha }
                                    .iosPressScale(livePillInteraction, pressedScale = 0.97f, reduceMotion = settings.reduceMotion)
                                    .icastsGlass(
                                        backdrop = canvasBackdrop,
                                        shape = RoundedCornerShape(14.dp),
                                        preset = GlassPreset.CLEAR,
                                        customTint = Color.White,
                                        overrideTintAlpha = 0.11f,
                                        useAmbientHighlight = true,
                                        enableLens = false,
                                    )
                                    .testTag("full_player_live_transcript_pill")
                                    .clickable(
                                        interactionSource = livePillInteraction,
                                        indication = null,
                                    ) {
                                        IcastsHaptics.tick(haptics)
                                        if (liveSegment != null) {
                                            activePane = FullPlayerPane.TRANSCRIPT
                                        } else {
                                            onOpenChapters()
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_sf_quote_bubble_fill),
                                    contentDescription = null,
                                    tint = calmAccent,
                                    modifier = Modifier.size(15.dp),
                                )
                                AnimatedContent(
                                    targetState = livePreviewText,
                                    transitionSpec = {
                                        fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                                    },
                                    label = "live_transcript_snippet",
                                    modifier = Modifier.weight(1f),
                                ) { textLine ->
                                    Text(
                                        text = textLine,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = Color.White.copy(alpha = 0.92f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = "Open transcript",
                                    tint = Color.White.copy(alpha = 0.68f),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                    } else {
                        // Compact header for Transcript & Queue views
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 560.dp)
                                .padding(horizontal = 22.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            PodcastArtwork(
                                url = episode.artworkUrl,
                                contentDescription = episode.title,
                                cornerRadius = 11.dp,
                                modifier = Modifier
                                    .size(48.dp)
                                    .onGloballyPositioned { coverBounds = it.boundsInWindow() }
                                    .border(0.6.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(11.dp))
                                    .clickable {
                                        IcastsHaptics.tick(haptics)
                                        onOpenCoverContextMenu(episode, coverBounds)
                                    },
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        IcastsHaptics.tick(haptics)
                                        activePane = FullPlayerPane.ARTWORK
                                    },
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    if (episode.explicit) {
                                        ExplicitMiniBadge(tint = Color.White.copy(alpha = 0.78f))
                                    }
                                    Text(
                                        text = episode.title,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = IcastsTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    text = episode.podcastTitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            CircleTranslucentAction(
                                iconRes = if (episode.isFavourite) R.drawable.ic_sf_star_fill else R.drawable.ic_sf_star,
                                contentDescription = "Favourite",
                                active = episode.isFavourite,
                                backdrop = canvasBackdrop,
                                onClick = {
                                    IcastsHaptics.tick(haptics)
                                    onToggleFavourite(episode)
                                },
                            )
                            CircleTranslucentAction(
                                iconRes = R.drawable.ic_sf_ellipsis,
                                contentDescription = "More options",
                                backdrop = canvasBackdrop,
                                onClick = {
                                    IcastsHaptics.tick(haptics)
                                    showMorePopover = true
                                },
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .widthIn(max = 560.dp),
                        ) {
                            when (pane) {
                                FullPlayerPane.TRANSCRIPT -> TranscriptView(
                                    transcriptState = transcriptState,
                                    positionMs = playerState.positionMs,
                                    episodeKey = episode.id,
                                    episodeTitle = episode.title,
                                    podcastTitle = episode.podcastTitle,
                                    transcriptMimeType = episode.transcriptMimeType,
                                    dynamicAccent = dynamicAccent,
                                    backdrop = canvasBackdrop,
                                    onRetry = onRetryTranscript,
                                    onSaveQuoteBookmark = onSaveQuoteBookmark,
                                    onBookmarkWithNote = onBookmarkWithNote,
                                    onShareQuote = onShareQuote,
                                    onTranscriptGenerated = onTranscriptGenerated,
                                    onShowMessage = onShowMessage,
                                    onSeek = onSeek,
                                )
                                FullPlayerPane.QUEUE -> QueueView(
                                    currentEpisode = episode,
                                    queue = queue,
                                    currentPositionMs = playerState.positionMs,
                                    isPlaying = playerState.isPlaying,
                                    shuffleEnabled = playerState.shuffleEnabled,
                                    repeatEnabled = playerState.repeatEnabled,
                                    voiceBoostEnabled = playerState.voiceBoostEnabled,
                                    playbackSpeed = playerState.playbackSpeed,
                                    dynamicAccent = dynamicAccent,
                                    backdrop = canvasBackdrop,
                                    onToggleShuffle = onToggleShuffle,
                                    onToggleRepeat = onToggleRepeat,
                                    onToggleVoiceBoost = onToggleVoiceBoost,
                                    onOpenSpeed = onOpenSpeed,
                                    onSelectEpisode = onSelectQueueEpisode,
                                    onEpisodeMore = { ep -> onOpenCoverContextMenu(ep, null) },
                                    onMoveItem = onMoveQueueItem,
                                    onRemoveItem = onRemoveQueueItem,
                                    onSwipeRemoveItem = onRemoveQueueItemWithUndo,
                                    onClearQueue = onClearQueue,
                                )
                                FullPlayerPane.ARTWORK -> Unit
                            }
                        }
                    }
                }
            }

            // Thick rounded progress bar + floating chapter preview pill + bold tabular timestamps
            var lastHapticChapterIdx by remember { mutableIntStateOf(-1) }
            val scrubbedChapter = remember(chapters, effectivePosMs) {
                if (chapters.isEmpty()) null else chapters.lastOrNull { it.startMs <= effectivePosMs }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 26.dp),
            ) {
                AnimatedVisibility(
                    visible = isScrubbing.value,
                    enter = fadeIn() + scaleIn(initialScale = 0.92f),
                    exit = fadeOut() + scaleOut(targetScale = 0.92f),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = 6.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .widthIn(max = 320.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.Black.copy(alpha = 0.72f))
                            .border(0.75.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(50))
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = formatTimeMs(effectivePosMs),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = Color.White,
                        )
                        scrubbedChapter?.let { ch ->
                            Text(
                                text = "• ${ch.title}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                val chapterFractions = remember(chapters, playerState.durationMs) {
                    if (playerState.durationMs <= 0L) emptyList()
                    else chapters.map { (it.startMs.toFloat() / playerState.durationMs.toFloat()).coerceIn(0f, 1f) }
                        .filter { it > 0.01f && it < 0.99f }
                }
                val bookmarkFractions = remember(bookmarks, playerState.durationMs) {
                    if (playerState.durationMs <= 0L) emptyList()
                    else bookmarks.map { (it.positionMs.toFloat() / playerState.durationMs.toFloat()).coerceIn(0f, 1f) }
                }
                GlassSlider(
                    value = displayProgress,
                    onValueChange = { fraction ->
                        isScrubbing.value = true
                        scrubFraction = fraction
                        if (chapters.isNotEmpty() && playerState.durationMs > 0L) {
                            val pos = (fraction * playerState.durationMs).toLong()
                            val idx = chapters.indexOfLast { it.startMs <= pos }
                            if (idx != lastHapticChapterIdx && idx >= 0) {
                                lastHapticChapterIdx = idx
                                IcastsHaptics.tick(haptics)
                            }
                        }
                    },
                    onValueChangeFinished = {
                        if (playerState.durationMs > 0L) {
                            onSeek((scrubFraction * playerState.durationMs).toLong())
                        }
                        isScrubbing.value = false
                        lastHapticChapterIdx = -1
                    },
                    trackHeight = 6.dp,
                    activeColor = calmSliderColor,
                    chapterMarkers = chapterFractions,
                    bookmarkMarkers = bookmarkFractions,
                    bookmarkColor = calmAccent,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = formatTimeMs(effectivePosMs),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = calmAccent.copy(alpha = 0.90f),
                    )
                    Text(
                        text = if (showRemainingTime) "-${formatTimeMs(remainingMs)}" else formatTimeMs(playerState.durationMs),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = calmAccent.copy(alpha = 0.90f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { showRemainingTime = !showRemainingTime }
                            .padding(horizontal = 4.dp),
                    )
                }
                if (hasRealVideo) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        val toggleModifier = Modifier
                            .minimumInteractiveComponentSize()
                            .icastsGlass(
                                backdrop = canvasBackdrop,
                                shape = RoundedRectangle(50.dp),
                                preset = GlassPreset.FLOATING,
                                customTint = Color.White,
                                overrideTintAlpha = 0.16f,
                                enableLens = true,
                            )
                            .testTag("player_video_toggle_pill")
                            .clickable {
                                IcastsHaptics.tick(haptics)
                                onSetVideoMode(!playerState.isVideoModeEnabled)
                            }
                            .padding(horizontal = 16.dp, vertical = 7.dp)
                        Row(
                            modifier = toggleModifier,
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = if (playerState.isVideoModeEnabled) Icons.Outlined.VideocamOff else Icons.Outlined.Videocam,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (playerState.isVideoModeEnabled) "Turn Video Off" else "Turn Video On",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = Color.White,
                            )
                        }
                    }
                }
            }

            // Crisp white Apple Podcasts transport controls (Skip Back / Play-Pause / Skip Forward)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .padding(horizontal = 28.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PlayerSkipControlButton(
                    seconds = playerState.skipBackSeconds,
                    isForward = false,
                    contentDescription = "Skip back ${playerState.skipBackSeconds} seconds",
                    testTag = "full_player_skip_back",
                    onClick = {
                        IcastsHaptics.tick(haptics)
                        onSkipBack()
                    },
                )
                val playInteraction = remember { MutableInteractionSource() }
                val playPressed by playInteraction.collectIsPressedAsState()
                val playScale by animateFloatAsState(
                    targetValue = if (playPressed && !settings.reduceMotion) 0.88f else 1f,
                    animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
                    label = "play_scale",
                )
                Box(
                    modifier = Modifier
                        .size(78.dp)
                        .graphicsLayer {
                            scaleX = playScale
                            scaleY = playScale
                        }
                        .clip(CircleShape)
                        .testTag("full_player_play_pause")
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
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(36.dp),
                        )
                    } else {
                        Icon(
                            painter = painterResource(
                                if (playerState.isPlaying) R.drawable.ic_sf_pause_fill else R.drawable.ic_sf_play_fill
                            ),
                            contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(54.dp),
                        )
                    }
                }
                PlayerSkipControlButton(
                    seconds = playerState.skipForwardSeconds,
                    isForward = true,
                    contentDescription = "Skip forward ${playerState.skipForwardSeconds} seconds",
                    testTag = "full_player_skip_forward",
                    onClick = {
                        IcastsHaptics.tick(haptics)
                        onSkipForward()
                    },
                )
            }

            // Real hardware volume slider row tinted with calm dynamic artwork color
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 26.dp)
                    .graphicsLayer { alpha = chromeRevealAlpha },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_sf_speaker_fill),
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.65f),
                    modifier = Modifier.size(16.dp),
                )
                GlassSlider(
                    value = volumeFraction,
                    onValueChange = onVolumeChange,
                    trackHeight = 5.dp,
                    activeColor = calmSliderColor,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    painter = painterResource(R.drawable.ic_sf_speaker_wave3_fill),
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.65f),
                    modifier = Modifier.size(18.dp),
                )
            }

            // Clean 3-icon bottom bar matching BitChord reference: Transcript | AirPlay + device | Queue
            // Speed & Sleep Timer remain 1 tap away inside More (...) popover & active header pills.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 44.dp, vertical = 10.dp)
                    .graphicsLayer { alpha = chromeRevealAlpha },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                BottomPlayerModeButton(
                    iconRes = if (activePane == FullPlayerPane.TRANSCRIPT) {
                        R.drawable.ic_sf_quote_bubble_fill
                    } else {
                        R.drawable.ic_sf_quote_bubble
                    },
                    contentDescription = "Transcript",
                    active = activePane == FullPlayerPane.TRANSCRIPT,
                    iconTint = calmAccent,
                    backdrop = canvasBackdrop,
                    testTag = "player_mode_transcript",
                    onClick = {
                        IcastsHaptics.tick(haptics)
                        activePane = if (activePane == FullPlayerPane.TRANSCRIPT) {
                            FullPlayerPane.ARTWORK
                        } else {
                            FullPlayerPane.TRANSCRIPT
                        }
                    },
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .testTag("player_audio_output_button")
                        .clickable {
                            IcastsHaptics.tick(haptics)
                            onOpenAudioOutput()
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_sf_airplay_audio),
                        contentDescription = "Audio output",
                        tint = calmAccent,
                        modifier = Modifier.size(23.dp),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = activeDeviceName,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = calmAccent.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BottomPlayerModeButton(
                    iconRes = R.drawable.ic_sf_list_bullet,
                    contentDescription = "Queue",
                    active = activePane == FullPlayerPane.QUEUE,
                    iconTint = calmAccent,
                    backdrop = canvasBackdrop,
                    testTag = "player_mode_queue",
                    onClick = {
                        IcastsHaptics.tick(haptics)
                        activePane = if (activePane == FullPlayerPane.QUEUE) {
                            FullPlayerPane.ARTWORK
                        } else {
                            FullPlayerPane.QUEUE
                        }
                    },
                )
            }
        }

        // Top-right floating Popover Menu anchored below the "..." button — samples Full Player's own canvas!
        if (showMorePopover) {
            PlayerMorePopover(
                episode = episode,
                voiceBoostEnabled = playerState.voiceBoostEnabled,
                playbackSpeed = playerState.playbackSpeed,
                sleepTimerRemainingSec = playerState.sleepTimerRemainingSec,
                backdrop = canvasBackdrop,
                dynamicAccent = calmAccent,
                glassTint = gradientBottom,
                onDismiss = { showMorePopover = false },
                onDownload = { onDownloadEpisode(episode) },
                onToggleFavourite = { onToggleFavourite(episode) },
                onPlayNext = { onAddToQueue(episode, true) },
                onAddToQueue = { onAddToQueue(episode, false) },
                onGoToShow = { onGoToShow(episode) },
                onToggleVoiceBoost = onToggleVoiceBoost,
                onOpenTranscript = { activePane = FullPlayerPane.TRANSCRIPT },
                onOpenSleepTimer = onOpenSleepTimer,
                onOpenAudioDevices = onOpenAudioOutput,
                onOpenSpeed = onOpenSpeed,
                onOpenMoreSheet = { onOpenMoreOptions(episode) },
                onTogglePlayed = { onTogglePlayed(episode) },
                onOpenEpisodeInfo = { onOpenEpisodeDetail(episode) },
            )
        }
    }
    }
}

@Composable
private fun CircleTranslucentAction(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    onClick: () -> Unit,
    active: Boolean = false,
    backdrop: Backdrop? = null,
    testTag: String? = null,
) {
    val settings = LocalAppearanceSettings.current
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .iosPressScale(interaction, pressedScale = 0.88f, reduceMotion = settings.reduceMotion)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .icastsGlass(
                    backdrop = backdrop,
                    shape = CircleShape,
                    preset = if (active) GlassPreset.INTERACTIVE else GlassPreset.CLEAR,
                    customTint = Color.White,
                    overrideTintAlpha = if (active) 0.28f else 0.16f,
                    enableLens = true,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = contentDescription,
                tint = Color.White,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

@Composable
private fun PlayerSkipControlButton(
    seconds: Int,
    isForward: Boolean,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit,
) {
    val settings = LocalAppearanceSettings.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !settings.reduceMotion) 0.86f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 520f),
        label = "transport_skip_scale",
    )
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .testTag(testTag)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .padding(8.dp),
        contentAlignment = Alignment.Center,
    ) {
        SkipIntervalIcon(
            seconds = seconds,
            isForward = isForward,
            tint = Color.White,
            size = 40.dp,
            contentDescription = contentDescription,
        )
    }
}

@Composable
private fun BottomPlayerModeButton(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    active: Boolean,
    iconTint: Color,
    backdrop: Backdrop? = null,
    testTag: String,
    onClick: () -> Unit,
) {
    val settings = LocalAppearanceSettings.current
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .iosPressScale(interaction, pressedScale = 0.88f, reduceMotion = settings.reduceMotion)
            .then(
                if (active) {
                    Modifier.icastsGlass(
                        backdrop = backdrop,
                        shape = RoundedCornerShape(12.dp),
                        preset = GlassPreset.INTERACTIVE,
                        customTint = Color.White,
                        overrideTintAlpha = 0.20f,
                        enableLens = true,
                    )
                } else {
                    Modifier
                }
            )
            .testTag(testTag)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = if (active) Color.White else iconTint.copy(alpha = 0.88f),
            modifier = Modifier.size(23.dp),
        )
    }
}
