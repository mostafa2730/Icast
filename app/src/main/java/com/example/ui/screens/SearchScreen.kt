package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.HistoryEdu
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.RssFeed
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SentimentVerySatisfied
import androidx.compose.material.icons.outlined.TheaterComedy
import androidx.compose.material.icons.rounded.Close
import androidx.compose.ui.graphics.Brush
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BookmarkEntity
import com.example.data.model.EpisodeEntity
import com.example.data.model.ExploreCategory
import com.example.data.model.PodcastEntity
import com.example.data.model.PodcastExpansionHelpers
import com.example.data.model.SearchHistoryEntity
import com.example.data.model.TranscriptSearchHit
import com.example.data.model.UiState
import com.example.ui.components.ApplePodcastsEpisodeRow
import com.example.ui.components.EpisodeListShimmer
import com.example.ui.components.PodcastArtwork
import com.example.ui.components.SwipeableEpisodeRow
import com.example.ui.components.formatTimeMs
import com.example.ui.glass.EmptyGlassState
import com.example.ui.glass.GlassSectionHeader
import com.example.ui.glass.LocalAppearanceSettings
import com.example.ui.glass.StickyGlassTopBar
import com.example.ui.glass.icastsSurfaceGlass
import com.example.ui.theme.IcastsHaptics
import com.example.ui.theme.IcastsMotion
import com.example.ui.theme.LocalIcastsColors
import com.example.ui.theme.iosPressScale

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun SearchScreen(
    query: String,
    categories: List<ExploreCategory> = emptyList(),
    remoteState: UiState<List<PodcastEntity>>,
    localEpisodes: List<EpisodeEntity>,
    transcriptHits: List<TranscriptSearchHit> = emptyList(),
    matchingBookmarks: List<BookmarkEntity> = emptyList(),
    searchHistory: List<SearchHistoryEntity>,
    bottomContentPadding: Dp,
    onQueryChange: (String) -> Unit,
    onSubmit: (String) -> Unit,
    onClearSearch: () -> Unit,
    onDeleteHistoryItem: (String) -> Unit,
    onClearHistory: () -> Unit,
    onOpenPodcast: (PodcastEntity) -> Unit,
    onPodcastContextMenu: ((PodcastEntity, Rect?) -> Unit)? = null,
    onPlayEpisode: (EpisodeEntity, List<EpisodeEntity>) -> Unit,
    onOpenTranscriptHit: (TranscriptSearchHit) -> Unit = {},
    onOpenBookmark: (BookmarkEntity) -> Unit = {},
    onEpisodeMore: (EpisodeEntity) -> Unit,
    onEpisodeContextMenu: ((EpisodeEntity, Rect?) -> Unit)? = null,
    onPlayNext: ((EpisodeEntity) -> Unit)? = null,
    onTogglePlayed: ((EpisodeEntity) -> Unit)? = null,
    onToggleFavourite: ((EpisodeEntity) -> Unit)? = null,
    onAddRssClick: () -> Unit,
    dynamicAccent: Color = Color.White,
    currentEpisodeId: String? = null,
    onOpenPodcastWithBounds: ((PodcastEntity, Rect?) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = LocalIcastsColors.current
    val haptics = LocalHapticFeedback.current
    val reduceMotion = LocalAppearanceSettings.current.reduceMotion
    val listState = rememberLazyListState()
    val showStickyHeader by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 120
        }
    }
    val accent by animateColorAsState(
        targetValue = dynamicAccent,
        animationSpec = IcastsMotion.iosMorphSpring(),
        label = "search_accent",
    )
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.void),
    ) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item(key = "search_header", contentType = "header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 12.dp, start = 20.dp, end = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = stringResource(R.string.nav_search),
                    style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.textPrimary,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .icastsSurfaceGlass(
                            shape = RoundedCornerShape(16.dp),
                            elevation = 3.dp,
                        )
                        .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_sf_magnifyingglass),
                        contentDescription = null,
                        tint = accent.copy(alpha = 0.90f),
                        modifier = Modifier.size(19.dp),
                    )
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.textPrimary),
                        cursorBrush = SolidColor(dynamicAccent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSubmit(query) }),
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 10.dp)
                            .testTag("search_input"),
                        decorationBox = { inner ->
                            if (query.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.search_placeholder),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = palette.textSecondary,
                                )
                            }
                            inner()
                        },
                    )
                    if (query.isNotEmpty()) {
                        IconButton(onClick = onClearSearch) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_clear_search),
                                tint = palette.textSecondary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }

        if (query.isBlank()) {
            // RSS Direct Add CTA
            item(key = "search_rss_cta", contentType = "cta") {
                val rssInteraction = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .iosPressScale(rssInteraction, pressedScale = 0.98f, reduceMotion = reduceMotion)
                        .icastsSurfaceGlass(
                            shape = RoundedCornerShape(18.dp),
                            accentTint = accent,
                            elevation = 4.dp,
                        )
                        .clickable(interactionSource = rssInteraction, indication = null) {
                            IcastsHaptics.tick(haptics)
                            onAddRssClick()
                        }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.RssFeed,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(24.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.search_add_rss), style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Text(stringResource(R.string.search_add_rss_sub), style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    }
                }
            }

            if (searchHistory.isNotEmpty()) {
                item(key = "search_recent_header", contentType = "section_header") {
                    GlassSectionHeader(
                        title = stringResource(R.string.search_recent),
                        actionLabel = stringResource(R.string.search_clear),
                        onActionClick = onClearHistory,
                    )
                }
                item(key = "search_recent_chips", contentType = "chip_flow") {
                    FlowRow(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        searchHistory.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(50))
                                    .background(palette.chipFill)
                                    .background(
                                        Brush.verticalGradient(
                                            0.0f to Color.White.copy(alpha = if (palette.isLight) 0.40f else 0.08f),
                                            0.65f to Color.Transparent,
                                        )
                                    )
                                    .border(
                                        width = 0.7.dp,
                                        brush = Brush.verticalGradient(
                                            listOf(
                                                Color.White.copy(alpha = if (palette.isLight) 0.85f else 0.24f),
                                                palette.rimSubtle,
                                            )
                                        ),
                                        shape = RoundedCornerShape(50),
                                    )
                                    .clickable { onSubmit(item.query) }
                                    .padding(start = 14.dp, end = 0.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Icon(painter = painterResource(R.drawable.ic_sf_clock), contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(item.query, style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable { onDeleteHistoryItem(item.query) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Remove",
                                        tint = palette.textSecondary,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                item(key = "search_empty_universe", contentType = "empty") {
                    EmptyGlassState(
                        icon = Icons.Outlined.Search,
                        title = "Search the podcast universe",
                        subtitle = "Find shows across any topic, search your subscribed episodes, or paste any RSS URL.",
                    )
                }
            }

            if (categories.isNotEmpty()) {
                item(key = "search_cats_header", contentType = "section_header") {
                    GlassSectionHeader(title = stringResource(R.string.explore_browse_categories))
                }
                items(
                    items = categories.chunked(2),
                    key = { rowCats -> rowCats.firstOrNull()?.id ?: rowCats.hashCode() },
                    contentType = { "category_pair" },
                ) { rowCats ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        rowCats.forEach { cat ->
                            val tileInteraction = remember(cat.id) { MutableInteractionSource() }
                            val icon = when (cat.id) {
                                "tech" -> Icons.Outlined.Memory
                                "news" -> Icons.Outlined.Newspaper
                                "science" -> Icons.Outlined.Science
                                "business" -> Icons.Outlined.BusinessCenter
                                "culture" -> Icons.Outlined.TheaterComedy
                                "comedy" -> Icons.Outlined.SentimentVerySatisfied
                                "history" -> Icons.Outlined.HistoryEdu
                                "health" -> Icons.Outlined.FavoriteBorder
                                "crime" -> Icons.Outlined.Policy
                                else -> Icons.Outlined.Public
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(86.dp)
                                    .iosPressScale(tileInteraction, pressedScale = 0.95f, reduceMotion = reduceMotion)
                                    .shadow(
                                        elevation = 4.dp,
                                        shape = RoundedCornerShape(18.dp),
                                        clip = false,
                                        ambientColor = cat.accentColor.copy(alpha = 0.22f),
                                        spotColor = Color.Black.copy(alpha = 0.32f),
                                    )
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(
                                                cat.accentColor.copy(alpha = 0.86f),
                                                cat.accentColor.copy(alpha = 0.48f),
                                                Color(0xFF1C1C1E),
                                            )
                                        )
                                    )
                                    .background(
                                        Brush.verticalGradient(
                                            0.0f to Color.White.copy(alpha = 0.16f),
                                            0.48f to Color.Transparent,
                                        )
                                    )
                                    .border(
                                        width = 0.75.dp,
                                        brush = Brush.verticalGradient(
                                            listOf(Color.White.copy(alpha = 0.34f), Color.White.copy(alpha = 0.08f))
                                        ),
                                        shape = RoundedCornerShape(18.dp),
                                    )
                                    .clickable(interactionSource = tileInteraction, indication = null) {
                                        IcastsHaptics.tick(haptics)
                                        onSubmit(cat.searchTerm)
                                    }
                                    .padding(14.dp),
                            ) {
                                Text(
                                    text = cat.label,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(end = 26.dp),
                                )
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.42f),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(28.dp),
                                )
                            }
                        }
                        if (rowCats.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        } else {
            // Subscribed / cached episodes matching query
            if (localEpisodes.isNotEmpty()) {
                val topMatches = localEpisodes.take(6)
                item(key = "search_local_header", contentType = "section_header") {
                    GlassSectionHeader(title = stringResource(R.string.search_from_library))
                }
                itemsIndexed(
                    items = topMatches,
                    key = { _, ep -> ep.id },
                    contentType = { _, _ -> "episode" },
                ) { idx, ep ->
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
                            onPlay = { onPlayEpisode(ep, localEpisodes) },
                            onMore = {
                                if (onEpisodeContextMenu != null) onEpisodeContextMenu(ep, null)
                                else onEpisodeMore(ep)
                            },
                            onContextMenuWithBounds = onEpisodeContextMenu?.let { cb ->
                                { bounds -> cb(ep, bounds) }
                            },
                            showDivider = idx < topMatches.lastIndex,
                        )
                    }
                }
            }

            // Cached / Generated Transcripts matching query
            if (transcriptHits.isNotEmpty()) {
                item(key = "search_transcripts_header", contentType = "section_header") {
                    GlassSectionHeader(title = stringResource(R.string.search_transcripts))
                }
                items(
                    items = transcriptHits,
                    key = { "tr_${it.episodeId}_${it.positionMs}" },
                    contentType = { "transcript_hit" },
                ) { hit ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp)
                            .icastsSurfaceGlass(
                                shape = RoundedCornerShape(16.dp),
                                elevation = 3.dp,
                            )
                            .clickable {
                                IcastsHaptics.tick(haptics)
                                onOpenTranscriptHit(hit)
                            }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Description,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(22.dp),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = PodcastExpansionHelpers.formatTimestampClock(hit.positionMs),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = accent,
                                )
                                Text(
                                    text = hit.episodeTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Text(
                                text = hit.snippet,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Personal Notes & Quote Bookmarks matching query
            if (matchingBookmarks.isNotEmpty()) {
                item(key = "search_bm_header", contentType = "section_header") {
                    GlassSectionHeader(title = stringResource(R.string.search_notes_bookmarks))
                }
                items(
                    items = matchingBookmarks,
                    key = { "bm_${it.id}" },
                    contentType = { "bookmark_hit" },
                ) { bm ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp)
                            .icastsSurfaceGlass(
                                shape = RoundedCornerShape(16.dp),
                                elevation = 3.dp,
                            )
                            .clickable {
                                IcastsHaptics.tick(haptics)
                                onOpenBookmark(bm)
                            }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.BookmarkBorder,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(22.dp),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = formatTimeMs(bm.positionMs),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = accent,
                                )
                                Text(
                                    text = bm.episodeTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (bm.note.isNotBlank()) {
                                Text(
                                    text = bm.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            // Remote podcast directory results
            item(key = "search_remote_header", contentType = "section_header") {
                GlassSectionHeader(title = stringResource(R.string.search_podcasts))
            }
            when (remoteState) {
                is UiState.Loading -> {
                    item(key = "search_loading", contentType = "shimmer") {
                        EpisodeListShimmer(count = 4)
                    }
                }
                is UiState.Error -> {
                    item(key = "search_error", contentType = "status") {
                        EmptyGlassState(
                            icon = Icons.Outlined.Search,
                            title = "Search unavailable",
                            subtitle = remoteState.message,
                            actionLabel = "Retry",
                            onActionClick = { onSubmit(query) },
                        )
                    }
                }
                is UiState.Success -> {
                    val podcasts = remoteState.data
                    if (podcasts.isEmpty()) {
                        item(key = "search_empty_results", contentType = "empty") {
                            EmptyGlassState(
                                icon = Icons.Outlined.Search,
                                title = "No matching podcasts",
                                subtitle = "Try another keyword or add the show's RSS feed directly.",
                                actionLabel = "Add RSS",
                                onActionClick = onAddRssClick,
                            )
                        }
                    } else {
                        items(
                            items = podcasts,
                            key = { it.feedUrl },
                            contentType = { "podcast_row" },
                        ) { podcast ->
                            var artBounds by remember(podcast.feedUrl) { mutableStateOf<Rect?>(null) }
                            val rowInteraction = remember(podcast.feedUrl) { MutableInteractionSource() }
                            var rowBounds by remember(podcast.feedUrl) { mutableStateOf<Rect?>(null) }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp)
                                    .onGloballyPositioned { rowBounds = it.boundsInWindow() }
                                    .iosPressScale(rowInteraction, pressedScale = 0.985f, reduceMotion = reduceMotion)
                                    .icastsSurfaceGlass(
                                        shape = RoundedCornerShape(16.dp),
                                        elevation = 3.dp,
                                    )
                                    .combinedClickable(
                                        interactionSource = rowInteraction,
                                        indication = null,
                                        onClick = {
                                            onOpenPodcastWithBounds?.invoke(podcast, artBounds) ?: onOpenPodcast(podcast)
                                        },
                                        onLongClick = onPodcastContextMenu?.let { cb ->
                                            {
                                                IcastsHaptics.confirm(haptics)
                                                cb(podcast, rowBounds)
                                            }
                                        },
                                    )
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                PodcastArtwork(
                                    url = podcast.artworkUrl,
                                    contentDescription = podcast.title,
                                    cornerRadius = 12.dp,
                                    modifier = Modifier
                                        .size(62.dp)
                                        .onGloballyPositioned { artBounds = it.boundsInWindow() },
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Text(
                                        text = podcast.title,
                                        style = MaterialTheme.typography.titleMedium,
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
                                    if (podcast.category.isNotBlank()) {
                                        Text(
                                            text = podcast.category,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accent.copy(alpha = 0.9f),
                                        )
                                    }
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
        title = stringResource(R.string.nav_search),
        modifier = Modifier.align(Alignment.TopCenter),
    )
    }
}
