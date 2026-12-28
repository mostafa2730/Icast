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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription as semanticsContentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.EpisodeEntity
import com.example.data.model.PodcastEntity
import com.example.ui.glass.LocalAppearanceSettings
import com.example.ui.theme.ApplePodcastsPurple
import com.example.ui.theme.IcastsEmerald
import com.example.ui.theme.IcastsHaptics
import com.example.ui.theme.LocalIcastsColors
import com.example.ui.theme.iosPressScale
import com.example.ui.theme.readableOnAccent
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Dynamic Apple Podcasts-style circular skip icon displaying the exact jump interval
 * (e.g. 10, 15, 30, 45, 60) with a razor-sharp curved arrow vector.
 */
@Composable
fun SkipIntervalIcon(
    seconds: Int,
    isForward: Boolean,
    tint: Color = Color.White,
    size: Dp = 36.dp,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { semanticsContentDescription = contentDescription }
                } else Modifier
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = this.size.minDimension * 0.08f
            val pad = strokePx * 1.45f
            val arcSize = Size(this.size.width - pad * 2f, this.size.height - pad * 2f)
            val topLeft = Offset(pad, pad + strokePx * 0.35f)
            val startAngle = if (isForward) -65f else -115f
            val sweepAngle = if (isForward) 295f else -295f

            drawArc(
                color = tint,
                startAngle = startAngle,
                sweepAngle = sweepAngle,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )

            // Crisp directional arrowhead at the top notch
            val cx = this.size.width / 2f
            val topY = topLeft.y
            val arrowLen = this.size.minDimension * 0.16f
            val dir = if (isForward) 1f else -1f
            val tipX = cx + dir * (arcSize.width * 0.13f)
            val tipY = topY + strokePx * 0.2f
            val arrowPath = Path().apply {
                moveTo(tipX - dir * arrowLen * 0.65f, tipY - arrowLen * 0.72f)
                lineTo(tipX + dir * arrowLen * 0.18f, tipY + arrowLen * 0.05f)
                lineTo(tipX - dir * arrowLen * 0.72f, tipY + arrowLen * 0.68f)
            }
            drawPath(
                path = arrowPath,
                color = tint,
                style = Stroke(
                    width = strokePx,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
        }
        val fontSize = (size.value * 0.30f).coerceIn(9.5f, 15.5f).sp
        Text(
            text = seconds.toString(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = fontSize,
                lineHeight = fontSize,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum",
            ),
            color = tint,
            maxLines = 1,
            modifier = Modifier.padding(top = size * 0.06f),
        )
    }
}

fun formatSpeedLabel(speed: Float): String {
    val rounded = (speed * 100f).roundToInt() / 100f
    return when {
        abs(rounded - rounded.roundToInt()) < 0.01f -> "${rounded.roundToInt()}×"
        abs(rounded * 10f - (rounded * 10f).roundToInt()) < 0.01f ->
            String.format(Locale.US, "%.1f×", rounded)
        else -> String.format(Locale.US, "%.2f×", rounded)
    }
}

fun formatEpisodeDateLabel(publishedAtMs: Long): String {
    if (publishedAtMs <= 0L) return ""
    val now = Calendar.getInstance()
    val pub = Calendar.getInstance().apply { timeInMillis = publishedAtMs }
    val diffMs = (now.timeInMillis - publishedAtMs).coerceAtLeast(0L)
    val diffHours = diffMs / 3_600_000L
    val sameYear = now.get(Calendar.YEAR) == pub.get(Calendar.YEAR)
    return when {
        diffHours < 1L -> "Just now"
        diffHours < 24L && now.get(Calendar.DAY_OF_YEAR) == pub.get(Calendar.DAY_OF_YEAR) -> "Today"
        diffHours < 48L && now.get(Calendar.DAY_OF_YEAR) - pub.get(Calendar.DAY_OF_YEAR) == 1 && sameYear -> "Yesterday"
        sameYear -> SimpleDateFormat("MMM d", Locale.US).format(Date(publishedAtMs))
        else -> SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(publishedAtMs))
    }
}

fun formatRemainingLabel(episode: EpisodeEntity): String {
    val dur = episode.durationMs
    if (dur <= 0L) return ""
    val rem = if (episode.positionMs > 10_000L && !episode.isPlayed) {
        (dur - episode.positionMs).coerceAtLeast(60_000L)
    } else dur
    val text = formatDurationShort(rem)
    return if (episode.positionMs > 10_000L && !episode.isPlayed) "$text left" else text
}

/**
 * Apple Podcasts "Up Next" horizontal editorial card with clean rounded artwork,
 * release eyebrow, episode title, show name, inline Play pill, and hairline progress bar.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun UpNextEpisodeCard(
    episode: EpisodeEntity,
    accent: Color = ApplePodcastsPurple,
    onPlay: () -> Unit,
    onMore: () -> Unit,
    onLongClickWithBounds: ((Rect?) -> Unit)? = null,
    isCurrentlyPlaying: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val palette = LocalIcastsColors.current
    val haptics = LocalHapticFeedback.current
    val reduceMotion = LocalAppearanceSettings.current.reduceMotion
    val interaction = remember(episode.id) { MutableInteractionSource() }
    var cardBounds by remember(episode.id) { mutableStateOf<Rect?>(null) }

    val hasProgress = episode.positionMs > 10_000L && episode.durationMs > 0L && !episode.isPlayed
    val progressFraction = if (hasProgress) {
        (episode.positionMs.toFloat() / episode.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Column(
        modifier = modifier
            .width(248.dp)
            .onGloballyPositioned { cardBounds = it.boundsInWindow() }
            .iosPressScale(interaction, pressedScale = 0.97f, reduceMotion = reduceMotion)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = onPlay,
                onLongClick = onLongClickWithBounds?.let { cb ->
                    {
                        IcastsHaptics.confirm(haptics)
                        cb(cardBounds)
                    }
                },
            ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
                .shadow(
                    elevation = 7.dp,
                    shape = RoundedCornerShape(18.dp),
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = if (palette.isLight) 0.14f else 0.36f),
                    spotColor = Color.Black.copy(alpha = if (palette.isLight) 0.18f else 0.42f),
                )
                .clip(RoundedCornerShape(18.dp))
                .border(
                    width = if (isCurrentlyPlaying) 1.2.dp else 0.75.dp,
                    brush = if (isCurrentlyPlaying) {
                        Brush.verticalGradient(listOf(accent.copy(alpha = 0.95f), accent.copy(alpha = 0.45f)))
                    } else {
                        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.28f), palette.hairline))
                    },
                    shape = RoundedCornerShape(18.dp),
                ),
        ) {
            PodcastArtwork(
                url = episode.artworkUrl,
                contentDescription = episode.title,
                cornerRadius = 18.dp,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.55f to Color.Black.copy(alpha = 0.16f),
                            1.0f to Color.Black.copy(alpha = 0.72f),
                        )
                    )
            )
            // Bottom overlay play pill + optional video indicator
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (isCurrentlyPlaying) accent else Color.White.copy(alpha = 0.94f))
                        .border(0.6.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(50))
                        .clickable {
                            IcastsHaptics.tick(haptics)
                            onPlay()
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val pillInk = if (isCurrentlyPlaying) readableOnAccent(accent) else Color.Black
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = if (isCurrentlyPlaying) "Playing" else "Play",
                        tint = pillInk,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = if (isCurrentlyPlaying) "Playing" else formatRemainingLabel(episode).ifBlank { "Play" },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = pillInk,
                        maxLines = 1,
                    )
                }

                if (!episode.videoUrl.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.Black.copy(alpha = 0.62f))
                            .border(0.6.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(50))
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "VIDEO",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.5.sp,
                            ),
                            color = Color.White,
                        )
                    }
                }
            }
            if (hasProgress) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Color.White.copy(alpha = 0.24f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFraction)
                            .height(3.dp)
                            .background(accent),
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val dateLabel = formatEpisodeDateLabel(episode.publishedAtMs)
                Text(
                    text = dateLabel.ifBlank { episode.podcastTitle }.uppercase(Locale.US),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.3.sp,
                    ),
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable {
                            IcastsHaptics.tick(haptics)
                            if (onLongClickWithBounds != null) onLongClickWithBounds(cardBounds) else onMore()
                        },
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_sf_ellipsis),
                        contentDescription = "More options",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            Text(
                text = episode.title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = palette.textPrimary,
                maxLines = 2,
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

/**
 * Apple Podcasts ranked show row for Explore "Top Shows" shelf.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RankedPodcastRow(
    rank: Int,
    podcast: PodcastEntity,
    onClick: () -> Unit,
    onLongClickWithBounds: ((Rect?) -> Unit)? = null,
    onClickWithBounds: ((Rect?) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = LocalIcastsColors.current
    val haptics = LocalHapticFeedback.current
    val reduceMotion = LocalAppearanceSettings.current.reduceMotion
    val interaction = remember(podcast.feedUrl) { MutableInteractionSource() }
    var artBounds by remember(podcast.feedUrl) { mutableStateOf<Rect?>(null) }
    var rowBounds by remember(podcast.feedUrl) { mutableStateOf<Rect?>(null) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { rowBounds = it.boundsInWindow() }
            .iosPressScale(interaction, pressedScale = 0.985f, reduceMotion = reduceMotion)
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = { onClickWithBounds?.invoke(artBounds) ?: onClick() },
                onLongClick = onLongClickWithBounds?.let { cb ->
                    {
                        IcastsHaptics.confirm(haptics)
                        cb(rowBounds)
                    }
                },
            )
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PodcastArtwork(
            url = podcast.artworkUrl,
            contentDescription = podcast.title,
            cornerRadius = 12.dp,
            modifier = Modifier
                .size(56.dp)
                .onGloballyPositioned { artBounds = it.boundsInWindow() }
                .border(0.6.dp, palette.rimSubtle, RoundedCornerShape(12.dp)),
        )
        Text(
            text = rank.toString(),
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum",
            ),
            color = palette.textPrimary,
            modifier = Modifier.width(20.dp),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = podcast.title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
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
}

/**
 * Apple Podcasts-style Show Detail episode row with date eyebrow, bold title,
 * 2-line preview, inline purple play pill with progress bar, and crisp divider rhythm.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ApplePodcastsEpisodeRow(
    episode: EpisodeEntity,
    accent: Color = ApplePodcastsPurple,
    onPlay: () -> Unit,
    onMore: () -> Unit,
    onContextMenuWithBounds: ((Rect?) -> Unit)? = null,
    onTitleClick: (() -> Unit)? = null,
    showDivider: Boolean = true,
    isCurrentlyPlaying: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val palette = LocalIcastsColors.current
    val haptics = LocalHapticFeedback.current
    val reduceMotion = LocalAppearanceSettings.current.reduceMotion
    val interaction = remember(episode.id) { MutableInteractionSource() }
    var rowBounds by remember(episode.id) { mutableStateOf<Rect?>(null) }
    val dateLabel = remember(episode.publishedAtMs) { formatEpisodeDateLabel(episode.publishedAtMs) }
    val hasProgress = episode.positionMs > 10_000L && episode.durationMs > 0L && !episode.isPlayed
    val frac = if (hasProgress) (episode.positionMs.toFloat() / episode.durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    Column(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { rowBounds = it.boundsInWindow() }
            .iosPressScale(interaction, pressedScale = 0.99f, reduceMotion = reduceMotion)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = onTitleClick ?: onPlay,
                onLongClick = onContextMenuWithBounds?.let { cb ->
                    {
                        IcastsHaptics.confirm(haptics)
                        cb(rowBounds)
                    }
                },
            )
            .padding(top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (dateLabel.isNotBlank() || episode.episodeNumber != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (dateLabel.isNotBlank()) {
                    Text(
                        text = dateLabel.uppercase(Locale.US),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.3.sp,
                        ),
                        color = palette.textSecondary,
                    )
                }
                if (episode.episodeNumber != null) {
                    Text(
                        text = "EP ${episode.episodeNumber}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = palette.textTertiary,
                    )
                }
                if (!episode.videoUrl.isNullOrBlank()) {
                    Text(
                        text = "• VIDEO",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = accent,
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (episode.explicit) {
                ExplicitMiniBadge(tint = palette.textSecondary)
            }
            Text(
                text = episode.title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.2).sp,
                ),
                color = when {
                    isCurrentlyPlaying -> accent
                    episode.isPlayed -> palette.textSecondary
                    else -> palette.textPrimary
                },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (episode.description.isNotBlank()) {
            Text(
                text = episode.description.replace(Regex("\\s+"), " ").trim(),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 13.5.sp,
                    lineHeight = 18.sp,
                ),
                color = palette.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Inline Apple Podcasts Play / Resume pill
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .background(
                            when {
                                isCurrentlyPlaying -> accent
                                episode.isPlayed -> palette.chipFill
                                else -> accent.copy(alpha = 0.16f)
                            }
                        )
                        .border(
                            width = 0.65.dp,
                            color = when {
                                isCurrentlyPlaying -> accent
                                episode.isPlayed -> palette.hairline
                                else -> accent.copy(alpha = 0.42f)
                            },
                            shape = RoundedCornerShape(50),
                        )
                        .clickable {
                            IcastsHaptics.tick(haptics)
                            onPlay()
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    val pillTextInk = when {
                        isCurrentlyPlaying -> readableOnAccent(accent)
                        episode.isPlayed -> palette.textSecondary
                        else -> accent
                    }
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = if (isCurrentlyPlaying) "Playing episode" else "Play episode",
                        tint = pillTextInk,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = when {
                            isCurrentlyPlaying -> "Playing"
                            episode.isPlayed -> "Played"
                            hasProgress -> formatRemainingLabel(episode)
                            episode.durationMs > 0L -> formatDurationShort(episode.durationMs)
                            else -> "Play"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = pillTextInk,
                    )
                }

                if (hasProgress) {
                    Box(
                        modifier = Modifier
                            .width(56.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(50))
                            .background(palette.chipFill),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(frac)
                                .height(3.dp)
                                .clip(RoundedCornerShape(50))
                                .background(accent),
                        )
                    }
                }

                if (episode.localFilePath != null) {
                    Icon(
                        imageVector = Icons.Rounded.DownloadDone,
                        contentDescription = "Downloaded",
                        tint = IcastsEmerald,
                        modifier = Modifier.size(16.dp),
                    )
                }
                if (episode.isFavourite) {
                    Icon(
                        painter = painterResource(R.drawable.ic_sf_star_fill),
                        contentDescription = "Saved",
                        tint = accent,
                        modifier = Modifier.size(14.dp),
                    )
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
                    painter = painterResource(R.drawable.ic_sf_ellipsis),
                    contentDescription = "Episode options",
                    tint = palette.textSecondary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        if (showDivider) {
            HorizontalDivider(color = palette.hairline, thickness = 0.6.dp)
        }
    }
}
