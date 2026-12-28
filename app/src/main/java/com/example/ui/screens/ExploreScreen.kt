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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.HistoryEdu
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.SentimentVerySatisfied
import androidx.compose.material.icons.outlined.TheaterComedy
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ExploreCategory
import com.example.data.model.PodcastEntity
import com.example.data.model.UiState
import com.example.ui.components.FeaturedPodcastShimmerRow
import com.example.ui.components.PodcastSquareTile
import com.example.ui.components.RankedPodcastRow
import com.example.ui.components.TopPickEditorialCard
import com.example.ui.glass.EmptyGlassState
import com.example.ui.glass.GlassIconButton
import com.example.ui.glass.LocalAppearanceSettings
import com.example.ui.glass.StickyGlassTopBar
import com.example.ui.glass.icastsSurfaceGlass
import com.example.ui.theme.IcastsHaptics
import com.example.ui.theme.IcastsMotion
import com.example.ui.theme.LocalIcastsColors
import com.example.ui.theme.iosPressScale
import com.example.ui.theme.readableOnAccent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    categories: List<ExploreCategory>,
    selectedCategory: ExploreCategory?,
    podcastsState: UiState<List<PodcastEntity>>,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    bottomContentPadding: Dp,
    onSelectCategory: (ExploreCategory?) -> Unit,
    onOpenPodcast: (PodcastEntity) -> Unit,
    onPodcastContextMenu: ((PodcastEntity, Rect?) -> Unit)? = null,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    dynamicAccent: Color = Color.White,
    onOpenPodcastWithBounds: ((PodcastEntity, Rect?) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = LocalIcastsColors.current
    val accent by animateColorAsState(
        targetValue = dynamicAccent,
        animationSpec = IcastsMotion.iosMorphSpring(),
        label = "explore_accent",
    )
    val haptics = LocalHapticFeedback.current
    val reduceMotion = LocalAppearanceSettings.current.reduceMotion
    val listState = rememberLazyListState()
    val showStickyHeader by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 120
        }
    }
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier
            .fillMaxSize()
            .background(palette.void),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomContentPadding),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
        item(key = "explore_header", contentType = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 12.dp, start = 20.dp, end = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.nav_explore),
                    style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.textPrimary,
                )
                GlassIconButton(
                    icon = Icons.Outlined.Person,
                    contentDescription = "Settings",
                    onClick = onOpenSettings,
                    visualSize = 38.dp,
                )
            }
        }

        // Search shortcut pill with Liquid Glass surface
        item(key = "explore_search_pill", contentType = "search_bar") {
            val searchInteraction = remember { MutableInteractionSource() }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .iosPressScale(searchInteraction, pressedScale = 0.98f, reduceMotion = reduceMotion)
                    .icastsSurfaceGlass(
                        shape = RoundedCornerShape(16.dp),
                        elevation = 3.dp,
                    )
                    .clickable(interactionSource = searchInteraction, indication = null) {
                        IcastsHaptics.tick(haptics)
                        onOpenSearch()
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_sf_magnifyingglass),
                    contentDescription = null,
                    tint = accent.copy(alpha = 0.92f),
                    modifier = Modifier.size(19.dp),
                )
                Text(
                    text = stringResource(R.string.explore_search_prompt),
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.textSecondary,
                )
            }
        }

        // Featured editorial carousel + Apple Podcasts ranked Top Shows shelf
        item(key = "explore_featured_title", contentType = "section_title") {
            Text(
                text = selectedCategory?.let { "${it.label} ${stringResource(R.string.explore_featured)}" }
                    ?: stringResource(R.string.explore_featured),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 23.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.4).sp,
                ),
                color = palette.textPrimary,
                modifier = Modifier.padding(horizontal = 18.dp),
            )
        }

        when (podcastsState) {
            is UiState.Loading -> {
                item(key = "explore_loading", contentType = "shimmer") {
                    FeaturedPodcastShimmerRow()
                }
            }
            is UiState.Error -> {
                item(key = "explore_error", contentType = "status") {
                    EmptyGlassState(
                        icon = Icons.Outlined.Explore,
                        title = "Couldn't load charts",
                        subtitle = podcastsState.message,
                        actionLabel = "Retry",
                        onActionClick = { onSelectCategory(selectedCategory) },
                    )
                }
            }
            is UiState.Success -> {
                val list = podcastsState.data
                if (list.isEmpty()) {
                    item(key = "explore_empty", contentType = "status") {
                        EmptyGlassState(
                            icon = Icons.Outlined.Explore,
                            title = "No shows found",
                            subtitle = "Try selecting another category.",
                        )
                    }
                } else {
                    item(key = "explore_featured_row", contentType = "shelf") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            items(
                                items = list.take(6),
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

                    // Top Shows ranked list (1, 2, 3, 4, 5)
                    val topRanked = list.take(5)
                    item(key = "explore_top_ranked", contentType = "ranked_list") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = selectedCategory?.let { "${stringResource(R.string.explore_top_shows)} • ${it.label}" }
                                    ?: stringResource(R.string.explore_top_shows),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontSize = 23.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.4).sp,
                                ),
                                color = palette.textPrimary,
                                modifier = Modifier.padding(bottom = 6.dp),
                            )
                            topRanked.forEachIndexed { idx, podcast ->
                                RankedPodcastRow(
                                    rank = idx + 1,
                                    podcast = podcast,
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

                    // 2-column vibrant tinted category tiles
                    item(key = "explore_categories_grid", contentType = "categories") {
                        Column(
                            modifier = Modifier.padding(horizontal = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.explore_browse_categories),
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontSize = 23.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = (-0.4).sp,
                                    ),
                                    color = palette.textPrimary,
                                )
                                if (selectedCategory != null) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(accent)
                                            .clickable {
                                                IcastsHaptics.tick(haptics)
                                                onSelectCategory(null)
                                            }
                                            .padding(horizontal = 14.dp, vertical = 6.dp),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.category_all),
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = readableOnAccent(accent),
                                        )
                                    }
                                }
                            }
                            categories.chunked(2).forEach { rowCats ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    rowCats.forEach { cat ->
                                        val isSelected = selectedCategory?.id == cat.id
                                        CategoryGlassTile(
                                            category = cat,
                                            selected = isSelected,
                                            dynamicAccent = accent,
                                            onClick = {
                                                IcastsHaptics.tick(haptics)
                                                onSelectCategory(if (isSelected) null else cat)
                                            },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    if (rowCats.size == 1) Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    val gridShows = list.drop(5)
                    if (gridShows.isNotEmpty()) {
                        item(key = "explore_discover_title", contentType = "section_title") {
                            Text(
                                text = "Discover More",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontSize = 23.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.4).sp,
                                ),
                                color = palette.textPrimary,
                                modifier = Modifier.padding(horizontal = 18.dp),
                            )
                        }
                        items(
                            items = gridShows.chunked(2),
                            key = { pair -> pair.firstOrNull()?.feedUrl ?: pair.hashCode() },
                            contentType = { "show_pair" },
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
            }
        }
        }
        StickyGlassTopBar(
            visible = showStickyHeader,
            title = stringResource(R.string.nav_explore),
            modifier = Modifier.align(Alignment.TopCenter),
            trailingContent = {
                GlassIconButton(
                    icon = Icons.Outlined.Person,
                    contentDescription = "Settings",
                    onClick = onOpenSettings,
                    visualSize = 36.dp,
                )
            },
        )
        }
    }
}

@Composable
private fun CategoryGlassTile(
    category: ExploreCategory,
    selected: Boolean,
    dynamicAccent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(18.dp)
    val icon = when (category.id) {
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
    val reduceMotion = LocalAppearanceSettings.current.reduceMotion
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .height(94.dp)
            .iosPressScale(interaction, pressedScale = 0.95f, reduceMotion = reduceMotion)
            .shadow(
                elevation = if (selected) 8.dp else 4.dp,
                shape = shape,
                clip = false,
                ambientColor = category.accentColor.copy(alpha = 0.25f),
                spotColor = Color.Black.copy(alpha = 0.35f),
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        category.accentColor.copy(alpha = if (selected) 0.92f else 0.76f),
                        category.accentColor.copy(alpha = if (selected) 0.58f else 0.34f),
                        Color(0xFF141618).copy(alpha = 0.92f),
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
                width = if (selected) 1.5.dp else 0.75.dp,
                brush = if (selected) {
                    Brush.verticalGradient(listOf(dynamicAccent, dynamicAccent.copy(alpha = 0.6f)))
                } else {
                    Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.34f), Color.White.copy(alpha = 0.08f)))
                },
                shape = shape,
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(14.dp),
    ) {
        Text(
            text = category.label,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(end = 28.dp),
        )
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White.copy(alpha = if (selected) 0.66f else 0.38f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(30.dp),
        )
    }
}
