package com.example.ui.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.model.ChapterItem
import com.example.data.model.EpisodeEntity
import com.example.player.PlayerUiState
import com.example.player.SleepTimerOption
import com.example.ui.components.SkipIntervalIcon
import com.example.ui.components.formatSpeedLabel
import com.example.ui.components.formatTimeMs
import com.example.ui.glass.GlassSlider
import com.example.ui.theme.IcastsHaptics
import com.example.ui.theme.IcastsMotion
import kotlinx.coroutines.delay
import kotlin.math.abs

/**
 * Inline podcast video surface rendered inside FullPlayerSheet only when the episode
 * contains a real extracted video stream (`videoUrl`). Supports double-tap skip pills,
 * quick play/pause center tap, and fullscreen landscape expansion.
 */
@OptIn(UnstableApi::class)
@Composable
fun PodcastVideoPreview(
    player: Player?,
    isBuffering: Boolean,
    skipBackSeconds: Int = 10,
    skipForwardSeconds: Int = 10,
    onSkipBack: () -> Unit = {},
    onSkipForward: () -> Unit = {},
    onTogglePlayPause: () -> Unit = {},
    onExpandFullscreen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    var skipFeedbackDelta by remember { mutableIntStateOf(0) }
    var skipFeedbackToken by remember { mutableIntStateOf(0) }

    LaunchedEffect(skipFeedbackToken) {
        if (skipFeedbackDelta != 0) {
            delay(850L)
            skipFeedbackDelta = 0
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(20.dp))
            .background(Color.Black)
            .border(0.75.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(20.dp))
            .pointerInput(skipBackSeconds, skipForwardSeconds) {
                detectTapGestures(
                    onTap = { onTogglePlayPause() },
                    onDoubleTap = { offset ->
                        val w = size.width.coerceAtLeast(1)
                        when {
                            offset.x < w * 0.4f -> {
                                IcastsHaptics.tick(haptics)
                                onSkipBack()
                                skipFeedbackDelta = if (skipFeedbackDelta < 0) skipFeedbackDelta - skipBackSeconds else -skipBackSeconds
                                skipFeedbackToken++
                            }
                            offset.x > w * 0.6f -> {
                                IcastsHaptics.tick(haptics)
                                onSkipForward()
                                skipFeedbackDelta = if (skipFeedbackDelta > 0) skipFeedbackDelta + skipForwardSeconds else skipForwardSeconds
                                skipFeedbackToken++
                            }
                            else -> onTogglePlayPause()
                        }
                    },
                )
            }
            .testTag("podcast_video_preview"),
    ) {
        if (player != null) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                        setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                        this.player = player
                    }
                },
                update = { view ->
                    if (view.player !== player) {
                        view.player = player
                    }
                },
                onRelease = { view ->
                    view.player = null
                },
                modifier = Modifier.fillMaxSize(),
            )
        }

        if (isBuffering) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.35f)),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(30.dp),
                )
            }
        }

        AnimatedVisibility(
            visible = skipFeedbackDelta != 0,
            enter = fadeIn() + scaleIn(initialScale = 0.85f),
            exit = fadeOut() + scaleOut(targetScale = 0.9f),
            modifier = Modifier
                .align(if (skipFeedbackDelta < 0) Alignment.CenterStart else Alignment.CenterEnd)
                .padding(horizontal = 24.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.68f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Text(
                    text = if (skipFeedbackDelta > 0) "+${skipFeedbackDelta}s" else "${skipFeedbackDelta}s",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = Color.White,
                )
            }
        }

        // Dedicated Expand Fullscreen button in bottom-right corner
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(6.dp)
                .minimumInteractiveComponentSize()
                .testTag("video_expand_fullscreen_button")
                .clickable(onClick = onExpandFullscreen),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.58f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.32f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.OpenInFull,
                    contentDescription = "Expand video fullscreen landscape",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/**
 * Fullscreen landscape podcast video overlay:
 * - Clean minimalist Apple Podcasts white transport icons (Play/Pause, circular -10/+10 skip arrows)
 *   with no heavy background discs so the video stays clear and unobstructed.
 * - Subtle Apple Music-style frosted translucency on secondary controls (close/collapse, volume,
 *   More menu, bottom scrubber) layered over a gentle dark vertical gradient scrim on SurfaceView.
 */
@OptIn(UnstableApi::class)
@Composable
fun FullscreenVideoOverlay(
    player: Player?,
    playerState: PlayerUiState,
    episode: EpisodeEntity,
    chapters: List<ChapterItem> = emptyList(),
    volumeFraction: Float = 0.7f,
    onVolumeChange: (Float) -> Unit = {},
    onExitFullscreen: () -> Unit,
    onCollapseToMiniPlayer: () -> Unit = onExitFullscreen,
    onTogglePlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onSkipBack: () -> Unit,
    onSkipForward: () -> Unit,
    onSelectSpeed: (Float) -> Unit = {},
    onSelectSleepTimer: (SleepTimerOption) -> Unit = {},
    onSwitchToAudio: () -> Unit = onExitFullscreen,
    onOpenEpisodeInfo: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val haptics = LocalHapticFeedback.current
    val activity = remember(context) { context.findActivity() }
    val audioManager = remember(context) { context.getSystemService(AudioManager::class.java) }

    var controlsVisible by remember { mutableStateOf(true) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }
    var lastHapticChapterIdx by remember { mutableIntStateOf(-1) }

    // Transient gesture HUDs
    var skipFeedbackDelta by remember { mutableIntStateOf(0) }
    var skipFeedbackToken by remember { mutableIntStateOf(0) }
    var quickPlayFlashToken by remember { mutableIntStateOf(0) }
    var showQuickPlayFlash by remember { mutableStateOf(false) }

    var hudLabel by remember { mutableStateOf<String?>(null) }
    var hudIsVolume by remember { mutableStateOf(false) }
    var verticalDragAccum by remember { mutableFloatStateOf(0f) }
    var horizontalDragAccum by remember { mutableFloatStateOf(0f) }

    BackHandler {
        if (showMoreMenu) showMoreMenu = false else onExitFullscreen()
    }

    // Switch to landscape, hide system bars, and restore original brightness/orientation on exit
    DisposableEffect(activity, view) {
        val originalOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        val originalBrightness = activity?.window?.attributes?.screenBrightness ?: -1f
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        val window = activity?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())

        onDispose {
            activity?.window?.let { win ->
                val attrs = win.attributes
                attrs.screenBrightness = originalBrightness
                win.attributes = attrs
            }
            controller?.show(WindowInsetsCompat.Type.systemBars())
            activity?.requestedOrientation = originalOrientation
        }
    }

    LaunchedEffect(controlsVisible, playerState.isPlaying, isScrubbing, showMoreMenu) {
        if (controlsVisible && playerState.isPlaying && !isScrubbing && !showMoreMenu) {
            delay(4000L)
            controlsVisible = false
        }
    }

    LaunchedEffect(skipFeedbackToken) {
        if (skipFeedbackDelta != 0) {
            delay(900L)
            skipFeedbackDelta = 0
        }
    }

    LaunchedEffect(quickPlayFlashToken) {
        if (showQuickPlayFlash) {
            delay(550L)
            showQuickPlayFlash = false
        }
    }

    val displayProgress = if (isScrubbing) {
        scrubFraction
    } else if (playerState.durationMs > 0L) {
        (playerState.positionMs.toFloat() / playerState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val effectivePosMs = if (isScrubbing && playerState.durationMs > 0L) {
        (scrubFraction * playerState.durationMs).toLong()
    } else playerState.positionMs
    val remainingMs = (playerState.durationMs - effectivePosMs).coerceAtLeast(0L)
    val scrubbedChapter = remember(chapters, effectivePosMs) {
        if (chapters.isEmpty()) null else chapters.lastOrNull { it.startMs <= effectivePosMs }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(playerState.skipBackSeconds, playerState.skipForwardSeconds, chapters, showMoreMenu) {
                detectTapGestures(
                    onTap = { offset ->
                        if (showMoreMenu) {
                            showMoreMenu = false
                            return@detectTapGestures
                        }
                        val w = size.width.coerceAtLeast(1)
                        if (offset.x in (w * 0.36f)..(w * 0.64f) && !controlsVisible) {
                            IcastsHaptics.tick(haptics)
                            onTogglePlayPause()
                            showQuickPlayFlash = true
                            quickPlayFlashToken++
                        } else {
                            controlsVisible = !controlsVisible
                        }
                    },
                    onDoubleTap = { offset ->
                        val w = size.width.coerceAtLeast(1)
                        when {
                            offset.x < w * 0.36f -> {
                                IcastsHaptics.tick(haptics)
                                onSkipBack()
                                skipFeedbackDelta = if (skipFeedbackDelta < 0) skipFeedbackDelta - playerState.skipBackSeconds else -playerState.skipBackSeconds
                                skipFeedbackToken++
                            }
                            offset.x > w * 0.64f -> {
                                IcastsHaptics.tick(haptics)
                                onSkipForward()
                                skipFeedbackDelta = if (skipFeedbackDelta > 0) skipFeedbackDelta + playerState.skipForwardSeconds else playerState.skipForwardSeconds
                                skipFeedbackToken++
                            }
                            else -> {
                                IcastsHaptics.tick(haptics)
                                onTogglePlayPause()
                                showQuickPlayFlash = true
                                quickPlayFlashToken++
                            }
                        }
                    },
                )
            }
            .pointerInput(audioManager, activity) {
                var dragStartX = 0f
                detectVerticalDragGestures(
                    onDragStart = { start ->
                        dragStartX = start.x
                        verticalDragAccum = 0f
                    },
                    onDragEnd = {
                        if (verticalDragAccum > 200f && dragStartX in (size.width * 0.30f)..(size.width * 0.70f)) {
                            IcastsHaptics.confirm(haptics)
                            onExitFullscreen()
                        }
                        hudLabel = null
                    },
                    onDragCancel = { hudLabel = null },
                    onVerticalDrag = { _, dy ->
                        verticalDragAccum += dy
                        val w = size.width.coerceAtLeast(1)
                        val h = size.height.coerceAtLeast(1)
                        when {
                            dragStartX < w * 0.30f && activity != null -> {
                                val win = activity.window
                                val current = if (win.attributes.screenBrightness < 0f) 0.5f else win.attributes.screenBrightness
                                val next = (current - dy / h.toFloat()).coerceIn(0.05f, 1f)
                                val attrs = win.attributes
                                attrs.screenBrightness = next
                                win.attributes = attrs
                                hudIsVolume = false
                                hudLabel = "${(next * 100).toInt()}%"
                            }
                            dragStartX > w * 0.70f && audioManager != null -> {
                                val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol.toFloat()
                                val next = (curVol - dy / h.toFloat()).coerceIn(0f, 1f)
                                onVolumeChange(next)
                                hudIsVolume = true
                                hudLabel = "${(next * 100).toInt()}%"
                            }
                        }
                    },
                )
            }
            .pointerInput(chapters, playerState.positionMs) {
                detectHorizontalDragGestures(
                    onDragStart = { horizontalDragAccum = 0f },
                    onDragEnd = {
                        if (abs(horizontalDragAccum) > 130f) {
                            val forward = horizontalDragAccum > 0f
                            if (chapters.isNotEmpty()) {
                                val curIdx = chapters.indexOfLast { it.startMs <= playerState.positionMs }
                                val targetIdx = if (forward) (curIdx + 1).coerceAtMost(chapters.lastIndex) else (curIdx - 1).coerceAtLeast(0)
                                IcastsHaptics.confirm(haptics)
                                onSeek(chapters[targetIdx].startMs)
                            } else {
                                IcastsHaptics.confirm(haptics)
                                if (forward) onSkipForward() else onSkipBack()
                            }
                        }
                        horizontalDragAccum = 0f
                    },
                    onHorizontalDrag = { _, dx -> horizontalDragAccum += dx },
                )
            }
            .testTag("fullscreen_video_overlay"),
    ) {
        if (player != null) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        keepScreenOn = true
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                        setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                        this.player = player
                    }
                },
                update = { pv ->
                    if (pv.player !== player) {
                        pv.player = player
                    }
                },
                onRelease = { pv ->
                    pv.keepScreenOn = false
                    pv.player = null
                },
                modifier = Modifier.fillMaxSize(),
            )
        }

        if (playerState.isBuffering) {
            CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 3.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(40.dp),
            )
        }

        // Quick Play/Pause flash glyph when HUD is hidden (minimalist white glyph, no heavy disc)
        AnimatedVisibility(
            visible = showQuickPlayFlash,
            enter = fadeIn() + scaleIn(initialScale = 0.78f),
            exit = fadeOut() + scaleOut(targetScale = 1.12f),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Icon(
                painter = painterResource(
                    if (playerState.isPlaying) R.drawable.ic_sf_play_fill else R.drawable.ic_sf_pause_fill
                ),
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.94f),
                modifier = Modifier.size(54.dp),
            )
        }

        // Double-tap skip feedback pill
        AnimatedVisibility(
            visible = skipFeedbackDelta != 0,
            enter = fadeIn() + scaleIn(initialScale = 0.85f),
            exit = fadeOut() + scaleOut(targetScale = 0.9f),
            modifier = Modifier
                .align(if (skipFeedbackDelta < 0) Alignment.CenterStart else Alignment.CenterEnd)
                .padding(horizontal = 48.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.66f))
                    .border(0.85.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(50))
                    .padding(horizontal = 20.dp, vertical = 10.dp),
            ) {
                Text(
                    text = if (skipFeedbackDelta > 0) "+${skipFeedbackDelta}s" else "${skipFeedbackDelta}s",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = Color.White,
                )
            }
        }

        // Brightness / Volume vertical swipe glass HUD pill
        hudLabel?.let { label ->
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 34.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.66f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(50))
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = if (hudIsVolume) Icons.Rounded.VolumeUp else Icons.Rounded.BrightnessMedium,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = Color.White,
                )
            }
        }

        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.36f),
                            0.28f to Color.Black.copy(alpha = 0.08f),
                            0.72f to Color.Black.copy(alpha = 0.08f),
                            1.0f to Color.Black.copy(alpha = 0.46f),
                        )
                    )
                    .safeDrawingPadding()
                    .padding(horizontal = 24.dp, vertical = 14.dp),
            ) {
                // Top Row: Top-left [X Close, Collapse] glass circles + Top-right horizontal Volume capsule
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // Circular X close button
                        FrostedVideoCircle(
                            size = 42.dp,
                            onClick = onExitFullscreen,
                            modifier = Modifier.testTag("video_exit_fullscreen_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close fullscreen video",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        // Circular collapse / mini-player button
                        FrostedVideoCircle(
                            size = 42.dp,
                            onClick = onCollapseToMiniPlayer,
                            modifier = Modifier.testTag("video_collapse_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloseFullscreen,
                                contentDescription = "Collapse to mini player",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Column(
                            modifier = Modifier.widthIn(max = 260.dp),
                            verticalArrangement = Arrangement.spacedBy(1.dp),
                        ) {
                            Text(
                                text = episode.title,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = Color.White.copy(alpha = 0.94f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = episode.podcastTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // Top-right draggable horizontal translucent glass Volume Capsule
                    VideoGlassVolumeCapsule(
                        volumeFraction = volumeFraction,
                        onVolumeChange = onVolumeChange,
                    )
                }

                // Center playback controls: clean minimalist Apple Podcasts white icons (no heavy discs)
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(48.dp),
                ) {
                    val backInteraction = remember { MutableInteractionSource() }
                    val backPressed by backInteraction.collectIsPressedAsState()
                    val backScale by animateFloatAsState(
                        targetValue = if (backPressed) 0.86f else 1f,
                        animationSpec = IcastsMotion.iosInteractiveSpring(),
                        label = "video_skip_back_scale",
                    )
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .graphicsLayer {
                                scaleX = backScale
                                scaleY = backScale
                            }
                            .clickable(
                                interactionSource = backInteraction,
                                indication = null,
                                onClick = {
                                    IcastsHaptics.tick(haptics)
                                    onSkipBack()
                                },
                            )
                            .padding(8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        SkipIntervalIcon(
                            seconds = playerState.skipBackSeconds,
                            isForward = false,
                            tint = Color.White,
                            size = 40.dp,
                            contentDescription = "Skip back ${playerState.skipBackSeconds} seconds",
                        )
                    }

                    val playInteraction = remember { MutableInteractionSource() }
                    val playPressed by playInteraction.collectIsPressedAsState()
                    val playScale by animateFloatAsState(
                        targetValue = if (playPressed) 0.86f else 1f,
                        animationSpec = IcastsMotion.iosInteractiveSpring(),
                        label = "video_play_scale",
                    )
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .graphicsLayer {
                                scaleX = playScale
                                scaleY = playScale
                            }
                            .testTag("video_play_pause_button")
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
                        Icon(
                            painter = painterResource(
                                if (playerState.isPlaying) R.drawable.ic_sf_pause_fill else R.drawable.ic_sf_play_fill
                            ),
                            contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(52.dp),
                        )
                    }

                    val fwdInteraction = remember { MutableInteractionSource() }
                    val fwdPressed by fwdInteraction.collectIsPressedAsState()
                    val fwdScale by animateFloatAsState(
                        targetValue = if (fwdPressed) 0.86f else 1f,
                        animationSpec = IcastsMotion.iosInteractiveSpring(),
                        label = "video_skip_fwd_scale",
                    )
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .graphicsLayer {
                                scaleX = fwdScale
                                scaleY = fwdScale
                            }
                            .clickable(
                                interactionSource = fwdInteraction,
                                indication = null,
                                onClick = {
                                    IcastsHaptics.tick(haptics)
                                    onSkipForward()
                                },
                            )
                            .padding(8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        SkipIntervalIcon(
                            seconds = playerState.skipForwardSeconds,
                            isForward = true,
                            tint = Color.White,
                            size = 40.dp,
                            contentDescription = "Skip forward ${playerState.skipForwardSeconds} seconds",
                        )
                    }
                }

                // Bottom section: Right-edge floating (...) More menu button + Full-width Translucent Glass Scrubber Capsule
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        // Chapter scrubbing tooltip centered above capsule
                        this@Column.AnimatedVisibility(
                            visible = isScrubbing,
                            enter = fadeIn() + scaleIn(initialScale = 0.92f),
                            exit = fadeOut() + scaleOut(targetScale = 0.92f),
                            modifier = Modifier.align(Alignment.Center),
                        ) {
                            Row(
                                modifier = Modifier
                                    .widthIn(max = 360.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.Black.copy(alpha = 0.72f))
                                    .border(0.75.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(50))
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

                        // Floating right-edge More (...) glass menu popover + circular button
                        Column(
                            modifier = Modifier.align(Alignment.BottomEnd),
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            this@Column.AnimatedVisibility(
                                visible = showMoreMenu,
                                enter = fadeIn() + scaleIn(initialScale = 0.88f, transformOrigin = androidx.compose.ui.graphics.TransformOrigin(1f, 1f)),
                                exit = fadeOut() + scaleOut(targetScale = 0.88f, transformOrigin = androidx.compose.ui.graphics.TransformOrigin(1f, 1f)),
                            ) {
                                VideoMoreGlassPopover(
                                    currentSpeed = playerState.playbackSpeed,
                                    sleepTimerOption = playerState.sleepTimerOption,
                                    onSelectSpeed = onSelectSpeed,
                                    onSelectSleepTimer = onSelectSleepTimer,
                                    onSwitchToAudio = {
                                        showMoreMenu = false
                                        onSwitchToAudio()
                                    },
                                    onOpenEpisodeInfo = {
                                        showMoreMenu = false
                                        onOpenEpisodeInfo()
                                    },
                                )
                            }

                            FrostedVideoCircle(
                                size = 42.dp,
                                onClick = {
                                    IcastsHaptics.tick(haptics)
                                    showMoreMenu = !showMoreMenu
                                },
                                modifier = Modifier.testTag("video_more_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreHoriz,
                                    contentDescription = "More playback options",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }

                    // Bottom full-width subtle Apple Music-style translucent capsule scrubber
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(50))
                            .background(Color.Black.copy(alpha = 0.28f))
                            .border(
                                width = 0.65.dp,
                                brush = Brush.verticalGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.24f),
                                        Color.White.copy(alpha = 0.08f),
                                    )
                                ),
                                shape = RoundedCornerShape(50),
                            )
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = formatTimeMs(effectivePosMs),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = Color.White,
                        )
                        val videoChapterFractions = remember(chapters, playerState.durationMs) {
                            if (playerState.durationMs <= 0L) emptyList()
                            else chapters.map { (it.startMs.toFloat() / playerState.durationMs.toFloat()).coerceIn(0f, 1f) }
                                .filter { it > 0.01f && it < 0.99f }
                        }
                        GlassSlider(
                            value = displayProgress,
                            onValueChange = { frac ->
                                isScrubbing = true
                                scrubFraction = frac
                                if (chapters.isNotEmpty() && playerState.durationMs > 0L) {
                                    val pos = (frac * playerState.durationMs).toLong()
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
                                isScrubbing = false
                                lastHapticChapterIdx = -1
                            },
                            trackHeight = 5.5.dp,
                            activeColor = Color.White,
                            chapterMarkers = videoChapterFractions,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "-${formatTimeMs(remainingMs)}",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = Color.White.copy(alpha = 0.90f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FrostedVideoCircle(
    size: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
    isPrimaryPlayPause: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = IcastsMotion.iosInteractiveSpring(),
        label = "video_circle_scale",
    )
    // Subtle Apple Music-style frosted translucency over SurfaceView (keeps video unobstructed)
    val fillBrush = Brush.verticalGradient(
        listOf(
            Color.Black.copy(alpha = if (isPrimaryPlayPause) 0.30f else 0.26f),
            Color.Black.copy(alpha = if (isPrimaryPlayPause) 0.38f else 0.32f),
        )
    )
    val rimBrush = Brush.verticalGradient(
        listOf(
            Color.White.copy(alpha = if (isPrimaryPlayPause) 0.30f else 0.24f),
            Color.White.copy(alpha = 0.08f),
        )
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(fillBrush)
                .border(0.65.dp, rimBrush, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

@Composable
private fun VideoGlassVolumeCapsule(
    volumeFraction: Float,
    onVolumeChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val clamped = volumeFraction.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .width(172.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.Black.copy(alpha = 0.28f))
                .border(
                    width = 0.65.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.26f),
                            Color.White.copy(alpha = 0.08f),
                        )
                    ),
                    shape = RoundedCornerShape(50),
                )
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .height(28.dp)
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val next = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                            onVolumeChange(next)
                        }
                    }
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            val next = (change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                            onVolumeChange(next)
                        }
                    },
                contentAlignment = Alignment.CenterStart,
            ) {
                // Translucent track rail
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.28f)),
                )
                // Active volume fill
                Box(
                    modifier = Modifier
                        .fillMaxWidth(clamped.coerceAtLeast(0.06f))
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White),
                )
            }
            Icon(
                imageVector = Icons.Rounded.VolumeUp,
                contentDescription = "Volume",
                tint = Color.White,
                modifier = Modifier.size(18.dp),
            )
        }
        }
    }
}

@Composable
private fun VideoMoreGlassPopover(
    currentSpeed: Float,
    sleepTimerOption: SleepTimerOption,
    onSelectSpeed: (Float) -> Unit,
    onSelectSleepTimer: (SleepTimerOption) -> Unit,
    onSwitchToAudio: () -> Unit,
    onOpenEpisodeInfo: () -> Unit,
) {
    val speedOptions = remember { listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f) }
    val sleepOptions = remember {
        listOf(
            SleepTimerOption.OFF,
            SleepTimerOption.FIFTEEN,
            SleepTimerOption.THIRTY,
            SleepTimerOption.END_OF_EPISODE,
        )
    }

    Column(
        modifier = Modifier
            .width(248.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF14171D).copy(alpha = 0.72f))
            .border(
                width = 0.65.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.28f),
                        Color.White.copy(alpha = 0.08f),
                    )
                ),
                shape = RoundedCornerShape(22.dp),
            )
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Playback Speed quick row
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Outlined.Speed, contentDescription = null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(16.dp))
                Text(
                    text = "Playback Speed",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White.copy(alpha = 0.85f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                speedOptions.forEach { sp ->
                    val selected = abs(currentSpeed - sp) < 0.04f
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) Color.White else Color.White.copy(alpha = 0.14f))
                            .clickable { onSelectSpeed(sp) }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = formatSpeedLabel(sp),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) Color(0xFF101216) else Color.White,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.14f))

        // Sleep Timer quick chips
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Outlined.Bedtime, contentDescription = null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(16.dp))
                Text(
                    text = "Sleep Timer",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White.copy(alpha = 0.85f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                sleepOptions.forEach { opt ->
                    val selected = sleepTimerOption == opt
                    val shortLabel = when (opt) {
                        SleepTimerOption.OFF -> "Off"
                        SleepTimerOption.END_OF_EPISODE -> "End"
                        else -> opt.label
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) Color.White else Color.White.copy(alpha = 0.14f))
                            .clickable { onSelectSleepTimer(opt) }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = shortLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) Color(0xFF101216) else Color.White,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.14f))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onSwitchToAudio)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Outlined.Headphones, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            Text(
                text = "Switch to Audio Mode",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onOpenEpisodeInfo)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Outlined.Info, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            Text(
                text = "Episode Details",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
