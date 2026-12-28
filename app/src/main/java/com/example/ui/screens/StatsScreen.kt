package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.PodcastExpansionHelpers
import com.example.data.model.StatsDashboardState
import com.example.ui.components.PodcastArtwork
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.graphics.Brush
import com.example.ui.glass.EmptyGlassState
import com.example.ui.glass.GlassIconButton
import com.example.ui.glass.StickyGlassTopBar
import com.example.ui.glass.icastsSurfaceGlass
import com.example.ui.theme.ApplePodcastsPurple
import com.example.ui.theme.IcastsHaptics
import com.example.ui.theme.IcastsMotion
import com.example.ui.theme.IcastsRose
import com.example.ui.theme.LocalIcastsColors

@Composable
fun StatsScreen(
    stats: StatsDashboardState,
    accent: Color = ApplePodcastsPurple,
    bottomContentPadding: Dp,
    onBack: () -> Unit,
    onExploreClick: () -> Unit,
    onClearStats: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val palette = LocalIcastsColors.current
    val haptics = LocalHapticFeedback.current
    var selectedDayIndex by remember(stats.weeklyPoints) {
        mutableIntStateOf((stats.weeklyPoints.size - 1).coerceAtLeast(0))
    }
    var showClearConfirm by remember { mutableStateOf(false) }

    val hasAnyActivity = stats.totalMinutesListened > 0L ||
        stats.completedEpisodes > 0 ||
        stats.weeklyMinutes > 0 ||
        stats.monthlyMinutes > 0 ||
        stats.bookmarksCount > 0

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = palette.surfaceElevated,
            title = {
                Text(stringResource(R.string.clear_stats_dialog_title), color = palette.textPrimary)
            },
            text = {
                Text(stringResource(R.string.clear_stats_dialog_body), color = palette.textSecondary)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearConfirm = false
                        IcastsHaptics.confirm(haptics)
                        onClearStats()
                    }
                ) {
                    Text(stringResource(R.string.action_confirm_clear), color = IcastsRose, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text(stringResource(R.string.action_cancel), color = palette.textPrimary)
                }
            },
        )
    }

    val listState = rememberLazyListState()
    val showStickyHeader by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 140
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.void)
            .testTag("stats_screen"),
    ) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item(key = "stats_header", contentType = "header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        onClick = {
                            IcastsHaptics.tick(haptics)
                            onBack()
                        },
                        modifier = Modifier.testTag("stats_back_button"),
                    )
                    if (hasAnyActivity) {
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .icastsSurfaceGlass(shape = RoundedCornerShape(50), accentTint = IcastsRose, borderColor = IcastsRose.copy(alpha = 0.32f))
                                .testTag("stats_clear_button")
                                .clickable { showClearConfirm = true }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                tint = IcastsRose,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = stringResource(R.string.stats_clear_action),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = IcastsRose,
                            )
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.home_listening_stats),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 34.sp,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    color = palette.textPrimary,
                )
            }
        }

        if (!hasAnyActivity) {
            item(key = "stats_empty", contentType = "empty") {
                EmptyGlassState(
                    icon = Icons.Outlined.BarChart,
                    title = "No stats yet",
                    subtitle = "Play episodes to start tracking weekly minutes, streaks, top shows, and time saved from playback speed.",
                    actionLabel = stringResource(R.string.nav_explore),
                    onActionClick = onExploreClick,
                )
            }
        } else {
            // 2x2 Summary Grid + Last 30 Days highlight
            item(key = "stats_summary", contentType = "summary_grid") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatMetricCard(
                            value = PodcastExpansionHelpers.formatDurationHoursMinutes(stats.totalMinutesListened),
                            label = "Total Listened",
                            accent = accent,
                            modifier = Modifier.weight(1f),
                        )
                        StatMetricCard(
                            value = PodcastExpansionHelpers.formatDurationHoursMinutes(stats.monthlyMinutes.toLong()),
                            label = stringResource(R.string.stats_monthly_30d),
                            accent = accent,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatMetricCard(
                            value = if (stats.currentStreakDays == 1) "1 day" else "${stats.currentStreakDays} days",
                            label = "Current Streak",
                            accent = accent,
                            modifier = Modifier.weight(1f),
                        )
                        StatMetricCard(
                            value = "${stats.completionRatePercent}% • ${PodcastExpansionHelpers.formatDurationHoursMinutes(stats.timeSavedMinutes)}",
                            label = "Completion • Saved",
                            accent = accent,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Weekly Minutes Canvas Bar Chart
            if (stats.weeklyPoints.isNotEmpty()) {
                item(key = "stats_weekly_chart", contentType = "weekly_chart") {
                    val safeIdx = selectedDayIndex.coerceIn(0, stats.weeklyPoints.lastIndex)
                    val activePoint = stats.weeklyPoints[safeIdx]
                    val maxMins = (stats.weeklyPoints.maxOfOrNull { it.minutesListened } ?: 1).coerceAtLeast(1)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp)
                            .icastsSurfaceGlass(shape = RoundedCornerShape(22.dp))
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Last 7 Days",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.textPrimary,
                                )
                                Text(
                                    text = "${PodcastExpansionHelpers.formatDurationHoursMinutes(stats.weeklyMinutes.toLong())} this week",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${activePoint.minutesListened} min",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = accent,
                                )
                                Text(
                                    text = "${activePoint.dayLabel} • ${activePoint.episodesCompleted} done",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(152.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            stats.weeklyPoints.forEachIndexed { idx, point ->
                                val targetRatio = if (point.minutesListened > 0) {
                                    (point.minutesListened.toFloat() / maxMins.toFloat()).coerceIn(0.08f, 1f)
                                } else 0.04f
                                val animatedRatio by animateFloatAsState(
                                    targetValue = targetRatio,
                                    animationSpec = IcastsMotion.iosMorphSpring(),
                                    label = "stat_bar_$idx",
                                )
                                val isSelected = idx == safeIdx
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .clickable {
                                            IcastsHaptics.tick(haptics)
                                            selectedDayIndex = idx
                                        },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Canvas(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(124.dp),
                                    ) {
                                        val barWidth = size.width * 0.68f
                                        val left = (size.width - barWidth) / 2f
                                        val barH = size.height * animatedRatio
                                        val top = size.height - barH
                                        drawRoundRect(
                                            color = palette.chipFill,
                                            topLeft = Offset(left, 0f),
                                            size = Size(barWidth, size.height),
                                            cornerRadius = CornerRadius(12f, 12f),
                                        )
                                        val barColor = when {
                                            isSelected -> accent
                                            point.isToday -> accent.copy(alpha = 0.68f)
                                            point.minutesListened > 0 -> accent.copy(alpha = 0.38f)
                                            else -> palette.hairline
                                        }
                                        drawRoundRect(
                                            brush = Brush.verticalGradient(
                                                colors = listOf(barColor, barColor.copy(alpha = if (isSelected) 0.72f else 0.55f)),
                                                startY = top,
                                                endY = size.height,
                                            ),
                                            topLeft = Offset(left, top),
                                            size = Size(barWidth, barH),
                                            cornerRadius = CornerRadius(12f, 12f),
                                        )
                                    }
                                    Text(
                                        text = point.dayLabel.take(3),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isSelected || point.isToday) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = if (isSelected) accent else palette.textSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Secondary highlights row
            item(key = "stats_highlights", contentType = "highlights") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StatMetricCard(
                        value = stats.completedEpisodes.toString(),
                        label = "Finished",
                        accent = accent,
                        modifier = Modifier.weight(1f),
                    )
                    StatMetricCard(
                        value = stats.inProgressEpisodes.toString(),
                        label = "In Progress",
                        accent = accent,
                        modifier = Modifier.weight(1f),
                    )
                    StatMetricCard(
                        value = stats.bookmarksCount.toString(),
                        label = stringResource(R.string.lib_section_bookmarks),
                        accent = accent,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Top Shows horizontal bars
            if (stats.topShows.isNotEmpty()) {
                item(key = "stats_top_shows", contentType = "top_shows") {
                    val maxShowMins = (stats.topShows.maxOfOrNull { it.minutesListened } ?: 1L).coerceAtLeast(1L)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp)
                            .icastsSurfaceGlass(shape = RoundedCornerShape(22.dp))
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.explore_top_shows),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary,
                        )
                        stats.topShows.forEach { show ->
                            val ratio = (show.minutesListened.toFloat() / maxShowMins.toFloat()).coerceIn(0.05f, 1f)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    PodcastArtwork(
                                        url = show.artworkUrl,
                                        contentDescription = show.title,
                                        cornerRadius = 8.dp,
                                        modifier = Modifier.size(34.dp),
                                    )
                                    Text(
                                        text = show.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = PodcastExpansionHelpers.formatDurationHoursMinutes(show.minutesListened),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = accent,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(palette.chipFill),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(ratio)
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(accent),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    StickyGlassTopBar(
        visible = showStickyHeader,
        title = stringResource(R.string.home_listening_stats),
        leadingContent = {
            GlassIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.cd_back),
                onClick = {
                    IcastsHaptics.tick(haptics)
                    onBack()
                },
                visualSize = 36.dp,
                iconSize = 20.dp,
            )
        },
        modifier = Modifier.align(Alignment.TopCenter),
    )
    }
}

@Composable
private fun StatMetricCard(
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val palette = LocalIcastsColors.current
    Column(
        modifier = modifier
            .icastsSurfaceGlass(shape = RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFeatureSettings = "tnum",
            ),
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
