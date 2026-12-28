package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Commute
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Podcasts
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.EpisodeEntity
import com.example.data.model.PodcastEntity
import com.example.data.model.PodcastExpansionHelpers
import com.example.data.model.StationEntity
import com.example.ui.components.ApplePodcastsEpisodeRow
import androidx.compose.ui.graphics.Brush
import com.example.ui.glass.EmptyGlassState
import com.example.ui.glass.GlassIconButton
import com.example.ui.glass.StickyGlassTopBar
import com.example.ui.glass.icastsSurfaceGlass
import com.example.ui.theme.ApplePodcastsPurple
import com.example.ui.theme.IcastsHaptics
import com.example.ui.theme.IcastsMotion
import com.example.ui.theme.LocalIcastsColors
import com.example.ui.theme.readableOnAccent
import java.util.UUID

@Composable
fun StationsScreen(
    customStations: List<StationEntity>,
    allEpisodes: List<EpisodeEntity>,
    subscribedShows: List<PodcastEntity>,
    accent: Color = ApplePodcastsPurple,
    bottomContentPadding: Dp,
    onBack: () -> Unit,
    onSaveStation: (StationEntity) -> Unit,
    onDeleteStation: (String) -> Unit,
    onPlayStation: (List<EpisodeEntity>) -> Unit,
    onPlayEpisode: (EpisodeEntity, List<EpisodeEntity>) -> Unit,
    onOpenEpisodeDetail: (EpisodeEntity) -> Unit,
    onEpisodeMore: (EpisodeEntity) -> Unit,
    onEpisodeContextMenu: ((EpisodeEntity, Rect?) -> Unit)? = null,
    currentEpisodeId: String? = null,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val palette = LocalIcastsColors.current
    val onAccentInk = remember(accent) { readableOnAccent(accent) }
    var activeStation by remember { mutableStateOf<StationEntity?>(null) }
    var editorTarget by remember { mutableStateOf<StationEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    val builtIns = remember { PodcastExpansionHelpers.builtInStations() }
    val allStations = remember(builtIns, customStations) { builtIns + customStations }

    BackHandler {
        if (activeStation != null) activeStation = null else onBack()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.void)
            .testTag("stations_screen"),
    ) {
        val selected = activeStation
        if (selected != null) {
            val matchedEpisodes = remember(selected, allEpisodes) {
                PodcastExpansionHelpers.filterEpisodesForStation(selected, allEpisodes)
            }
            val detailListState = rememberLazyListState()
            val showStickyHeader by remember {
                derivedStateOf {
                    detailListState.firstVisibleItemIndex > 0 || detailListState.firstVisibleItemScrollOffset > 220
                }
            }
            Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = detailListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomContentPadding),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item(key = "station_detail_hero", contentType = "hero") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            GlassIconButton(
                                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to stations",
                                onClick = {
                                    IcastsHaptics.tick(haptics)
                                    activeStation = null
                                },
                            )
                            if (!selected.isBuiltIn) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    GlassIconButton(
                                        icon = Icons.Outlined.Edit,
                                        contentDescription = "Edit station",
                                        onClick = {
                                            editorTarget = selected
                                            showEditor = true
                                        },
                                    )
                                    GlassIconButton(
                                        icon = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete station",
                                        onClick = {
                                            IcastsHaptics.confirm(haptics)
                                            onDeleteStation(selected.id)
                                            activeStation = null
                                        },
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.size(48.dp))
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(accent.copy(alpha = 0.22f))
                                    .border(0.8.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(18.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = stationIcon(selected.iconKey),
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(30.dp),
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = selected.name,
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = palette.textPrimary,
                                )
                                Text(
                                    text = buildStationRuleSummary(selected) + " • ${matchedEpisodes.size} episodes",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                )
                            }
                        }

                        if (matchedEpisodes.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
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
                                        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.42f), accent)),
                                        RoundedCornerShape(14.dp),
                                    )
                                    .testTag("station_play_all_button")
                                    .clickable {
                                        IcastsHaptics.confirm(haptics)
                                        onPlayStation(matchedEpisodes)
                                    },
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = onAccentInk)
                                Text(
                                    text = "Play Station",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = onAccentInk,
                                    modifier = Modifier.padding(start = 4.dp),
                                )
                            }
                        }
                    }
                }

                if (matchedEpisodes.isEmpty()) {
                    item(key = "station_detail_empty", contentType = "empty") {
                        EmptyGlassState(
                            icon = stationIcon(selected.iconKey),
                            title = "No matching episodes",
                            subtitle = "Follow more shows or relax this station's filters to fill your smart queue.",
                        )
                    }
                } else {
                    itemsIndexed(
                        items = matchedEpisodes,
                        key = { _, ep -> ep.id },
                        contentType = { _, _ -> "episode" },
                    ) { idx, ep ->
                        ApplePodcastsEpisodeRow(
                            episode = ep,
                            accent = accent,
                            isCurrentlyPlaying = ep.id == currentEpisodeId,
                            onPlay = { onPlayEpisode(ep, matchedEpisodes) },
                            onMore = {
                                if (onEpisodeContextMenu != null) onEpisodeContextMenu(ep, null)
                                else onEpisodeMore(ep)
                            },
                            onContextMenuWithBounds = onEpisodeContextMenu?.let { cb -> { bounds -> cb(ep, bounds) } },
                            onTitleClick = { onOpenEpisodeDetail(ep) },
                            showDivider = idx < matchedEpisodes.lastIndex,
                            modifier = Modifier
                                .animateItem()
                                .padding(horizontal = 18.dp),
                        )
                    }
                }
            }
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
                            contentDescription = "Back to stations",
                            onClick = {
                                IcastsHaptics.tick(haptics)
                                activeStation = null
                            },
                            visualSize = 36.dp,
                            iconSize = 20.dp,
                        )
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(accent.copy(alpha = 0.20f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = stationIcon(selected.iconKey),
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Text(
                            text = selected.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (matchedEpisodes.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(50))
                                    .background(accent)
                                    .testTag("station_sticky_play")
                                    .clickable {
                                        IcastsHaptics.confirm(haptics)
                                        onPlayStation(matchedEpisodes)
                                    }
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "Play",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = onAccentInk,
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = palette.hairline, thickness = 0.7.dp)
                }
            }
            }
        } else {
            val mainListState = rememberLazyListState()
            val showMainSticky by remember {
                derivedStateOf {
                    mainListState.firstVisibleItemIndex > 0 || mainListState.firstVisibleItemScrollOffset > 140
                }
            }
            Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = mainListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomContentPadding),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                item(key = "stations_header", contentType = "header") {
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
                                contentDescription = "Back",
                                onClick = {
                                    IcastsHaptics.tick(haptics)
                                    onBack()
                                },
                            )
                            GlassIconButton(
                                icon = Icons.Rounded.Add,
                                contentDescription = "Create station",
                                onClick = {
                                    IcastsHaptics.tick(haptics)
                                    editorTarget = null
                                    showEditor = true
                                },
                                modifier = Modifier.testTag("create_station_button"),
                            )
                        }
                        Text(
                            text = "Stations",
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 34.sp,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = palette.textPrimary,
                        )
                        Text(
                            text = "Smart auto-updating episode queues built around your listening mood.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                        )
                    }
                }

                item(key = "stations_builtin_group", contentType = "station_group") {
                    StationGroupSection(
                        title = "SMART STATIONS",
                        stations = builtIns,
                        allEpisodes = allEpisodes,
                        accent = accent,
                        onSelect = { activeStation = it },
                    )
                }

                item(key = "stations_custom_group", contentType = "station_group") {
                    if (customStations.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp)
                                .icastsSurfaceGlass(shape = RoundedCornerShape(22.dp))
                                .clickable {
                                    editorTarget = null
                                    showEditor = true
                                }
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = accent, modifier = Modifier.size(28.dp))
                            Text(
                                text = "Create Your First Station",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary,
                            )
                            Text(
                                text = "Combine favorite shows, duration limits, and unplayed rules.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                            )
                        }
                    } else {
                        StationGroupSection(
                            title = "YOUR STATIONS",
                            stations = customStations,
                            allEpisodes = allEpisodes,
                            accent = accent,
                            onSelect = { activeStation = it },
                        )
                    }
                }
            }
            StickyGlassTopBar(
                visible = showMainSticky,
                title = "Stations",
                leadingContent = {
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
                },
                trailingContent = {
                    GlassIconButton(
                        icon = Icons.Rounded.Add,
                        contentDescription = "Create station",
                        onClick = {
                            IcastsHaptics.tick(haptics)
                            editorTarget = null
                            showEditor = true
                        },
                        visualSize = 36.dp,
                        iconSize = 20.dp,
                    )
                },
                modifier = Modifier.align(Alignment.TopCenter),
            )
            }
        }
    }

    if (showEditor) {
        StationEditorSheet(
            initial = editorTarget,
            subscribedShows = subscribedShows,
            accent = accent,
            onSave = { station ->
                onSaveStation(station)
                if (activeStation?.id == station.id) activeStation = station
                showEditor = false
            },
            onDismiss = { showEditor = false },
        )
    }
}

@Composable
private fun StationGroupSection(
    title: String,
    stations: List<StationEntity>,
    allEpisodes: List<EpisodeEntity>,
    accent: Color,
    onSelect: (StationEntity) -> Unit,
) {
    val palette = LocalIcastsColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
            ),
            color = palette.textSecondary,
            modifier = Modifier.padding(start = 6.dp),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .icastsSurfaceGlass(shape = RoundedCornerShape(22.dp)),
        ) {
            stations.forEachIndexed { idx, station ->
                val count = remember(station, allEpisodes) {
                    PodcastExpansionHelpers.filterEpisodesForStation(station, allEpisodes).size
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(station) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(accent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = stationIcon(station.iconKey),
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = station.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = buildStationRuleSummary(station),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum",
                        ),
                        color = palette.textSecondary,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = palette.textTertiary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                if (idx < stations.lastIndex) {
                    HorizontalDivider(
                        color = palette.hairline,
                        thickness = 0.6.dp,
                        modifier = Modifier.padding(start = 70.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StationEditorSheet(
    initial: StationEntity?,
    subscribedShows: List<PodcastEntity>,
    accent: Color,
    onSave: (StationEntity) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalIcastsColors.current
    val onAccentInk = remember(accent) { readableOnAccent(accent) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    var iconKey by remember(initial) { mutableStateOf(initial?.iconKey ?: "podcasts") }
    var maxDurationMin by remember(initial) { mutableIntStateOf((initial?.maxDurationSeconds ?: 0) / 60) }
    var unplayedOnly by remember(initial) { mutableStateOf(initial?.unplayedOnly ?: true) }
    var downloadedOnly by remember(initial) { mutableStateOf(initial?.downloadedOnly ?: false) }
    var sortOrder by remember(initial) { mutableStateOf(initial?.sortOrder ?: "NEWEST") }
    var selectedFeeds by remember(initial) { mutableStateOf(initial?.includedFeedUrls ?: emptySet()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surfaceElevated.copy(alpha = 0.96f),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.White.copy(alpha = if (palette.isLight) 0.35f else 0.09f),
                        0.30f to Color.Transparent,
                    )
                )
                .border(
                    width = 0.8.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (palette.isLight) 0.85f else 0.24f),
                            Color.Transparent,
                        )
                    ),
                    shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                )
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(42.dp)
                    .height(4.5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                accent.copy(alpha = 0.34f),
                                palette.textSecondary.copy(alpha = 0.48f),
                                accent.copy(alpha = 0.34f),
                            )
                        )
                    )
            )
            Text(
                text = if (initial == null) "New Station" else "Edit Station",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary,
            )

            BasicTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.textPrimary),
                cursorBrush = SolidColor(accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.chipFill)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("station_name_input"),
                decorationBox = { inner ->
                    if (name.isEmpty()) Text("Station name (e.g. Gym Mix)", color = palette.textSecondary)
                    inner()
                },
            )

            // Icon selector
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(
                    items = listOf("podcasts", "commute", "timer", "inbox", "download"),
                    key = { it },
                ) { key ->
                    val chosen = iconKey == key
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { iconKey = key },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(if (chosen) accent else palette.chipFill),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = stationIcon(key),
                                contentDescription = key,
                                tint = if (chosen) onAccentInk else palette.textPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            // Duration cap chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Max Episode Length", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "Any", 20 to "<20m", 30 to "<30m", 60 to "<1h").forEach { (mins, label) ->
                        val selected = maxDurationMin == mins
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) accent else palette.chipFill)
                                .clickable { maxDurationMin = mins }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) onAccentInk else palette.textPrimary,
                            )
                        }
                    }
                }
            }

            // Sort order chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Order", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("NEWEST" to "Newest", "OLDEST" to "Oldest", "SHORTEST" to "Shortest").forEach { (key, label) ->
                        val selected = sortOrder == key
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) accent else palette.chipFill)
                                .clickable { sortOrder = key }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) onAccentInk else palette.textPrimary,
                            )
                        }
                    }
                }
            }

            // Switches
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Unplayed only", color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = unplayedOnly,
                    onCheckedChange = { unplayedOnly = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = accent),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Downloaded only", color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = downloadedOnly,
                    onCheckedChange = { downloadedOnly = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = accent),
                )
            }

            // Optional show selector
            if (subscribedShows.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (selectedFeeds.isEmpty()) "Shows (All followed)" else "Shows (${selectedFeeds.size} selected)",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.textSecondary,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(subscribedShows, key = { it.feedUrl }) { show ->
                            val picked = show.feedUrl in selectedFeeds
                            Row(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(50))
                                    .background(if (picked) accent.copy(alpha = 0.24f) else palette.chipFill)
                                    .border(0.8.dp, if (picked) accent else Color.Transparent, RoundedCornerShape(50))
                                    .clickable {
                                        selectedFeeds = if (picked) selectedFeeds - show.feedUrl else selectedFeeds + show.feedUrl
                                    }
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (picked) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                                }
                                Text(
                                    text = show.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            val canSave = name.trim().isNotEmpty()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (canSave) accent else palette.chipFill)
                    .testTag("station_save_button")
                    .clickable(enabled = canSave) {
                        onSave(
                            StationEntity(
                                id = initial?.id ?: "custom_${UUID.randomUUID()}",
                                name = name.trim(),
                                iconKey = iconKey,
                                isBuiltIn = false,
                                includedFeedUrlsCsv = selectedFeeds.joinToString(","),
                                maxDurationSeconds = maxDurationMin * 60,
                                unplayedOnly = unplayedOnly,
                                downloadedOnly = downloadedOnly,
                                sortOrder = sortOrder,
                                createdAtMs = initial?.createdAtMs ?: System.currentTimeMillis(),
                            )
                        )
                    },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (initial == null) "Create Station" else "Save Changes",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (canSave) onAccentInk else palette.textSecondary,
                )
            }
        }
    }
}

private fun stationIcon(key: String): ImageVector = when (key) {
    "commute" -> Icons.Outlined.Commute
    "timer" -> Icons.Outlined.Timer
    "inbox" -> Icons.Outlined.Inbox
    "download" -> Icons.Outlined.Download
    else -> Icons.Outlined.Podcasts
}

private fun buildStationRuleSummary(station: StationEntity): String = buildList {
    if (station.includedFeedUrls.isEmpty()) add("All shows") else add("${station.includedFeedUrls.size} show(s)")
    if (station.maxDurationSeconds > 0) add("< ${station.maxDurationSeconds / 60}m")
    if (station.unplayedOnly) add("Unplayed")
    if (station.downloadedOnly) add("Downloaded")
}.joinToString(" • ")
