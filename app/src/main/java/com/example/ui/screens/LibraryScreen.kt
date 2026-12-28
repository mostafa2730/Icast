package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.PlaylistAdd
import androidx.compose.material.icons.outlined.Podcasts
import androidx.compose.material.icons.outlined.Radio
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.BookmarkEntity
import com.example.data.model.EpisodeEntity
import com.example.data.model.EpisodeSortOption
import com.example.data.model.LibrarySection
import com.example.data.model.ListeningInsights
import com.example.data.model.PodcastEntity
import com.example.data.model.SmartEpisodeFilter
import com.example.data.model.StationEntity
import com.example.data.model.StorageSummary
import com.example.ui.components.ApplePodcastsEpisodeRow
import com.example.ui.components.PodcastArtwork
import com.example.ui.components.PodcastSquareTile
import com.example.ui.components.SwipeableEpisodeRow
import com.example.ui.components.formatFileSize
import com.example.ui.components.formatTimeMs
import com.example.ui.glass.EmptyGlassState
import com.example.ui.glass.GlassButton
import com.example.ui.glass.GlassIconButton
import com.example.ui.glass.LocalAppearanceSettings
import com.example.ui.glass.StickyGlassTopBar
import com.example.ui.glass.icastsSurfaceGlass
import com.example.ui.theme.IcastsHaptics
import com.example.ui.theme.IcastsMotion
import com.example.ui.theme.LocalIcastsColors
import com.example.ui.theme.iosPressScale
import com.example.ui.theme.readableOnAccent

@Composable
fun LibraryScreen(
    section: LibrarySection,
    smartFilter: SmartEpisodeFilter = SmartEpisodeFilter.ALL,
    sortOption: EpisodeSortOption,
    filterQuery: String,
    subscriptions: List<PodcastEntity>,
    episodes: List<EpisodeEntity>,
    bookmarks: List<BookmarkEntity> = emptyList(),
    downloads: List<EpisodeEntity>,
    history: List<EpisodeEntity>,
    favourites: List<EpisodeEntity>,
    storageSummary: StorageSummary = StorageSummary(),
    listeningInsights: ListeningInsights = ListeningInsights(),
    stationsCount: Int = 4,
    customStations: List<StationEntity> = emptyList(),
    bottomContentPadding: Dp,
    onSelectSection: (LibrarySection) -> Unit,
    onSelectSmartFilter: (SmartEpisodeFilter) -> Unit = {},
    onSelectSort: (EpisodeSortOption) -> Unit,
    onFilterChange: (String) -> Unit,
    onOpenPodcast: (PodcastEntity) -> Unit,
    onPodcastContextMenu: ((PodcastEntity, Rect?) -> Unit)? = null,
    onPlayEpisode: (EpisodeEntity, List<EpisodeEntity>) -> Unit,
    onOpenEpisodeDetail: ((EpisodeEntity) -> Unit)? = null,
    onOpenStations: () -> Unit = {},
    onOpenStats: () -> Unit = {},
    onEpisodeMore: (EpisodeEntity) -> Unit,
    onEpisodeContextMenu: ((EpisodeEntity, Rect?) -> Unit)? = null,
    onPlayNext: ((EpisodeEntity) -> Unit)? = null,
    onTogglePlayed: ((EpisodeEntity) -> Unit)? = null,
    onToggleFavourite: ((EpisodeEntity) -> Unit)? = null,
    onJumpToBookmark: (BookmarkEntity) -> Unit = {},
    onDeleteBookmark: (String) -> Unit = {},
    onCleanPlayedDownloads: () -> Unit = {},
    onBatchMarkPlayed: ((List<EpisodeEntity>) -> Unit)? = null,
    onBatchAddToQueue: ((List<EpisodeEntity>) -> Unit)? = null,
    onBatchAddToStation: ((List<EpisodeEntity>, String) -> Unit)? = null,
    onBatchDeleteDownloads: ((List<EpisodeEntity>) -> Unit)? = null,
    onAddRssClick: () -> Unit,
    onExploreClick: () -> Unit,
    dynamicAccent: Color = Color.White,
    currentEpisodeId: String? = null,
    onOpenPodcastWithBounds: ((PodcastEntity, Rect?) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = LocalIcastsColors.current
    var sortMenuOpen by remember { mutableStateOf(false) }
    var isBatchSelecting by remember(section) { mutableStateOf(false) }
    var selectedEpisodeIds by remember(section) { mutableStateOf(setOf<String>()) }
    var showStationPickerDialog by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    val showStickyHeader by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 120
        }
    }
    val accent by animateColorAsState(
        targetValue = dynamicAccent,
        animationSpec = IcastsMotion.iosMorphSpring(),
        label = "library_accent",
    )

    val q = filterQuery.trim().lowercase()
    val activeEpisodes = remember(section, smartFilter, sortOption, q, episodes, downloads, history, favourites) {
        val base = when (section) {
            LibrarySection.SUBSCRIPTIONS, LibrarySection.BOOKMARKS, LibrarySection.STATIONS -> emptyList()
            LibrarySection.EPISODES -> episodes
            LibrarySection.DOWNLOADS -> downloads
            LibrarySection.HISTORY -> history
            LibrarySection.FAVOURITES -> favourites
        }
        val bySmartFilter = if (section == LibrarySection.EPISODES) {
            when (smartFilter) {
                SmartEpisodeFilter.ALL -> base
                SmartEpisodeFilter.UNPLAYED -> base.filter { !it.isPlayed }
                SmartEpisodeFilter.IN_PROGRESS -> base.filter { !it.isPlayed && it.positionMs > 0L }
                SmartEpisodeFilter.SHORT -> base.filter { it.durationMs in 1L..(20 * 60_000L) }
            }
        } else base

        val filtered = if (q.isEmpty()) bySmartFilter else bySmartFilter.filter {
            it.title.lowercase().contains(q) || it.podcastTitle.lowercase().contains(q)
        }
        if (section == LibrarySection.HISTORY) filtered else when (sortOption) {
            EpisodeSortOption.NEWEST -> filtered.sortedByDescending { it.publishedAtMs }
            EpisodeSortOption.OLDEST -> filtered.sortedBy { it.publishedAtMs }
            EpisodeSortOption.SHORTEST -> filtered.sortedBy { if (it.durationMs > 0L) it.durationMs else Long.MAX_VALUE }
            EpisodeSortOption.LONGEST -> filtered.sortedByDescending { it.durationMs }
            EpisodeSortOption.TITLE -> filtered.sortedBy { it.title.lowercase() }
        }
    }

    val filteredSubscriptions = remember(subscriptions, q) {
        if (q.isEmpty()) subscriptions else subscriptions.filter {
            it.title.lowercase().contains(q) || it.author.lowercase().contains(q)
        }
    }

    val filteredBookmarks = remember(bookmarks, q) {
        if (q.isEmpty()) bookmarks else bookmarks.filter {
            it.episodeTitle.lowercase().contains(q) ||
                it.podcastTitle.lowercase().contains(q) ||
                it.note.lowercase().contains(q)
        }
    }

    val canBatchSelect = section == LibrarySection.EPISODES ||
        section == LibrarySection.DOWNLOADS ||
        section == LibrarySection.FAVOURITES
    val selectedEpisodesList = remember(activeEpisodes, selectedEpisodeIds) {
        activeEpisodes.filter { it.id in selectedEpisodeIds }
    }

    if (showStationPickerDialog) {
        val selectableStations = customStations.filter { !it.isBuiltIn }
        AlertDialog(
            onDismissRequest = { showStationPickerDialog = false },
            containerColor = palette.surfaceElevated,
            title = { Text(stringResource(R.string.lib_choose_station), color = palette.textPrimary) },
            text = {
                if (selectableStations.isEmpty()) {
                    Text(stringResource(R.string.lib_no_custom_stations), color = palette.textSecondary)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        selectableStations.forEach { st ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.chipFill)
                                    .clickable {
                                        showStationPickerDialog = false
                                        onBatchAddToStation?.invoke(selectedEpisodesList, st.id)
                                        isBatchSelecting = false
                                        selectedEpisodeIds = emptySet()
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Outlined.Radio, contentDescription = null, tint = accent)
                                Text(st.name, color = palette.textPrimary, style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showStationPickerDialog = false }) {
                    Text(stringResource(R.string.action_cancel), color = accent)
                }
            },
        )
    }

    Box(modifier = modifier.fillMaxSize().background(palette.void)) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomContentPadding + if (isBatchSelecting) 88.dp else 0.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "lib_header", contentType = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 12.dp, start = 20.dp, end = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.nav_library),
                    style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.textPrimary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (canBatchSelect && activeEpisodes.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .background(if (isBatchSelecting) accent else palette.chipFill)
                                .border(0.6.dp, palette.rimSubtle, RoundedCornerShape(50))
                                .testTag("library_batch_toggle")
                                .clickable {
                                    IcastsHaptics.tick(haptics)
                                    isBatchSelecting = !isBatchSelecting
                                    if (!isBatchSelecting) selectedEpisodeIds = emptySet()
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = if (isBatchSelecting) Icons.Rounded.Check else Icons.Outlined.Checklist,
                                contentDescription = null,
                                tint = if (isBatchSelecting) readableOnAccent(accent) else palette.textPrimary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = stringResource(if (isBatchSelecting) R.string.lib_done else R.string.lib_select),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (isBatchSelecting) readableOnAccent(accent) else palette.textPrimary,
                            )
                        }
                    }
                    GlassIconButton(
                        icon = Icons.Rounded.Add,
                        contentDescription = "Add RSS feed",
                        onClick = onAddRssClick,
                        visualSize = 38.dp,
                    )
                    if (section != LibrarySection.SUBSCRIPTIONS && section != LibrarySection.BOOKMARKS) {
                        Box {
                            GlassIconButton(
                                icon = Icons.Rounded.Sort,
                                contentDescription = "Sort episodes",
                                onClick = { sortMenuOpen = true },
                                visualSize = 38.dp,
                            )
                            DropdownMenu(
                                expanded = sortMenuOpen && !showStickyHeader,
                                onDismissRequest = { sortMenuOpen = false },
                                containerColor = palette.surfaceElevated,
                            ) {
                                EpisodeSortOption.entries.forEach { option ->
                                    val optLabel = when (option) {
                                        EpisodeSortOption.NEWEST -> stringResource(R.string.lib_sort_newest)
                                        EpisodeSortOption.OLDEST -> stringResource(R.string.lib_sort_oldest)
                                        EpisodeSortOption.SHORTEST -> stringResource(R.string.lib_sort_shortest)
                                        EpisodeSortOption.LONGEST -> stringResource(R.string.lib_sort_longest)
                                        EpisodeSortOption.TITLE -> stringResource(R.string.lib_sort_title)
                                    }
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = optLabel,
                                                color = if (option == sortOption) dynamicAccent else palette.textSecondary,
                                            )
                                        },
                                        onClick = {
                                            sortMenuOpen = false
                                            onSelectSort(option)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Inline library filter bar with Liquid Glass sheen
        item(key = "lib_search", contentType = "search_bar") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .icastsSurfaceGlass(
                        shape = RoundedCornerShape(16.dp),
                        elevation = 3.dp,
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_sf_magnifyingglass),
                    contentDescription = null,
                    tint = dynamicAccent.copy(alpha = 0.90f),
                    modifier = Modifier.size(18.dp),
                )
                BasicTextField(
                    value = filterQuery,
                    onValueChange = onFilterChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.textPrimary),
                    cursorBrush = SolidColor(dynamicAccent),
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        if (filterQuery.isEmpty()) {
                            Text("Filter library", style = MaterialTheme.typography.bodyLarge, color = palette.textSecondary)
                        }
                        inner()
                    },
                )
                if (filterQuery.isNotEmpty()) {
                    IconButton(onClick = { onFilterChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_clear_search), tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Apple Podcasts stacked inset menu card with purple leading icons & live counts
        item(key = "lib_menu", contentType = "menu_card") {
            val menuItems = listOf(
                Triple(LibrarySection.SUBSCRIPTIONS, stringResource(R.string.lib_section_subscriptions), subscriptions.size),
                Triple(LibrarySection.EPISODES, stringResource(R.string.lib_section_episodes), episodes.size),
                Triple(LibrarySection.STATIONS, stringResource(R.string.lib_section_stations), stationsCount),
                Triple(LibrarySection.FAVOURITES, stringResource(R.string.lib_section_favourites), favourites.size),
                Triple(LibrarySection.DOWNLOADS, stringResource(R.string.lib_section_downloads), downloads.size),
                Triple(LibrarySection.BOOKMARKS, stringResource(R.string.lib_section_bookmarks), bookmarks.size),
                Triple(LibrarySection.HISTORY, stringResource(R.string.lib_section_history), history.size),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .icastsSurfaceGlass(
                        shape = RoundedCornerShape(20.dp),
                        elevation = 4.dp,
                    ),
            ) {
                menuItems.forEachIndexed { idx, (sec, label, count) ->
                    val selected = sec == section && sec != LibrarySection.STATIONS
                    val icon = when (sec) {
                        LibrarySection.SUBSCRIPTIONS -> Icons.Outlined.Podcasts
                        LibrarySection.EPISODES -> Icons.Outlined.LibraryMusic
                        LibrarySection.STATIONS -> Icons.Outlined.Radio
                        LibrarySection.FAVOURITES -> Icons.Outlined.FavoriteBorder
                        LibrarySection.DOWNLOADS -> Icons.Outlined.Download
                        LibrarySection.BOOKMARKS -> Icons.Outlined.BookmarkBorder
                        LibrarySection.HISTORY -> Icons.Outlined.History
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (selected) accent.copy(alpha = 0.14f) else Color.Transparent)
                            .clickable {
                                IcastsHaptics.tick(haptics)
                                if (sec == LibrarySection.STATIONS) onOpenStations()
                                else onSelectSection(sec)
                            }
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 16.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = palette.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        if (count > 0) {
                            Text(
                                text = count.toString(),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = if (selected) accent else palette.textSecondary,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = if (selected) accent else palette.textTertiary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    if (idx < menuItems.lastIndex) {
                        HorizontalDivider(
                            color = palette.hairline,
                            thickness = 0.6.dp,
                            modifier = Modifier.padding(start = 52.dp),
                        )
                    }
                }
                HorizontalDivider(
                    color = palette.hairline,
                    thickness = 0.6.dp,
                    modifier = Modifier.padding(start = 52.dp),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            IcastsHaptics.tick(haptics)
                            onOpenStats()
                        }
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.BarChart,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = stringResource(R.string.home_listening_stats),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = palette.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = palette.textTertiary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        // Smart episode filter pills on Episodes tab
        if (section == LibrarySection.EPISODES && episodes.isNotEmpty()) {
            item(key = "lib_smart_filters", contentType = "filter_row") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(SmartEpisodeFilter.entries, key = { it.name }) { filter ->
                        val filterLabel = when (filter) {
                            SmartEpisodeFilter.ALL -> stringResource(R.string.lib_filter_all)
                            SmartEpisodeFilter.UNPLAYED -> stringResource(R.string.lib_filter_unplayed)
                            SmartEpisodeFilter.IN_PROGRESS -> stringResource(R.string.lib_filter_in_progress)
                            SmartEpisodeFilter.SHORT -> stringResource(R.string.lib_filter_short)
                        }
                        LibraryAccentPill(
                            label = filterLabel,
                            selected = smartFilter == filter,
                            accent = accent,
                            onClick = {
                                IcastsHaptics.tick(haptics)
                                onSelectSmartFilter(filter)
                            },
                        )
                    }
                }
            }
        }

        // Storage Manager card in Downloads tab (real file sizes!)
        if (section == LibrarySection.DOWNLOADS && downloads.isNotEmpty()) {
            item(key = "lib_storage_card", contentType = "summary_card") {
                StorageManagerCard(
                    summary = storageSummary,
                    dynamicAccent = accent,
                    onCleanPlayed = {
                        IcastsHaptics.confirm(haptics)
                        onCleanPlayedDownloads()
                    },
                    modifier = Modifier.padding(horizontal = 18.dp),
                )
            }
        }

        // Local Listening Insights card in History tab (real Room listening stats!)
        if (section == LibrarySection.HISTORY && (listeningInsights.totalMinutesListened > 0L || listeningInsights.completedEpisodes > 0)) {
            item(key = "lib_insights_card", contentType = "summary_card") {
                ListeningInsightsCard(
                    insights = listeningInsights,
                    dynamicAccent = dynamicAccent,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
        }

        when (section) {
            LibrarySection.SUBSCRIPTIONS -> {
                if (filteredSubscriptions.isEmpty()) {
                    item(key = "lib_subs_empty", contentType = "empty") {
                        EmptyGlassState(
                            icon = Icons.Outlined.Podcasts,
                            title = "No subscriptions yet",
                            subtitle = "Subscribe to podcasts from Explore or add a custom RSS feed URL.",
                            actionLabel = "Explore Podcasts",
                            onActionClick = onExploreClick,
                        )
                    }
                } else {
                    items(
                        items = filteredSubscriptions.chunked(2),
                        key = { pair -> pair.firstOrNull()?.feedUrl ?: pair.hashCode() },
                        contentType = { "sub_pair" },
                    ) { pair ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            pair.forEach { podcast ->
                                PodcastSquareTile(
                                    podcast = podcast,
                                    onClick = { onOpenPodcast(podcast) },
                                    onClickWithBounds = onOpenPodcastWithBounds?.let { cb ->
                                        { bounds -> cb(podcast, bounds) }
                                    },
                                    onLongClickWithBounds = onPodcastContextMenu?.let { cb ->
                                        { bounds -> cb(podcast, bounds) }
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
            LibrarySection.BOOKMARKS -> {
                if (filteredBookmarks.isEmpty()) {
                    item(key = "lib_bm_empty", contentType = "empty") {
                        EmptyGlassState(
                            icon = Icons.Outlined.BookmarkBorder,
                            title = "No bookmarks yet",
                            subtitle = "Tap Bookmark inside the player to save key moments and notes to jump back to anytime.",
                        )
                    }
                } else {
                    items(
                        items = filteredBookmarks,
                        key = { it.id },
                        contentType = { "bookmark" },
                    ) { bookmark ->
                        BookmarkRowItem(
                            bookmark = bookmark,
                            dynamicAccent = accent,
                            onJump = { onJumpToBookmark(bookmark) },
                            onDelete = { onDeleteBookmark(bookmark.id) },
                            modifier = Modifier.padding(horizontal = 18.dp),
                        )
                    }
                }
            }
            else -> {
                if (activeEpisodes.isEmpty()) {
                    item(key = "lib_eps_empty", contentType = "empty") {
                        val (icon, title, sub) = when (section) {
                            LibrarySection.DOWNLOADS -> Triple(Icons.Outlined.Download, "No downloads", "Episodes you download for offline listening will appear here.")
                            LibrarySection.HISTORY -> Triple(Icons.Outlined.History, "No listening history", "Start playing an episode and it will be tracked here.")
                            LibrarySection.FAVOURITES -> Triple(Icons.Outlined.FavoriteBorder, "No favourites yet", "Star episodes you love inside the player to save them here.")
                            else -> Triple(Icons.Outlined.LibraryMusic, "No matching episodes", "Try another smart filter or subscribe to more shows.")
                        }
                        EmptyGlassState(icon = icon, title = title, subtitle = sub)
                    }
                } else {
                    itemsIndexed(
                        items = activeEpisodes,
                        key = { _, ep -> ep.id },
                        contentType = { _, _ -> if (isBatchSelecting) "batch_ep" else "episode" },
                    ) { idx, ep ->
                        val isChecked = ep.id in selectedEpisodeIds
                        if (isBatchSelecting) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp)
                                    .clickable {
                                        selectedEpisodeIds = if (isChecked) {
                                            selectedEpisodeIds - ep.id
                                        } else {
                                            selectedEpisodeIds + ep.id
                                        }
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { checked ->
                                        selectedEpisodeIds = if (checked) {
                                            selectedEpisodeIds + ep.id
                                        } else {
                                            selectedEpisodeIds - ep.id
                                        }
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = accent,
                                        checkmarkColor = readableOnAccent(accent),
                                        uncheckedColor = palette.textSecondary,
                                    ),
                                )
                                Box(modifier = Modifier.weight(1f)) {
                                    ApplePodcastsEpisodeRow(
                                        episode = ep,
                                        accent = accent,
                                        onPlay = {
                                            selectedEpisodeIds = if (isChecked) {
                                                selectedEpisodeIds - ep.id
                                            } else {
                                                selectedEpisodeIds + ep.id
                                            }
                                        },
                                        onMore = {},
                                        showDivider = idx < activeEpisodes.lastIndex,
                                    )
                                }
                            }
                        } else {
                            SwipeableEpisodeRow(
                                episode = ep,
                                accent = accent,
                                onPlayNext = onPlayNext?.let { cb -> { cb(ep) } },
                                onTogglePlayed = onTogglePlayed?.let { cb -> { cb(ep) } },
                                onToggleFavourite = onToggleFavourite?.let { cb -> { cb(ep) } },
                                modifier = Modifier.padding(horizontal = 18.dp),
                            ) {
                                ApplePodcastsEpisodeRow(
                                    episode = ep,
                                    accent = accent,
                                    isCurrentlyPlaying = ep.id == currentEpisodeId,
                                    onPlay = { onPlayEpisode(ep, activeEpisodes) },
                                    onMore = {
                                        if (onEpisodeContextMenu != null) onEpisodeContextMenu(ep, null)
                                        else onEpisodeMore(ep)
                                    },
                                    onContextMenuWithBounds = onEpisodeContextMenu?.let { cb ->
                                        { bounds -> cb(ep, bounds) }
                                    },
                                    onTitleClick = onOpenEpisodeDetail?.let { cb -> { cb(ep) } },
                                    showDivider = idx < activeEpisodes.lastIndex,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    StickyGlassTopBar(
        visible = showStickyHeader,
        title = stringResource(R.string.nav_library),
        modifier = Modifier.align(Alignment.TopCenter),
        trailingContent = {
            if (canBatchSelect && activeEpisodes.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .background(if (isBatchSelecting) accent else palette.chipFill)
                        .border(0.6.dp, palette.rimSubtle, RoundedCornerShape(50))
                        .clickable {
                            IcastsHaptics.tick(haptics)
                            isBatchSelecting = !isBatchSelecting
                            if (!isBatchSelecting) selectedEpisodeIds = emptySet()
                        }
                        .padding(horizontal = 11.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = if (isBatchSelecting) Icons.Rounded.Check else Icons.Outlined.Checklist,
                        contentDescription = null,
                        tint = if (isBatchSelecting) readableOnAccent(accent) else palette.textPrimary,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = stringResource(if (isBatchSelecting) R.string.lib_done else R.string.lib_select),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (isBatchSelecting) readableOnAccent(accent) else palette.textPrimary,
                    )
                }
            }
            GlassIconButton(
                icon = Icons.Rounded.Add,
                contentDescription = "Add RSS feed",
                onClick = onAddRssClick,
                visualSize = 36.dp,
            )
            if (section != LibrarySection.SUBSCRIPTIONS && section != LibrarySection.BOOKMARKS) {
                Box {
                    GlassIconButton(
                        icon = Icons.Rounded.Sort,
                        contentDescription = "Sort episodes",
                        onClick = { sortMenuOpen = true },
                        visualSize = 36.dp,
                    )
                    DropdownMenu(
                        expanded = sortMenuOpen && showStickyHeader,
                        onDismissRequest = { sortMenuOpen = false },
                        containerColor = palette.surfaceElevated,
                    ) {
                        EpisodeSortOption.entries.forEach { option ->
                            val optLabel = when (option) {
                                EpisodeSortOption.NEWEST -> stringResource(R.string.lib_sort_newest)
                                EpisodeSortOption.OLDEST -> stringResource(R.string.lib_sort_oldest)
                                EpisodeSortOption.SHORTEST -> stringResource(R.string.lib_sort_shortest)
                                EpisodeSortOption.LONGEST -> stringResource(R.string.lib_sort_longest)
                                EpisodeSortOption.TITLE -> stringResource(R.string.lib_sort_title)
                            }
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = optLabel,
                                        color = if (option == sortOption) dynamicAccent else palette.textSecondary,
                                    )
                                },
                                onClick = {
                                    sortMenuOpen = false
                                    onSelectSort(option)
                                },
                            )
                        }
                    }
                }
            }
        },
    )

    if (isBatchSelecting && selectedEpisodesList.isNotEmpty()) {
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .padding(bottom = (bottomContentPadding - 16.dp).coerceAtLeast(0.dp))
                .icastsSurfaceGlass(
                    shape = RoundedCornerShape(22.dp),
                    accentTint = accent,
                    borderColor = accent.copy(alpha = 0.48f),
                    elevation = 8.dp,
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.lib_selected_count, selectedEpisodesList.size),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    BatchActionChip(
                        icon = Icons.Rounded.DoneAll,
                        label = stringResource(R.string.lib_mark_played),
                        accent = accent,
                        onClick = {
                            onBatchMarkPlayed?.invoke(selectedEpisodesList)
                            isBatchSelecting = false
                            selectedEpisodeIds = emptySet()
                        },
                    )
                }
                item {
                    BatchActionChip(
                        icon = Icons.Outlined.PlaylistAdd,
                        label = stringResource(R.string.lib_add_queue),
                        accent = accent,
                        onClick = {
                            onBatchAddToQueue?.invoke(selectedEpisodesList)
                            isBatchSelecting = false
                            selectedEpisodeIds = emptySet()
                        },
                    )
                }
                if (onBatchAddToStation != null) {
                    item {
                        BatchActionChip(
                            icon = Icons.Outlined.Radio,
                            label = stringResource(R.string.lib_add_station),
                            accent = accent,
                            onClick = { showStationPickerDialog = true },
                        )
                    }
                }
                if (section == LibrarySection.DOWNLOADS && onBatchDeleteDownloads != null) {
                    item {
                        BatchActionChip(
                            icon = Icons.Outlined.DeleteOutline,
                            label = stringResource(R.string.lib_delete_downloads),
                            accent = Color(0xFFFF4D6D),
                            onClick = {
                                onBatchDeleteDownloads(selectedEpisodesList)
                                isBatchSelecting = false
                                selectedEpisodeIds = emptySet()
                            },
                        )
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun BatchActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
) {
    val ink = remember(accent) { readableOnAccent(accent) }
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .background(accent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(15.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = ink,
            maxLines = 1,
        )
    }
}

@Composable
private fun StorageManagerCard(
    summary: StorageSummary,
    dynamicAccent: Color,
    onCleanPlayed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalIcastsColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .icastsSurfaceGlass(
                shape = RoundedCornerShape(20.dp),
                accentTint = dynamicAccent,
                elevation = 4.dp,
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
            Text(
                text = "Offline Storage",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = dynamicAccent,
            )
            Text(
                text = "${formatFileSize(summary.totalBytes)} used • ${summary.downloadedCount} episode(s)",
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = palette.textSecondary,
            )
        }
        if (summary.playedDownloadedCount > 0) {
            GlassButton(
                onClick = onCleanPlayed,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Icon(Icons.Outlined.CleaningServices, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(16.dp))
                Text(
                    text = "Clean (${summary.playedDownloadedCount})",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textPrimary,
                )
            }
        }
    }
}

@Composable
private fun ListeningInsightsCard(
    insights: ListeningInsights,
    dynamicAccent: Color,
    modifier: Modifier = Modifier,
) {
    val palette = LocalIcastsColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .icastsSurfaceGlass(
                shape = RoundedCornerShape(22.dp),
                accentTint = dynamicAccent,
                elevation = 4.dp,
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Listening Insights",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = dynamicAccent,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            InsightMetric(
                value = if (insights.totalMinutesListened >= 60L) {
                    val h = insights.totalMinutesListened / 60L
                    val m = insights.totalMinutesListened % 60L
                    "${h}h ${m}m"
                } else {
                    "${insights.totalMinutesListened}m"
                },
                label = "Listened",
                modifier = Modifier.weight(1f),
            )
            InsightMetric(
                value = "${insights.completedEpisodes}",
                label = "Completed",
                modifier = Modifier.weight(1f),
            )
            InsightMetric(
                value = "${insights.bookmarksCount}",
                label = "Bookmarks",
                modifier = Modifier.weight(1f),
            )
        }
        if (insights.topShows.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Top Shows",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textSecondary,
                )
                insights.topShows.forEach { show ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        PodcastArtwork(
                            url = show.artworkUrl,
                            contentDescription = show.title,
                            cornerRadius = 8.dp,
                            modifier = Modifier.size(32.dp),
                        )
                        Text(
                            text = show.title,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${show.minutesListened}m",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = dynamicAccent,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InsightMetric(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalIcastsColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(palette.chipFill)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                fontFeatureSettings = "tnum",
            ),
            color = palette.textPrimary,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary,
        )
    }
}

@Composable
private fun BookmarkRowItem(
    bookmark: BookmarkEntity,
    dynamicAccent: Color,
    onJump: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalIcastsColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .icastsSurfaceGlass(
                shape = RoundedCornerShape(16.dp),
                elevation = 3.dp,
            )
            .clickable(onClick = onJump)
            .padding(start = 12.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PodcastArtwork(
            url = bookmark.artworkUrl,
            contentDescription = bookmark.episodeTitle,
            cornerRadius = 10.dp,
            modifier = Modifier.size(48.dp),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(painter = painterResource(R.drawable.ic_sf_bookmark), contentDescription = null, tint = dynamicAccent, modifier = Modifier.size(14.dp))
                Text(
                    text = formatTimeMs(bookmark.positionMs),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = dynamicAccent,
                )
                Text(
                    text = "• ${bookmark.podcastTitle}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = bookmark.episodeTitle,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (bookmark.note.isNotBlank()) {
                Text(
                    text = bookmark.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clickable(onClick = onDelete),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.DeleteOutline,
                contentDescription = "Delete bookmark",
                tint = palette.textSecondary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun LibraryAccentPill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalIcastsColors.current
    val reduceMotion = LocalAppearanceSettings.current.reduceMotion
    val interaction = remember { MutableInteractionSource() }
    val selectedInk = remember(accent) { readableOnAccent(accent) }
    val bg by animateColorAsState(
        targetValue = if (selected) accent else palette.chipFill,
        animationSpec = IcastsMotion.iosInteractiveSpring(),
        label = "lib_pill_bg",
    )
    val borderCol by animateColorAsState(
        targetValue = if (selected) accent else palette.hairline,
        animationSpec = IcastsMotion.iosInteractiveSpring(),
        label = "lib_pill_border",
    )
    val textCol by animateColorAsState(
        targetValue = if (selected) selectedInk else palette.textPrimary.copy(alpha = 0.90f),
        animationSpec = IcastsMotion.iosInteractiveSpring(),
        label = "lib_pill_text",
    )
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .iosPressScale(interaction, pressedScale = 0.93f, reduceMotion = reduceMotion)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(bg)
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.White.copy(alpha = if (selected) 0.16f else if (palette.isLight) 0.42f else 0.08f),
                        0.65f to Color.Transparent,
                    )
                )
                .border(
                    width = 0.75.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            if (selected) Color.White.copy(alpha = 0.36f) else Color.White.copy(alpha = if (palette.isLight) 0.85f else 0.22f),
                            borderCol,
                        )
                    ),
                    shape = RoundedCornerShape(50),
                )
                .padding(horizontal = 16.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = textCol,
                maxLines = 1,
            )
        }
    }
}
