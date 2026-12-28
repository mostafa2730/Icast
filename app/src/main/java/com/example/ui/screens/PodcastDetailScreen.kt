package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.EpisodeEntity
import com.example.data.model.EpisodeSortOption
import com.example.data.model.PodcastEntity
import com.example.data.model.PodcastSettingsEntity
import com.example.ui.components.ApplePodcastsEpisodeRow
import com.example.ui.components.PodcastArtwork
import com.example.ui.components.SwipeableEpisodeRow
import com.example.ui.components.formatSpeedLabel
import com.example.ui.glass.EmptyGlassState
import com.example.ui.glass.GlassIconButton
import com.example.ui.glass.LocalAppearanceSettings
import com.example.ui.glass.icastsSurfaceGlass
import com.example.ui.theme.ArtworkColors
import com.example.ui.theme.IcastsHaptics
import com.example.ui.theme.IcastsMotion
import com.example.ui.theme.LocalIcastsColors
import com.example.ui.theme.extractArtworkColors
import com.example.ui.theme.iosPressScale
import com.example.ui.theme.readableOnAccent
import com.example.ui.viewmodel.PodcastDetailState
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.ui.text.style.TextAlign

private enum class DetailEpisodeFilter(val label: String) {
    ALL("All"),
    UNPLAYED("Unplayed"),
    DOWNLOADED("Downloaded"),
    FAVOURITES("Favourites"),
}

@Composable
fun PodcastDetailScreen(
    state: PodcastDetailState,
    showSettings: PodcastSettingsEntity = PodcastSettingsEntity(feedUrl = state.podcast.feedUrl),
    bottomContentPadding: Dp,
    onBack: () -> Unit,
    onToggleSubscribe: (PodcastEntity) -> Unit,
    onToggleShowNotifications: (PodcastEntity, Boolean) -> Unit = { _, _ -> },
    onOpenShowSettings: () -> Unit = {},
    onPlayEpisode: (EpisodeEntity, List<EpisodeEntity>) -> Unit,
    onOpenEpisodeDetail: ((EpisodeEntity) -> Unit)? = null,
    onEpisodeMore: (EpisodeEntity) -> Unit,
    onEpisodeContextMenu: ((EpisodeEntity, Rect?) -> Unit)? = null,
    onPodcastArtworkClick: ((PodcastEntity, Rect?) -> Unit)? = null,
    onPlayNext: ((EpisodeEntity) -> Unit)? = null,
    onTogglePlayed: ((EpisodeEntity) -> Unit)? = null,
    onToggleFavourite: ((EpisodeEntity) -> Unit)? = null,
    hideHeroArtworkForTransition: Boolean = false,
    onHeroArtworkBoundsChanged: (Rect) -> Unit = {},
    currentEpisodeId: String? = null,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val palette = LocalIcastsColors.current
    val reduceMotion = LocalAppearanceSettings.current.reduceMotion
    val podcast = state.podcast
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onToggleShowNotifications(podcast, true)
    }
    val listState = rememberLazyListState()

    var artworkColors by remember(podcast.artworkUrl) { mutableStateOf(ArtworkColors()) }
    LaunchedEffect(podcast.artworkUrl) {
        if (podcast.artworkUrl.isNotBlank()) {
            artworkColors = extractArtworkColors(context, podcast.artworkUrl)
        }
    }
    val accent by animateColorAsState(
        targetValue = palette.accent,
        animationSpec = IcastsMotion.iosMorphSpring(),
        label = "detail_apple_purple_accent",
    )

    var notesExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(DetailEpisodeFilter.ALL) }
    var sortOption by remember { mutableStateOf(EpisodeSortOption.NEWEST) }
    var heroBounds by remember { mutableStateOf<Rect?>(null) }

    val showStickyHeader by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 360
        }
    }

    val hasCustomSettings = showSettings.customSpeed != null ||
        showSettings.skipIntroSec > 0 ||
        showSettings.skipOutroSec > 0 ||
        showSettings.voiceBoostEnabled

    val filteredEpisodes = remember(state.episodes, searchQuery, activeFilter, sortOption) {
        val byFilter = when (activeFilter) {
            DetailEpisodeFilter.ALL -> state.episodes
            DetailEpisodeFilter.UNPLAYED -> state.episodes.filter { !it.isPlayed }
            DetailEpisodeFilter.DOWNLOADED -> state.episodes.filter { it.localFilePath != null }
            DetailEpisodeFilter.FAVOURITES -> state.episodes.filter { it.isFavourite }
        }
        val bySearch = if (searchQuery.isBlank()) {
            byFilter
        } else {
            val q = searchQuery.trim()
            byFilter.filter {
                it.title.contains(q, ignoreCase = true) ||
                    it.description.contains(q, ignoreCase = true)
            }
        }
        when (sortOption) {
            EpisodeSortOption.NEWEST -> bySearch.sortedByDescending { it.publishedAtMs }
            EpisodeSortOption.OLDEST -> bySearch.sortedBy { it.publishedAtMs }
            EpisodeSortOption.SHORTEST -> bySearch.sortedBy { if (it.durationMs > 0L) it.durationMs else Long.MAX_VALUE }
            EpisodeSortOption.LONGEST -> bySearch.sortedByDescending { it.durationMs }
            EpisodeSortOption.TITLE -> bySearch.sortedBy { it.title.lowercase() }
        }
    }

    Box(modifier = modifier.fillMaxSize().background(palette.void)) {
        // Dynamic artwork-derived ambient glow fading cleanly into theme canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(440.dp)
                .background(
                    Brush.verticalGradient(
                        0.0f to artworkColors.primary.copy(alpha = if (palette.isLight) 0.42f else 0.64f),
                        0.56f to artworkColors.secondary.copy(alpha = if (palette.isLight) 0.18f else 0.30f),
                        1.0f to palette.void,
                    )
                )
        )

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomContentPadding),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "detail_hero", contentType = "hero") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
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
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            GlassIconButton(
                                icon = if (showSettings.notifyNewEpisodes) Icons.Rounded.NotificationsActive else Icons.Outlined.NotificationsOff,
                                contentDescription = if (showSettings.notifyNewEpisodes) "Mute show notifications" else "Enable show notifications",
                                tint = if (showSettings.notifyNewEpisodes) accent else palette.textSecondary,
                                onClick = {
                                    IcastsHaptics.confirm(haptics)
                                    val target = !showSettings.notifyNewEpisodes
                                    if (target && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.POST_NOTIFICATIONS,
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (!granted) {
                                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            return@GlassIconButton
                                        }
                                    }
                                    onToggleShowNotifications(podcast, target)
                                },
                                modifier = Modifier.testTag("podcast_detail_bell_button"),
                            )
                            GlassIconButton(
                                icon = Icons.Outlined.Tune,
                                contentDescription = "Show playback settings",
                                onClick = {
                                    IcastsHaptics.tick(haptics)
                                    onOpenShowSettings()
                                },
                                modifier = Modifier.testTag("podcast_detail_settings_button"),
                            )
                        }
                    }
                    PodcastArtwork(
                        url = podcast.artworkUrl,
                        contentDescription = podcast.title,
                        cornerRadius = 22.dp,
                        modifier = Modifier
                            .size(212.dp)
                            .onGloballyPositioned { coords ->
                                val b = coords.boundsInWindow()
                                heroBounds = b
                                onHeroArtworkBoundsChanged(b)
                            }
                            .graphicsLayer {
                                alpha = if (hideHeroArtworkForTransition) 0f else 1f
                            }
                            .border(0.6.dp, palette.hairline, RoundedCornerShape(22.dp))
                            .then(
                                if (onPodcastArtworkClick != null) {
                                    Modifier.clickable {
                                        IcastsHaptics.confirm(haptics)
                                        onPodcastArtworkClick(podcast, heroBounds)
                                    }
                                } else Modifier
                            ),
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = podcast.title,
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontSize = 25.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.5).sp,
                            ),
                            color = palette.textPrimary,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = podcast.author.ifBlank { podcast.category },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                        val metaLine = remember(podcast.category, state.episodes.size) {
                            buildList {
                                if (podcast.category.isNotBlank()) add(podcast.category)
                                if (state.episodes.isNotEmpty()) add("${state.episodes.size} episodes")
                            }.joinToString(" • ")
                        }
                        if (metaLine.isNotEmpty()) {
                            Text(
                                text = metaLine,
                                style = MaterialTheme.typography.labelMedium,
                                color = accent,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val followInteraction = remember { MutableInteractionSource() }
                        val followBg by animateColorAsState(
                            targetValue = if (podcast.isSubscribed) palette.surfaceElevated else accent,
                            animationSpec = IcastsMotion.iosInteractiveSpring(),
                            label = "follow_bg",
                        )
                        val followBorder by animateColorAsState(
                            targetValue = if (podcast.isSubscribed) accent.copy(alpha = 0.65f) else accent,
                            animationSpec = IcastsMotion.iosInteractiveSpring(),
                            label = "follow_border",
                        )
                        val followInk = if (podcast.isSubscribed) accent else readableOnAccent(accent)

                        val followShape = RoundedCornerShape(14.dp)
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .iosPressScale(followInteraction, pressedScale = 0.96f, reduceMotion = reduceMotion)
                                .then(
                                    if (podcast.isSubscribed) {
                                        Modifier.icastsSurfaceGlass(
                                            shape = followShape,
                                            accentTint = accent,
                                            borderColor = accent.copy(alpha = 0.55f),
                                            elevation = 2.dp,
                                        )
                                    } else {
                                        Modifier
                                            .clip(followShape)
                                            .background(followBg)
                                            .background(
                                                Brush.verticalGradient(
                                                    0.0f to Color.White.copy(alpha = 0.24f),
                                                    0.5f to Color.Transparent,
                                                )
                                            )
                                            .border(
                                                0.85.dp,
                                                Brush.verticalGradient(
                                                    listOf(Color.White.copy(alpha = 0.42f), followBorder)
                                                ),
                                                followShape,
                                            )
                                    }
                                )
                                .clickable(interactionSource = followInteraction, indication = null) {
                                    IcastsHaptics.confirm(haptics)
                                    onToggleSubscribe(podcast)
                                },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = if (podcast.isSubscribed) Icons.Rounded.Check else Icons.Rounded.Add,
                                contentDescription = null,
                                tint = followInk,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = if (podcast.isSubscribed) "Following" else "Follow",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = followInk,
                                modifier = Modifier.padding(start = 6.dp),
                            )
                        }

                        if (state.episodes.isNotEmpty()) {
                            val latestInteraction = remember { MutableInteractionSource() }
                            Row(
                                modifier = Modifier
                                    .height(48.dp)
                                    .iosPressScale(latestInteraction, pressedScale = 0.95f, reduceMotion = reduceMotion)
                                    .icastsSurfaceGlass(
                                        shape = RoundedCornerShape(14.dp),
                                        elevation = 2.dp,
                                    )
                                    .clickable(interactionSource = latestInteraction, indication = null) {
                                        IcastsHaptics.tick(haptics)
                                        onPlayEpisode(state.episodes.first(), state.episodes)
                                    }
                                    .padding(horizontal = 20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_sf_play_fill),
                                    contentDescription = null,
                                    tint = palette.textPrimary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    "Latest",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = palette.textPrimary,
                                )
                            }
                        }
                    }

                    if (hasCustomSettings) {
                        val summary = buildList {
                            showSettings.customSpeed?.let { add("${formatSpeedLabel(it)} speed") }
                            if (showSettings.skipIntroSec > 0) add("Skip ${showSettings.skipIntroSec}s intro")
                            if (showSettings.skipOutroSec > 0) add("Skip ${showSettings.skipOutroSec}s outro")
                            if (showSettings.voiceBoostEnabled) add("Voice Boost")
                        }.joinToString(" • ")
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .background(accent.copy(alpha = 0.14f))
                                .border(0.65.dp, accent.copy(alpha = 0.36f), RoundedCornerShape(50))
                                .clickable {
                                    IcastsHaptics.tick(haptics)
                                    onOpenShowSettings()
                                }
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = summary,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = accent,
                            )
                        }
                    }

                    if (podcast.description.isNotBlank()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .icastsSurfaceGlass(shape = RoundedCornerShape(18.dp), highlightScale = 0.8f)
                                .clickable { notesExpanded = !notesExpanded }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Text(
                                text = podcast.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary,
                                maxLines = if (notesExpanded) Int.MAX_VALUE else 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (notesExpanded) "Show less" else "Read more",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = accent,
                            )
                        }
                    }
                }
            }

            // Search bar & header for episodes
            item(key = "detail_controls", contentType = "controls") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Episodes (${filteredEpisodes.size})",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.textPrimary,
                        )
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .icastsSurfaceGlass(shape = RoundedCornerShape(50))
                                .clickable {
                                    sortOption = when (sortOption) {
                                        EpisodeSortOption.NEWEST -> EpisodeSortOption.OLDEST
                                        EpisodeSortOption.OLDEST -> EpisodeSortOption.SHORTEST
                                        else -> EpisodeSortOption.NEWEST
                                    }
                                    IcastsHaptics.tick(haptics)
                                }
                                .padding(horizontal = 13.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                            Text(sortOption.label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                        }
                    }

                    // Unified episode search field
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp)
                            .icastsSurfaceGlass(shape = RoundedCornerShape(16.dp))
                            .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_sf_magnifyingglass),
                            contentDescription = null,
                            tint = accent.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp),
                        )
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.textPrimary),
                            cursorBrush = SolidColor(accent),
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 8.dp),
                            decorationBox = { inner ->
                                if (searchQuery.isEmpty()) Text("Search episodes in this show", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                                inner()
                            },
                        )
                        if (searchQuery.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { searchQuery = "" },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }

                    // Dynamic-accent filter pills matching Home / Library
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(
                            items = DetailEpisodeFilter.entries,
                            key = { it.name },
                        ) { filter ->
                            DetailAccentPill(
                                label = filter.label,
                                selected = activeFilter == filter,
                                accent = accent,
                                onClick = {
                                    IcastsHaptics.tick(haptics)
                                    activeFilter = filter
                                },
                                modifier = Modifier.testTag("detail_filter_${filter.name.lowercase()}"),
                            )
                        }
                    }
                }
            }

            if (state.isLoading && state.episodes.isEmpty()) {
                item(key = "detail_loading", contentType = "status") {
                    Box(modifier = Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = accent, strokeWidth = 2.5.dp)
                    }
                }
            } else if (state.error != null && state.episodes.isEmpty()) {
                item(key = "detail_error", contentType = "status") {
                    Text(
                        text = state.error,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                        modifier = Modifier.padding(horizontal = 18.dp),
                    )
                }
            } else if (filteredEpisodes.isEmpty()) {
                item(key = "detail_empty", contentType = "status") {
                    EmptyGlassState(
                        icon = Icons.Outlined.SearchOff,
                        title = "No matching episodes",
                        subtitle = "Try clearing your search or switching the episode filter.",
                        actionLabel = if (searchQuery.isNotEmpty() || activeFilter != DetailEpisodeFilter.ALL) "Reset filters" else null,
                        onActionClick = {
                            searchQuery = ""
                            activeFilter = DetailEpisodeFilter.ALL
                        },
                    )
                }
            } else {
                itemsIndexed(
                    items = filteredEpisodes,
                    key = { _, ep -> ep.id },
                    contentType = { _, _ -> "episode_row" },
                ) { idx, ep ->
                    SwipeableEpisodeRow(
                        episode = ep,
                        accent = accent,
                        onPlayNext = onPlayNext?.let { cb -> { cb(ep) } },
                        onTogglePlayed = onTogglePlayed?.let { cb -> { cb(ep) } },
                        onToggleFavourite = onToggleFavourite?.let { cb -> { cb(ep) } },
                        modifier = Modifier
                            .animateItem()
                            .padding(horizontal = 18.dp),
                    ) {
                        ApplePodcastsEpisodeRow(
                            episode = ep,
                            accent = accent,
                            isCurrentlyPlaying = ep.id == currentEpisodeId,
                            onPlay = { onPlayEpisode(ep, filteredEpisodes) },
                            onMore = {
                                if (onEpisodeContextMenu != null) onEpisodeContextMenu(ep, null)
                                else onEpisodeMore(ep)
                            },
                            onContextMenuWithBounds = onEpisodeContextMenu?.let { cb ->
                                { bounds -> cb(ep, bounds) }
                            },
                            onTitleClick = onOpenEpisodeDetail?.let { cb -> { cb(ep) } },
                            showDivider = idx < filteredEpisodes.lastIndex,
                        )
                    }
                }
            }
        }

        // Collapsible sticky translucent top bar when scrolling down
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
                        url = podcast.artworkUrl,
                        contentDescription = null,
                        cornerRadius = 8.dp,
                        modifier = Modifier
                            .size(34.dp)
                            .border(0.5.dp, palette.hairline, RoundedCornerShape(8.dp)),
                    )
                    Text(
                        text = podcast.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .background(if (podcast.isSubscribed) palette.surfaceElevated else accent)
                            .border(
                                0.7.dp,
                                if (podcast.isSubscribed) accent.copy(alpha = 0.55f) else accent,
                                RoundedCornerShape(50),
                            )
                            .clickable {
                                IcastsHaptics.confirm(haptics)
                                onToggleSubscribe(podcast)
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (podcast.isSubscribed) "Following" else "Follow",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (podcast.isSubscribed) accent else readableOnAccent(accent),
                        )
                    }
                    GlassIconButton(
                        icon = Icons.Outlined.Tune,
                        contentDescription = "Show settings",
                        onClick = {
                            IcastsHaptics.tick(haptics)
                            onOpenShowSettings()
                        },
                        visualSize = 36.dp,
                        iconSize = 18.dp,
                    )
                }
                HorizontalDivider(color = palette.hairline, thickness = 0.7.dp)
            }
        }
    }
}

@Composable
private fun DetailAccentPill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalIcastsColors.current
    val reduceMotion = LocalAppearanceSettings.current.reduceMotion
    val interaction = remember(label) { MutableInteractionSource() }
    val selectedInk = remember(accent) { readableOnAccent(accent) }
    val bg by animateColorAsState(
        targetValue = if (selected) accent else palette.surfaceElevated,
        animationSpec = IcastsMotion.iosInteractiveSpring(),
        label = "detail_pill_bg",
    )
    val borderCol by animateColorAsState(
        targetValue = if (selected) accent else palette.hairline,
        animationSpec = IcastsMotion.iosInteractiveSpring(),
        label = "detail_pill_border",
    )
    val textCol by animateColorAsState(
        targetValue = if (selected) selectedInk else palette.textPrimary.copy(alpha = 0.90f),
        animationSpec = IcastsMotion.iosInteractiveSpring(),
        label = "detail_pill_text",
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
                        0.0f to Color.White.copy(alpha = if (selected) 0.24f else if (palette.isLight) 0.42f else 0.09f),
                        0.55f to Color.Transparent,
                    )
                )
                .border(
                    width = 0.75.dp,
                    brush = Brush.verticalGradient(
                        if (selected) {
                            listOf(Color.White.copy(alpha = 0.42f), borderCol)
                        } else {
                            listOf(Color.White.copy(alpha = if (palette.isLight) 0.85f else 0.22f), borderCol)
                        }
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
