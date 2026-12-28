package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.EpisodeEntity
import com.example.data.model.PodcastEntity
import com.example.ui.glass.LocalAppearanceSettings
import com.example.ui.glass.icastsSurfaceGlass
import com.example.ui.theme.IcastsCyan
import com.example.ui.theme.IcastsEmerald
import com.example.ui.theme.IcastsHaptics
import com.example.ui.theme.IcastsRose
import com.example.ui.theme.LocalIcastsColors
import com.example.ui.theme.iosPressScale
import java.util.Locale
import kotlin.math.abs

@Composable
fun PodcastArtwork(
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp,
) {
    val placeholderPainter = painterResource(R.drawable.img_podcast_placeholder)
    val palette = LocalIcastsColors.current
    AsyncImage(
        model = url?.takeIf { it.isNotBlank() } ?: R.drawable.img_podcast_placeholder,
        contentDescription = contentDescription,
        placeholder = placeholderPainter,
        error = placeholderPainter,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(palette.surfaceHighest),
    )
}

@Composable
fun IcastsLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    tint: Color = Color.White,
) {
    Canvas(modifier = modifier.size(size)) {
        val stroke = Stroke(width = this.size.minDimension * 0.11f, cap = StrokeCap.Round)
        val w = this.size.width
        val h = this.size.height
        val grad = Brush.linearGradient(
            colors = listOf(Color.White, IcastsCyan.copy(alpha = 0.9f)),
            start = Offset(0f, 0f),
            end = Offset(w, h),
        )
        drawArc(
            brush = grad,
            startAngle = 205f,
            sweepAngle = 130f,
            useCenter = false,
            topLeft = Offset(w * 0.08f, h * 0.14f),
            size = Size(w * 0.84f, h * 0.84f),
            style = stroke,
        )
        drawArc(
            color = tint.copy(alpha = 0.92f),
            startAngle = 205f,
            sweepAngle = 130f,
            useCenter = false,
            topLeft = Offset(w * 0.22f, h * 0.28f),
            size = Size(w * 0.56f, h * 0.56f),
            style = stroke,
        )
        drawCircle(
            color = tint,
            radius = this.size.minDimension * 0.09f,
            center = Offset(w * 0.5f, h * 0.62f),
        )
    }
}

@Composable
fun IcastsLogoBadge(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    accent: Color = IcastsCyan,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.85f),
                        Color(0xFF28559A),
                    )
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.36f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        IcastsLogoMark(size = size * 0.62f, tint = Color.White)
    }
}

@Composable
fun ExplicitMiniBadge(
    modifier: Modifier = Modifier,
    tint: Color = Color(0xFFB5B8C0),
) {
    Box(
        modifier = modifier
            .size(14.dp)
            .clip(RoundedCornerShape(3.5.dp))
            .background(tint),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "E",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.sp,
                lineHeight = 9.sp,
                fontWeight = FontWeight.ExtraBold,
            ),
            color = Color(0xFF0E1014),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun QuickPickGroupedCard(
    episodes: List<EpisodeEntity>,
    cardWidth: Dp,
    onPlayEpisode: (EpisodeEntity) -> Unit,
    onEpisodeMore: (EpisodeEntity) -> Unit,
    onEpisodeLongClick: ((EpisodeEntity) -> Unit)? = null,
    onEpisodeContextMenuWithBounds: ((EpisodeEntity, Rect?) -> Unit)? = null,
    currentEpisodeId: String? = null,
    modifier: Modifier = Modifier,
) {
    val palette = LocalIcastsColors.current
    val haptics = LocalHapticFeedback.current
    val reduceMotion = LocalAppearanceSettings.current.reduceMotion
    Column(
        modifier = modifier
            .width(cardWidth)
            .icastsSurfaceGlass(
                shape = RoundedCornerShape(20.dp),
                elevation = 5.dp,
            ),
    ) {
        episodes.forEachIndexed { index, episode ->
            var rowBounds by remember(episode.id) { mutableStateOf<Rect?>(null) }
            val isCurrent = episode.id == currentEpisodeId
            val triggerMenu: (() -> Unit)? = when {
                onEpisodeContextMenuWithBounds != null -> {
                    {
                        IcastsHaptics.confirm(haptics)
                        onEpisodeContextMenuWithBounds(episode, rowBounds)
                    }
                }
                onEpisodeLongClick != null -> {
                    {
                        IcastsHaptics.confirm(haptics)
                        onEpisodeLongClick(episode)
                    }
                }
                else -> null
            }
            val rowInteraction = remember(episode.id) { MutableInteractionSource() }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { rowBounds = it.boundsInWindow() }
                    .then(
                        if (isCurrent) Modifier.background(palette.accent.copy(alpha = if (palette.isLight) 0.10f else 0.14f))
                        else Modifier
                    )
                    .iosPressScale(rowInteraction, pressedScale = 0.98f, reduceMotion = reduceMotion)
                    .combinedClickable(
                        interactionSource = rowInteraction,
                        indication = null,
                        onClick = { onPlayEpisode(episode) },
                        onLongClick = triggerMenu,
                    )
                    .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PodcastArtwork(
                    url = episode.artworkUrl,
                    contentDescription = episode.title,
                    cornerRadius = 10.dp,
                    modifier = Modifier
                        .size(48.dp)
                        .border(
                            width = if (isCurrent) 1.dp else 0.5.dp,
                            color = if (isCurrent) palette.accent.copy(alpha = 0.7f) else palette.rimSubtle,
                            shape = RoundedCornerShape(10.dp),
                        ),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = episode.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = if (isCurrent) palette.accent else palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        if (episode.isFavourite) {
                            Icon(
                                painter = painterResource(R.drawable.ic_sf_heart_fill),
                                contentDescription = "Favourite",
                                tint = Color(0xFFFF6B57),
                                modifier = Modifier.size(12.dp),
                            )
                        }
                        if (episode.localFilePath != null) {
                            Icon(
                                imageVector = Icons.Rounded.DownloadDone,
                                contentDescription = "Downloaded",
                                tint = IcastsEmerald,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                        if (episode.explicit) {
                            ExplicitMiniBadge(tint = palette.textSecondary)
                        }
                        Text(
                            text = buildString {
                                append(episode.podcastTitle)
                                if (episode.durationMs > 0L) {
                                    append(" • ${formatDurationShort(episode.durationMs)}")
                                }
                            },
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable {
                            IcastsHaptics.tick(haptics)
                            if (onEpisodeContextMenuWithBounds != null) {
                                onEpisodeContextMenuWithBounds(episode, rowBounds)
                            } else {
                                onEpisodeMore(episode)
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_sf_ellipsis_vertical),
                        contentDescription = "More options",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            if (index < episodes.lastIndex) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 72.dp, end = 12.dp)
                        .height(0.6.dp)
                        .background(palette.hairline),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FeaturedPodcastCard(
    podcast: PodcastEntity,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onLongClickWithBounds: ((Rect?) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val reduceMotion = LocalAppearanceSettings.current.reduceMotion
    val interaction = remember { MutableInteractionSource() }
    var cardBounds by remember(podcast.feedUrl) { mutableStateOf<Rect?>(null) }
    val triggerMenu: (() -> Unit)? = when {
        onLongClickWithBounds != null -> {
            {
                IcastsHaptics.confirm(haptics)
                onLongClickWithBounds(cardBounds)
            }
        }
        onLongClick != null -> {
            {
                IcastsHaptics.confirm(haptics)
                onLongClick()
            }
        }
        else -> null
    }
    Box(
        modifier = modifier
            .width(232.dp)
            .aspectRatio(0.84f)
            .onGloballyPositioned { cardBounds = it.boundsInWindow() }
            .iosPressScale(interaction, pressedScale = 0.96f, reduceMotion = reduceMotion)
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF141618))
            .border(0.65.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
                onLongClick = triggerMenu,
            ),
    ) {
        PodcastArtwork(
            url = podcast.artworkUrl,
            contentDescription = podcast.title,
            cornerRadius = 0.dp,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.52f to Color.Black.copy(alpha = 0.12f),
                        0.76f to Color.Black.copy(alpha = 0.68f),
                        1.0f to Color.Black.copy(alpha = 0.92f),
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (podcast.category.isNotBlank()) {
                Text(
                    text = podcast.category,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = podcast.title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = buildString {
                    append(podcast.author.ifBlank { "Podcast" })
                    if (podcast.episodeCount > 0) append(" • ${podcast.episodeCount} ep")
                },
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.74f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Tall editorial portrait card for Home "Top Picks for You" matching VIVI_243c2f61,
 * with a dynamic cover-tinted bottom caption panel instead of a fixed red accent.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TopPickEditorialCard(
    podcast: PodcastEntity,
    tintColor: Color,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onLongClickWithBounds: ((Rect?) -> Unit)? = null,
    onClickWithBounds: ((Rect?) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val reduceMotion = LocalAppearanceSettings.current.reduceMotion
    val interaction = remember { MutableInteractionSource() }
    var cardBounds by remember(podcast.feedUrl) { mutableStateOf<Rect?>(null) }
    var artBounds by remember(podcast.feedUrl) { mutableStateOf<Rect?>(null) }
    val triggerMenu: (() -> Unit)? = when {
        onLongClickWithBounds != null -> {
            {
                IcastsHaptics.confirm(haptics)
                onLongClickWithBounds(cardBounds)
            }
        }
        onLongClick != null -> {
            {
                IcastsHaptics.confirm(haptics)
                onLongClick()
            }
        }
        else -> null
    }
    val cardPalette = listOf(
        Color(0xFF283A52),
        Color(0xFF42314A),
        Color(0xFF1E423F),
        Color(0xFF4B372B),
        Color(0xFF2E3548),
    )
    val baseTint = rememberColorBlend(
        primary = tintColor,
        fallback = cardPalette[stableAccentIndex(podcast.feedUrl, cardPalette.size)],
    )
    Column(
        modifier = modifier
            .width(218.dp)
            .onGloballyPositioned { cardBounds = it.boundsInWindow() }
            .iosPressScale(interaction, pressedScale = 0.96f, reduceMotion = reduceMotion)
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(22.dp),
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.35f),
                spotColor = Color.Black.copy(alpha = 0.40f),
            )
            .clip(RoundedCornerShape(22.dp))
            .background(baseTint)
            .border(
                width = 0.8.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.08f))
                ),
                shape = RoundedCornerShape(22.dp),
            )
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = { onClickWithBounds?.invoke(artBounds) ?: onClick() },
                onLongClick = triggerMenu,
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(202.dp)
                .onGloballyPositioned { artBounds = it.boundsInWindow() },
        ) {
            PodcastArtwork(
                url = podcast.artworkUrl,
                contentDescription = podcast.title,
                cornerRadius = 0.dp,
                modifier = Modifier.fillMaxSize(),
            )
            // Soft bottom fade into the tinted caption footer
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(52.dp)
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            1.0f to baseTint,
                        )
                    )
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        0.0f to baseTint,
                        1.0f to baseTint.copy(alpha = 0.90f),
                    )
                )
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (podcast.category.isNotBlank()) {
                Text(
                    text = podcast.category.uppercase(Locale.getDefault()),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                    ),
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = podcast.title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = buildString {
                    append(podcast.author.ifBlank { "Featured Show" })
                    if (podcast.episodeCount > 0) append(" • ${podcast.episodeCount} ep")
                },
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun rememberColorBlend(primary: Color, fallback: Color): Color {
    // Keep footer rich and dark enough for crisp white caption legibility
    val r = (primary.red * 0.45f + fallback.red * 0.55f) * 0.72f
    val g = (primary.green * 0.45f + fallback.green * 0.55f) * 0.72f
    val b = (primary.blue * 0.45f + fallback.blue * 0.55f) * 0.72f
    return Color(r.coerceIn(0.08f, 0.34f), g.coerceIn(0.08f, 0.34f), b.coerceIn(0.10f, 0.38f), 1f)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EpisodeRowItem(
    episode: EpisodeEntity,
    onPlay: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
    showArtwork: Boolean = true,
    onContextMenuWithBounds: ((Rect?) -> Unit)? = null,
) {
    val palette = LocalIcastsColors.current
    val haptics = LocalHapticFeedback.current
    val reduceMotion = LocalAppearanceSettings.current.reduceMotion
    val interaction = remember { MutableInteractionSource() }
    var rowBounds by remember(episode.id) { mutableStateOf<Rect?>(null) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { rowBounds = it.boundsInWindow() }
            .iosPressScale(interaction, pressedScale = 0.985f, reduceMotion = reduceMotion)
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surfaceElevated)
            .border(0.6.dp, palette.hairline, RoundedCornerShape(16.dp))
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = onPlay,
                onLongClick = onContextMenuWithBounds?.let { cb ->
                    {
                        IcastsHaptics.confirm(haptics)
                        cb(rowBounds)
                    }
                },
            )
            .padding(start = 10.dp, end = 2.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (showArtwork) {
            PodcastArtwork(
                url = episode.artworkUrl,
                contentDescription = episode.title,
                cornerRadius = 11.dp,
                modifier = Modifier.size(54.dp),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = episode.title,
                style = MaterialTheme.typography.titleSmall,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (episode.isFavourite) {
                    Icon(
                        painter = painterResource(R.drawable.ic_sf_heart_fill),
                        contentDescription = null,
                        tint = IcastsRose,
                        modifier = Modifier.size(13.dp),
                    )
                }
                if (episode.localFilePath != null) {
                    Icon(
                        imageVector = Icons.Rounded.DownloadDone,
                        contentDescription = "Downloaded",
                        tint = IcastsEmerald,
                        modifier = Modifier.size(14.dp),
                    )
                }
                if (episode.isPlayed) {
                    Icon(
                        painter = painterResource(R.drawable.ic_sf_checkmark_circle_fill),
                        contentDescription = "Played",
                        tint = palette.textTertiary,
                        modifier = Modifier.size(13.dp),
                    )
                }
                Text(
                    text = buildString {
                        append(episode.podcastTitle)
                        if (episode.durationMs > 0L) {
                            append(" • ${formatDurationShort(episode.durationMs)}")
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (episode.positionMs > 10_000L && episode.durationMs > 0L && !episode.isPlayed) {
                val frac = (episode.positionMs.toFloat() / episode.durationMs.toFloat()).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .fillMaxWidth(0.75f)
                        .height(3.dp)
                        .clip(RoundedCornerShape(50))
                        .background(palette.chipFill),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(frac)
                            .height(3.dp)
                            .clip(RoundedCornerShape(50))
                            .background(palette.accent),
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clickable {
                    IcastsHaptics.tick(haptics)
                    if (onContextMenuWithBounds != null) onContextMenuWithBounds(rowBounds)
                    else onMore()
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_sf_ellipsis_vertical),
                contentDescription = "More options",
                tint = palette.textSecondary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ContinueListeningCard(
    episode: EpisodeEntity,
    onPlay: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onLongClickWithBounds: ((Rect?) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = LocalIcastsColors.current
    val haptics = LocalHapticFeedback.current
    val reduceMotion = LocalAppearanceSettings.current.reduceMotion
    val interaction = remember { MutableInteractionSource() }
    var cardBounds by remember(episode.id) { mutableStateOf<Rect?>(null) }
    val triggerMenu: (() -> Unit)? = when {
        onLongClickWithBounds != null -> {
            {
                IcastsHaptics.confirm(haptics)
                onLongClickWithBounds(cardBounds)
            }
        }
        onLongClick != null -> {
            {
                IcastsHaptics.confirm(haptics)
                onLongClick()
            }
        }
        else -> null
    }
    Column(
        modifier = modifier
            .width(164.dp)
            .onGloballyPositioned { cardBounds = it.boundsInWindow() }
            .iosPressScale(interaction, pressedScale = 0.96f, reduceMotion = reduceMotion)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = onPlay,
                onLongClick = triggerMenu,
            ),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Box(
            modifier = Modifier
                .size(164.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(0.6.dp, palette.hairline, RoundedCornerShape(16.dp)),
        ) {
            PodcastArtwork(
                url = episode.artworkUrl,
                contentDescription = episode.title,
                cornerRadius = 16.dp,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .align(Alignment.Center)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.42f))
                    .border(1.dp, Color.White.copy(alpha = 0.52f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_sf_play_fill),
                    contentDescription = "Play",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
            if (episode.positionMs > 0L && episode.durationMs > 0L) {
                val frac = (episode.positionMs.toFloat() / episode.durationMs.toFloat()).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Color.Black.copy(alpha = 0.55f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(frac)
                            .height(3.dp)
                            .background(Color.White),
                    )
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = episode.title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = episode.podcastTitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PodcastSquareTile(
    podcast: PodcastEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClickWithBounds: ((Rect?) -> Unit)? = null,
    onClickWithBounds: ((Rect?) -> Unit)? = null,
) {
    val palette = LocalIcastsColors.current
    val haptics = LocalHapticFeedback.current
    val reduceMotion = LocalAppearanceSettings.current.reduceMotion
    val interaction = remember { MutableInteractionSource() }
    var artBounds by remember(podcast.feedUrl) { mutableStateOf<Rect?>(null) }
    var cardBounds by remember(podcast.feedUrl) { mutableStateOf<Rect?>(null) }
    Column(
        modifier = modifier
            .onGloballyPositioned { cardBounds = it.boundsInWindow() }
            .iosPressScale(interaction, pressedScale = 0.96f, reduceMotion = reduceMotion)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = { onClickWithBounds?.invoke(artBounds) ?: onClick() },
                onLongClick = onLongClickWithBounds?.let { cb ->
                    {
                        IcastsHaptics.confirm(haptics)
                        cb(cardBounds)
                    }
                },
            ),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        PodcastArtwork(
            url = podcast.artworkUrl,
            contentDescription = podcast.title,
            cornerRadius = 18.dp,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .onGloballyPositioned { artBounds = it.boundsInWindow() }
                .shadow(
                    elevation = 5.dp,
                    shape = RoundedCornerShape(18.dp),
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = if (palette.isLight) 0.12f else 0.35f),
                    spotColor = Color.Black.copy(alpha = if (palette.isLight) 0.16f else 0.40f),
                )
                .border(
                    width = 0.7.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (palette.isLight) 0.65f else 0.24f),
                            palette.hairline,
                        )
                    ),
                    shape = RoundedCornerShape(18.dp),
                ),
        )
        Text(
            text = podcast.title,
            style = MaterialTheme.typography.titleSmall,
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = podcast.author.ifBlank { podcast.category },
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

fun formatTimeMs(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L) / 1000L).toInt()
    val hours = totalSec / 3600
    val minutes = (totalSec % 3600) / 60
    val seconds = totalSec % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}

fun formatDurationShort(ms: Long): String {
    val totalMin = (ms.coerceAtLeast(0L) / 60_000L).toInt()
    if (totalMin < 1) return formatTimeMs(ms)
    val hours = totalMin / 60
    val mins = totalMin % 60
    return if (hours > 0) "${hours}h ${mins}m" else "${mins}m"
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return ""
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1.0) String.format(Locale.US, "%.1f MB", mb)
    else "${(bytes / 1024L).coerceAtLeast(1)} KB"
}

fun containsArabic(text: String): Boolean {
    return text.any { ch -> ch in '\u0600'..'\u06FF' || ch in '\u0750'..'\u077F' }
}

fun greetingText(): String {
    val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    return when {
        hour < 12 -> "Good morning"
        hour < 18 -> "Good afternoon"
        else -> "Good evening"
    }
}

fun stableAccentIndex(key: String, size: Int): Int {
    if (size <= 0) return 0
    return abs(key.hashCode()) % size
}
