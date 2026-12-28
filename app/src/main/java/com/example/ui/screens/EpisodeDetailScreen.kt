package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ChapterItem
import com.example.data.model.EpisodeEntity
import com.example.data.model.PodcastExpansionHelpers
import com.example.data.model.TranscriptSegment
import com.example.ui.components.ExplicitMiniBadge
import com.example.ui.components.PodcastArtwork
import com.example.ui.components.formatDurationShort
import com.example.ui.components.formatEpisodeDateLabel
import com.example.ui.components.formatFileSize
import com.example.ui.components.formatRemainingLabel
import com.example.ui.components.formatTimeMs
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.example.ui.glass.GlassIconButton
import com.example.ui.glass.LocalAppearanceSettings
import com.example.ui.glass.icastsSurfaceGlass
import com.example.ui.theme.ApplePodcastsPurple
import com.example.ui.theme.IcastsEmerald
import com.example.ui.theme.IcastsHaptics
import com.example.ui.theme.IcastsMotion
import com.example.ui.theme.LocalIcastsColors
import com.example.ui.theme.iosPressScale
import com.example.ui.theme.readableOnAccent

@Suppress("DEPRECATION")
@Composable
fun EpisodeDetailScreen(
    episode: EpisodeEntity,
    isCurrentEpisode: Boolean,
    isPlaying: Boolean,
    currentPositionMs: Long,
    chapters: List<ChapterItem> = emptyList(),
    transcriptPreview: List<TranscriptSegment> = emptyList(),
    downloadProgress: Float? = null,
    accent: Color = ApplePodcastsPurple,
    bottomContentPadding: Dp,
    onBack: () -> Unit,
    onGoToShow: () -> Unit,
    onPlayOrToggle: () -> Unit,
    onSeekToTimestamp: (Long) -> Unit,
    onOpenTranscript: () -> Unit,
    onDownloadOrDelete: () -> Unit,
    onToggleFavourite: () -> Unit,
    onAddToQueue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val palette = LocalIcastsColors.current

    val cleanedNotes = remember(episode.description) {
        PodcastExpansionHelpers.cleanShowNotesText(episode.description)
    }
    val timestampSpans = remember(cleanedNotes, episode.durationMs) {
        PodcastExpansionHelpers.parseTimestamps(
            text = cleanedNotes,
            maxDurationMs = episode.durationMs.takeIf { it > 0L } ?: Long.MAX_VALUE,
        )
    }
    val dateLabel = remember(episode.publishedAtMs) { formatEpisodeDateLabel(episode.publishedAtMs) }
    val remainingLabel = remember(episode) { formatRemainingLabel(episode) }
    val effectivePos = if (isCurrentEpisode) currentPositionMs else episode.positionMs
    val listState = rememberLazyListState()
    val showStickyHeader by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 280
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.void)
            .testTag("episode_detail_screen"),
    ) {
        // Subtle Apple Podcasts purple ambient top wash
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .background(
                    Brush.verticalGradient(
                        0.0f to accent.copy(alpha = if (palette.isLight) 0.16f else 0.24f),
                        0.6f to accent.copy(alpha = if (palette.isLight) 0.05f else 0.08f),
                        1.0f to palette.void,
                    )
                )
        )

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomContentPadding),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Top Header
            item(key = "ep_header", contentType = "header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .statusBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        GlassIconButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            onClick = {
                                IcastsHaptics.tick(haptics)
                                onBack()
                            },
                            modifier = Modifier.testTag("episode_detail_back"),
                        )
                        Text(
                            text = "Episode",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textSecondary,
                        )
                        Spacer(modifier = Modifier.size(48.dp))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        PodcastArtwork(
                            url = episode.artworkUrl,
                            contentDescription = episode.title,
                            cornerRadius = 16.dp,
                            modifier = Modifier
                                .size(110.dp)
                                .border(0.6.dp, palette.hairline, RoundedCornerShape(16.dp)),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Text(
                                text = episode.podcastTitle,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                ),
                                color = accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable {
                                        IcastsHaptics.tick(haptics)
                                        onGoToShow()
                                    },
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (episode.explicit) ExplicitMiniBadge(tint = palette.textSecondary)
                                Text(
                                    text = episode.title,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        lineHeight = 23.sp,
                                    ),
                                    color = palette.textPrimary,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            val metaText = buildList {
                                if (dateLabel.isNotBlank()) add(dateLabel)
                                if (episode.seasonNumber != null && episode.episodeNumber != null) {
                                    add("S${episode.seasonNumber} E${episode.episodeNumber}")
                                } else if (episode.episodeNumber != null) {
                                    add("Ep ${episode.episodeNumber}")
                                }
                                if (remainingLabel.isNotBlank()) add(remainingLabel)
                            }.joinToString(" • ")
                            if (metaText.isNotEmpty()) {
                                Text(
                                    text = metaText,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = palette.textSecondary,
                                )
                            }
                            if (!episode.videoUrl.isNullOrBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Videocam,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "Video Podcast",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = accent,
                                    )
                                }
                            }
                        }
                    }

                    // Primary Play/Resume button
                    val onAccentInk = remember(accent) { readableOnAccent(accent) }
                    val reduceMotion = LocalAppearanceSettings.current.reduceMotion
                    val playBtnInteraction = remember { MutableInteractionSource() }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .iosPressScale(playBtnInteraction, pressedScale = 0.96f, reduceMotion = reduceMotion)
                            .clip(RoundedCornerShape(14.dp))
                            .background(accent)
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color.White.copy(alpha = 0.24f),
                                    0.55f to Color.Transparent,
                                )
                            )
                            .border(
                                0.85.dp,
                                Brush.verticalGradient(
                                    listOf(Color.White.copy(alpha = 0.42f), accent)
                                ),
                                RoundedCornerShape(14.dp),
                            )
                            .testTag("episode_detail_play_button")
                            .clickable(interactionSource = playBtnInteraction, indication = null) {
                                IcastsHaptics.confirm(haptics)
                                onPlayOrToggle()
                            },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (isCurrentEpisode && isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = onAccentInk,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = when {
                                isCurrentEpisode && isPlaying -> "Pause"
                                episode.positionMs > 10_000L && !episode.isPlayed -> "Resume • ${formatTimeMs(effectivePos)}"
                                episode.durationMs > 0L -> "Play • ${formatDurationShort(episode.durationMs)}"
                                else -> "Play Episode"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = onAccentInk,
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }

                    // Secondary quick actions row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        EpisodeQuickActionButton(
                            icon = if (episode.localFilePath != null) Icons.Rounded.DownloadDone else Icons.Outlined.Download,
                            label = when {
                                downloadProgress != null -> "${(downloadProgress * 100).toInt()}%"
                                episode.localFilePath != null -> "Saved"
                                else -> "Download"
                            },
                            tint = if (episode.localFilePath != null) IcastsEmerald else palette.textPrimary,
                            isLoading = downloadProgress != null,
                            onClick = {
                                IcastsHaptics.tick(haptics)
                                onDownloadOrDelete()
                            },
                            modifier = Modifier.weight(1f),
                        )
                        EpisodeQuickActionButton(
                            icon = if (episode.isFavourite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            label = if (episode.isFavourite) "Saved" else "Save",
                            tint = if (episode.isFavourite) accent else palette.textPrimary,
                            onClick = {
                                IcastsHaptics.tick(haptics)
                                onToggleFavourite()
                            },
                            modifier = Modifier.weight(1f),
                        )
                        EpisodeQuickActionButton(
                            icon = Icons.AutoMirrored.Rounded.QueueMusic,
                            label = "Queue",
                            tint = palette.textPrimary,
                            onClick = {
                                IcastsHaptics.tick(haptics)
                                onAddToQueue()
                            },
                            modifier = Modifier.weight(1f),
                        )
                        EpisodeQuickActionButton(
                            icon = Icons.Outlined.Share,
                            label = "Share",
                            tint = palette.textPrimary,
                            onClick = {
                                IcastsHaptics.tick(haptics)
                                val shareBody = buildString {
                                    append(episode.title)
                                    append(" — ")
                                    append(episode.podcastTitle)
                                    if (episode.audioUrl.isNotBlank()) {
                                        append("\n")
                                        append(episode.audioUrl)
                                    }
                                }
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareBody)
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(sendIntent, "Share Episode"))
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Show Notes with clickable timestamps
            item(key = "ep_notes", contentType = "notes") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .icastsSurfaceGlass(shape = RoundedCornerShape(22.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Show Notes",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary,
                        )
                        if (timestampSpans.isNotEmpty()) {
                            Text(
                                text = "${timestampSpans.size} jump link${if (timestampSpans.size == 1) "" else "s"}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = accent,
                            )
                        }
                    }

                    if (cleanedNotes.isBlank()) {
                        Text(
                            text = "No show notes were provided for this episode.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                        )
                    } else {
                        val annotated = remember(cleanedNotes, timestampSpans, accent) {
                            buildAnnotatedString {
                                append(cleanedNotes)
                                timestampSpans.forEach { span ->
                                    addStyle(
                                        style = SpanStyle(
                                            color = accent,
                                            fontWeight = FontWeight.Bold,
                                            textDecoration = TextDecoration.Underline,
                                        ),
                                        start = span.startChar,
                                        end = span.endChar,
                                    )
                                    addStringAnnotation(
                                        tag = "TIMESTAMP",
                                        annotation = span.positionMs.toString(),
                                        start = span.startChar,
                                        end = span.endChar,
                                    )
                                }
                            }
                        }
                        ClickableText(
                            text = annotated,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = palette.textPrimary.copy(alpha = 0.90f),
                                lineHeight = 22.sp,
                            ),
                            onClick = { offset ->
                                annotated.getStringAnnotations(tag = "TIMESTAMP", start = offset, end = offset)
                                    .firstOrNull()?.let { ann ->
                                        ann.item.toLongOrNull()?.let { targetMs ->
                                            IcastsHaptics.confirm(haptics)
                                            onSeekToTimestamp(targetMs)
                                        }
                                    }
                            },
                            modifier = Modifier.testTag("episode_detail_notes"),
                        )
                    }
                }
            }

            // Chapters section (when available)
            if (chapters.isNotEmpty()) {
                item(key = "ep_chapters", contentType = "chapters") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp)
                            .icastsSurfaceGlass(shape = RoundedCornerShape(22.dp))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Chapters (${chapters.size})",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary,
                        )
                        val activeChapterIdx = chapters.indexOfLast { it.startMs <= effectivePos }
                        chapters.forEachIndexed { idx, chapter ->
                            val isActive = isCurrentEpisode && idx == activeChapterIdx
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isActive) accent.copy(alpha = 0.16f) else Color.Transparent)
                                    .clickable {
                                        IcastsHaptics.tick(haptics)
                                        onSeekToTimestamp(chapter.startMs)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = formatTimeMs(chapter.startMs),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = accent,
                                )
                                Text(
                                    text = chapter.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (idx < chapters.lastIndex) {
                                HorizontalDivider(color = palette.hairline, thickness = 0.6.dp)
                            }
                        }
                    }
                }
            }

            // Transcript preview section
            if (!episode.transcriptUrl.isNullOrBlank() || transcriptPreview.isNotEmpty()) {
                item(key = "ep_transcript", contentType = "transcript") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp)
                            .icastsSurfaceGlass(shape = RoundedCornerShape(22.dp))
                            .clickable {
                                IcastsHaptics.tick(haptics)
                                onOpenTranscript()
                            }
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Transcript",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary,
                            )
                            Text(
                                text = "Open Full",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = accent,
                            )
                        }
                        if (transcriptPreview.isNotEmpty()) {
                            transcriptPreview.take(3).forEach { seg ->
                                Text(
                                    text = "${formatTimeMs(seg.startMs)}  ${seg.text}",
                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                    color = palette.textSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        } else {
                            Text(
                                text = "Tap to play and follow the live synced transcript.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                            )
                        }
                    }
                }
            }

            // Metadata card
            item(key = "ep_meta", contentType = "meta") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .icastsSurfaceGlass(shape = RoundedCornerShape(22.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Information",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary,
                    )
                    MetadataLine("Show", episode.podcastTitle)
                    if (dateLabel.isNotBlank()) MetadataLine("Published", dateLabel)
                    if (episode.durationMs > 0L) MetadataLine("Duration", formatDurationShort(episode.durationMs))
                    if (episode.fileSizeBytes > 0L) MetadataLine("Size", formatFileSize(episode.fileSizeBytes))
                    MetadataLine("Format", if (!episode.videoUrl.isNullOrBlank()) "Video & Audio" else "Audio")
                }
            }
        }

        // Collapsible sticky translucent top bar when scrolled down
        AnimatedVisibility(
            visible = showStickyHeader,
            enter = fadeIn(IcastsMotion.iosInteractiveSpring()),
            exit = fadeOut(IcastsMotion.iosInteractiveSpring()),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            0.0f to palette.surface.copy(alpha = if (palette.isLight) 0.94f else 0.89f),
                            1.0f to palette.surface.copy(alpha = if (palette.isLight) 0.86f else 0.80f),
                        )
                    )
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.White.copy(alpha = if (palette.isLight) 0.35f else 0.08f),
                            1.0f to Color.Transparent,
                        )
                    ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        onClick = {
                            IcastsHaptics.tick(haptics)
                            onBack()
                        },
                        visualSize = 36.dp,
                        iconSize = 20.dp,
                    )
                    PodcastArtwork(
                        url = episode.artworkUrl,
                        contentDescription = null,
                        cornerRadius = 8.dp,
                        modifier = Modifier
                            .size(34.dp)
                            .border(0.5.dp, palette.hairline, RoundedCornerShape(8.dp)),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = episode.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = episode.podcastTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    val onAccentInk = remember(accent) { readableOnAccent(accent) }
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .background(accent)
                            .testTag("episode_detail_sticky_play")
                            .clickable {
                                IcastsHaptics.confirm(haptics)
                                onPlayOrToggle()
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = if (isCurrentEpisode && isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = onAccentInk,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (isCurrentEpisode && isPlaying) "Pause" else "Play",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = onAccentInk,
                        )
                    }
                }
                HorizontalDivider(color = palette.hairline, thickness = 0.7.dp)
            }
        }
    }
}

@Composable
private fun EpisodeQuickActionButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    isLoading: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val palette = LocalIcastsColors.current
    val reduceMotion = LocalAppearanceSettings.current.reduceMotion
    val interaction = remember(label) { MutableInteractionSource() }
    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .iosPressScale(interaction, pressedScale = 0.93f, reduceMotion = reduceMotion)
            .icastsSurfaceGlass(shape = RoundedCornerShape(16.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                color = tint,
                strokeWidth = 2.dp,
                modifier = Modifier.size(18.dp),
            )
        } else {
            Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = palette.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun MetadataLine(label: String, value: String) {
    val palette = LocalIcastsColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
            ),
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
