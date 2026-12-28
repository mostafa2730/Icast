package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Podcasts
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.EpisodeEntity
import com.example.data.model.ExploreCategory
import com.example.data.model.PodcastEntity
import com.example.data.model.UiState
import com.example.ui.components.ApplePodcastsEpisodeRow
import com.example.ui.components.EpisodeListShimmer
import com.example.ui.components.FeaturedPodcastShimmerRow
import com.example.ui.components.IcastsLogoBadge
import com.example.ui.components.QuickPickGroupedCard
import com.example.ui.components.SwipeableEpisodeRow
import com.example.ui.components.TopPickEditorialCard
import com.example.ui.components.UpNextEpisodeCard
import com.example.ui.glass.EmptyGlassState
import com.example.ui.glass.LocalAppearanceSettings
import com.example.ui.glass.StickyGlassTopBar
import com.example.ui.theme.IcastsHaptics
import com.example.ui.theme.IcastsMotion
import com.example.ui.theme.LocalIcastsColors
import com.example.ui.theme.iosPressScale
import com.example.ui.theme.readableOnAccent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    categories: List<ExploreCategory>,
    selectedCategory: ExploreCategory?,
    featuredPodcastsState: UiState<List<PodcastEntity>>,
    recommendedEpisodes: List<EpisodeEntity>,
    continueListening: List<EpisodeEntity>,
    subscribedEpisodes: List<EpisodeEntity>,
    dynamicAccent: Color,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    bottomContentPadding: Dp,
    onSelectCategory: (ExploreCategory?) -> Unit,
    onOpenPodcast: (PodcastEntity) -> Unit,
    onPlayEpisode: (EpisodeEntity, List<EpisodeEntity>) -> Unit,
    onEpisodeMore: (EpisodeEntity) -> Unit,
    onEpisodeContextMenu: ((EpisodeEntity, Rect?) -> Unit)? = null,
    onPodcastContextMenu: ((PodcastEntity, Rect?) -> Unit)? = null,
    onPlayNext: ((EpisodeEntity) -> Unit)? = null,
    onTogglePlayed: ((EpisodeEntity) -> Unit)? = null,
    onToggleFavourite: ((EpisodeEntity) -> Unit)? = null,
    onPlayAll: (List<EpisodeEntity>) -> Unit,
    onToggleProfileMenu: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenInsights: () -> Unit,
    onRetry: () -> Unit,
    currentEpisodeId: String? = null,
    onOpenPodcastWithBounds: ((PodcastEntity, Rect?) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = LocalIcastsColors.current
    val accent by animateColorAsState(
        targetValue = dynamicAccent,
        animationSpec = IcastsMotion.iosMorphSpring(),
        label = "home_dynamic_accent",
    )
    val haptics = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    val showStickyHeader by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 140
        }
    }

    val quickPicks = remember(recommendedEpisodes, subscribedEpisodes) {
        if (recommendedEpisodes.isNotEmpty()) recommendedEpisodes else subscribedEpisodes
    }
    val quickPickGroups = remember(quickPicks) {
        quickPicks.chunked(4)
    }
    val upNextItems = remember(continueListening, subscribedEpisodes, recommendedEpisodes) {
        when {
            continueListening.isNotEmpty() -> continueListening
            subscribedEpisodes.isNotEmpty() -> subscribedEpisodes.take(10)
            else -> recommendedEpisodes.take(10)
        }
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier
            .fillMaxSize()
            .background(palette.void),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val groupedCardWidth = (maxWidth * 0.85f).coerceIn(284.dp, 420.dp)

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomContentPadding),
                verticalArrangement = Arrangement.spacedBy(26.dp),
            ) {
                // Header: Bold "Home" matching VIVI reference + clean trailing History / Insights / Profile icons
                item(key = "home_header", contentType = "header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(top = 12.dp, start = 18.dp, end = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            IcastsLogoBadge(size = 32.dp, accent = accent)
                            Text(
                                text = stringResource(R.string.nav_home),
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontSize = 31.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.7).sp,
                                ),
                                color = palette.textPrimary,
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(0.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .testTag("home_history_button")
                                    .clickable(onClick = onOpenHistory),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_sf_clock),
                                    contentDescription = "Listening history",
                                    tint = palette.textPrimary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .testTag("home_insights_button")
                                    .clickable(onClick = onOpenInsights),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_sf_chart_bar),
                                    contentDescription = "Listening insights",
                                    tint = palette.textPrimary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .testTag("home_profile_button")
                                    .clickable(onClick = onToggleProfileMenu),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_sf_person_circle),
                                    contentDescription = "Profile and settings",
                                    tint = palette.textPrimary.copy(alpha = 0.94f),
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                        }
                    }
                }

                // Rounded pill category chips — selected chip uses dynamic cover color (replaces fixed red in reference)
                item(key = "home_categories", contentType = "categories") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item(key = "home_chip_all", contentType = "chip") {
                            HomeCategoryPill(
                                label = stringResource(R.string.category_all),
                                selected = selectedCategory == null,
                                accent = accent,
                                onClick = { onSelectCategory(null) },
                                modifier = Modifier.testTag("home_chip_all"),
                            )
                        }
                        items(
                            items = categories.take(8),
                            key = { it.id },
                            contentType = { "chip" },
                        ) { cat ->
                            HomeCategoryPill(
                                label = cat.label,
                                selected = selectedCategory?.id == cat.id,
                                accent = accent,
                                onClick = { onSelectCategory(cat) },
                                modifier = Modifier.testTag("home_chip_${cat.id}"),
                            )
                        }
                    }
                }

                // Apple Podcasts "Up Next" horizontal editorial shelf
                if (upNextItems.isNotEmpty()) {
                    item(key = "home_up_next", contentType = "shelf") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.home_up_next),
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontSize = 23.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = (-0.4).sp,
                                    ),
                                    color = palette.textPrimary,
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(25.dp),
                                )
                            }
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 18.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                items(
                                    items = upNextItems,
                                    key = { it.id },
                                    contentType = { "up_next_card" },
                                ) { ep ->
                                    UpNextEpisodeCard(
                                        episode = ep,
                                        accent = accent,
                                        isCurrentlyPlaying = ep.id == currentEpisodeId,
                                        onPlay = { onPlayEpisode(ep, upNextItems) },
                                        onMore = {
                                            if (onEpisodeContextMenu != null) onEpisodeContextMenu(ep, null)
                                            else onEpisodeMore(ep)
                                        },
                                        onLongClickWithBounds = onEpisodeContextMenu?.let { cb ->
                                            { bounds -> cb(ep, bounds) }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                // You Might Like > — tall portrait editorial cards with purple tinted bottom footer
                item(key = "home_you_might_like", contentType = "shelf") {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.home_you_might_like),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontSize = 23.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.4).sp,
                                ),
                                color = palette.textPrimary,
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(25.dp),
                            )
                        }
                        when (featuredPodcastsState) {
                            is UiState.Loading -> FeaturedPodcastShimmerRow()
                            is UiState.Error -> {
                                EmptyGlassState(
                                    icon = Icons.Outlined.Podcasts,
                                    title = "Unable to reach podcast directory",
                                    subtitle = featuredPodcastsState.message,
                                    actionLabel = "Retry",
                                    onActionClick = onRetry,
                                )
                            }
                            is UiState.Success -> {
                                val list = featuredPodcastsState.data
                                if (list.isNotEmpty()) {
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 18.dp),
                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    ) {
                                        items(
                                            items = list,
                                            key = { it.feedUrl },
                                            contentType = { "top_pick_card" },
                                        ) { podcast ->
                                            TopPickEditorialCard(
                                                podcast = podcast,
                                                tintColor = accent,
                                                onClick = { onOpenPodcast(podcast) },
                                                onClickWithBounds = onOpenPodcastWithBounds?.let { cb ->
                                                    { bounds -> cb(podcast, bounds) }
                                                },
                                                onLongClickWithBounds = onPodcastContextMenu?.let { cb ->
                                                    { bounds -> cb(podcast, bounds) }
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Quick picks section (4-row horizontally grouped stacks with peeking edge)
                item(key = "home_quick_picks", contentType = "shelf") {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Quick picks",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.4).sp,
                                ),
                                color = palette.textPrimary,
                            )
                            if (quickPicks.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable { onPlayAll(quickPicks) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(accent.copy(alpha = if (palette.isLight) 0.14f else 0.16f))
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(
                                                        Color.White.copy(alpha = if (palette.isLight) 0.45f else 0.10f),
                                                        Color.Transparent,
                                                    )
                                                )
                                            )
                                            .border(
                                                width = 0.85.dp,
                                                brush = Brush.verticalGradient(
                                                    listOf(accent.copy(alpha = 0.82f), accent.copy(alpha = 0.42f))
                                                ),
                                                shape = RoundedCornerShape(50),
                                            )
                                            .padding(horizontal = 16.dp, vertical = 7.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "Play all",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = accent,
                                        )
                                    }
                                }
                            }
                        }

                        when {
                            quickPickGroups.isNotEmpty() -> {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 18.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    items(
                                        items = quickPickGroups,
                                        key = { group -> group.firstOrNull()?.id ?: group.hashCode() },
                                        contentType = { "quick_pick_group" },
                                    ) { group ->
                                        QuickPickGroupedCard(
                                            episodes = group,
                                            cardWidth = groupedCardWidth,
                                            currentEpisodeId = currentEpisodeId,
                                            onPlayEpisode = { ep -> onPlayEpisode(ep, quickPicks) },
                                            onEpisodeMore = { ep ->
                                                if (onEpisodeContextMenu != null) onEpisodeContextMenu(ep, null)
                                                else onEpisodeMore(ep)
                                            },
                                            onEpisodeContextMenuWithBounds = onEpisodeContextMenu,
                                        )
                                    }
                                }
                            }
                            featuredPodcastsState is UiState.Loading -> {
                                Box(modifier = Modifier.padding(horizontal = 18.dp)) {
                                    EpisodeListShimmer(count = 4)
                                }
                            }
                            else -> {
                                EmptyGlassState(
                                    icon = Icons.Outlined.Podcasts,
                                    title = "No episodes loaded yet",
                                    subtitle = "Pull down to refresh or search for your favourite podcasts.",
                                )
                            }
                        }
                    }
                }

                // Latest Episodes from Followed Shows (Apple Podcasts row rhythm)
                if (subscribedEpisodes.isNotEmpty()) {
                    item(key = "home_latest", contentType = "episode_group") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Latest Episodes",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontSize = 23.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.3).sp,
                                ),
                                color = palette.textPrimary,
                                modifier = Modifier.padding(horizontal = 18.dp),
                            )
                            Column(
                                modifier = Modifier.padding(horizontal = 18.dp),
                            ) {
                                subscribedEpisodes.take(6).forEachIndexed { idx, ep ->
                                    SwipeableEpisodeRow(
                                        episode = ep,
                                        accent = accent,
                                        onPlayNext = onPlayNext?.let { cb -> { cb(ep) } },
                                        onTogglePlayed = onTogglePlayed?.let { cb -> { cb(ep) } },
                                        onToggleFavourite = onToggleFavourite?.let { cb -> { cb(ep) } },
                                    ) {
                                        ApplePodcastsEpisodeRow(
                                            episode = ep,
                                            accent = accent,
                                            isCurrentlyPlaying = ep.id == currentEpisodeId,
                                            onPlay = { onPlayEpisode(ep, subscribedEpisodes) },
                                            onMore = {
                                                if (onEpisodeContextMenu != null) onEpisodeContextMenu(ep, null)
                                                else onEpisodeMore(ep)
                                            },
                                            onContextMenuWithBounds = onEpisodeContextMenu?.let { cb ->
                                                { bounds -> cb(ep, bounds) }
                                            },
                                            showDivider = idx < subscribedEpisodes.take(6).lastIndex,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "home_bottom_spacer", contentType = "spacer") { Spacer(modifier = Modifier.height(10.dp)) }
            }

            StickyGlassTopBar(
                visible = showStickyHeader,
                title = stringResource(R.string.nav_home),
                modifier = Modifier.align(Alignment.TopCenter),
                leadingContent = {
                    IcastsLogoBadge(size = 26.dp, accent = accent)
                },
                trailingContent = {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(onClick = onOpenHistory),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_sf_clock),
                            contentDescription = "Listening history",
                            tint = palette.textPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(onClick = onOpenInsights),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_sf_chart_bar),
                            contentDescription = "Listening insights",
                            tint = palette.textPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(onClick = onToggleProfileMenu),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_sf_person_circle),
                            contentDescription = "Profile and settings",
                            tint = palette.textPrimary.copy(alpha = 0.94f),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                },
            )
        }
    }
}

@Composable
private fun HomeCategoryPill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalIcastsColors.current
    val haptics = LocalHapticFeedback.current
    val reduceMotion = LocalAppearanceSettings.current.reduceMotion
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val selectedTextColor = remember(accent) { readableOnAccent(accent) }
    val bg by animateColorAsState(
        targetValue = if (selected) accent else palette.surfaceElevated.copy(alpha = if (palette.isLight) 0.92f else 0.85f),
        animationSpec = IcastsMotion.iosInteractiveSpring(),
        label = "chip_bg",
    )
    val borderCol by animateColorAsState(
        targetValue = if (selected) accent else palette.hairline,
        animationSpec = IcastsMotion.iosInteractiveSpring(),
        label = "chip_border",
    )
    val textCol by animateColorAsState(
        targetValue = if (selected) selectedTextColor else palette.textPrimary.copy(alpha = 0.90f),
        animationSpec = IcastsMotion.iosInteractiveSpring(),
        label = "chip_text",
    )
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .iosPressScale(interaction, pressedScale = 0.93f, reduceMotion = reduceMotion)
            .clickable(interactionSource = interaction, indication = null) {
                IcastsHaptics.tick(haptics)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(bg)
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.White.copy(alpha = if (selected) 0.16f else if (palette.isLight) 0.45f else 0.08f),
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
                .padding(horizontal = 18.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = textCol,
                maxLines = 1,
            )
        }
    }
}
