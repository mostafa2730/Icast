package com.example.ui

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.AppLanguage
import com.example.data.local.GlassPreset
import com.example.data.local.NavBarStyle
import com.example.data.model.AppTab
import com.example.data.model.EpisodeEntity
import com.example.data.model.LibrarySection
import com.example.ui.components.ContextMenuStyle
import com.example.ui.components.ContextMenuTarget
import com.example.ui.components.IcastsContextMenuOverlay
import com.example.ui.components.inferContextMenuStyle
import com.example.ui.components.IcastsLogoMark
import com.example.ui.components.PodcastArtwork
import com.example.ui.components.formatTimeMs
import com.example.ui.glass.CollapsedNavCircleButton
import com.example.ui.glass.CollapsedSearchCircleButton
import com.example.ui.glass.LiquidBottomTabsBar
import com.example.ui.glass.LocalAppearanceSettings
import com.example.ui.glass.LocalBackdrop
import com.example.ui.glass.captureIcastsBackdrop
import com.example.ui.glass.icastsGlass
import com.example.ui.glass.rememberIcastsBackdrop
import com.example.ui.player.AddRssFeedSheet
import com.example.ui.player.AudioOutputSheet
import com.example.ui.player.BookmarkNoteSheet
import com.example.ui.player.ChaptersSheet
import com.example.ui.player.EpisodeOptionsSheet
import com.example.ui.player.FullPlayerSheet
import com.example.ui.player.FullscreenVideoOverlay
import com.example.ui.player.ListeningInsightsSheet
import com.example.ui.player.MiniPlayerBar
import com.example.ui.player.PlaybackSpeedSheet
import com.example.ui.player.PodcastSettingsSheet
import com.example.ui.player.QuoteCardData
import com.example.ui.player.ShareQuoteCardSheet
import com.example.ui.player.SleepTimerSheet
import com.example.ui.screens.AppearanceSettingsScreen
import com.example.ui.screens.EpisodeDetailScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.PodcastDetailScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StationsScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.theme.DarkIcastsColors
import com.example.ui.theme.IcastsHaptics
import com.example.ui.theme.IcastsMotion
import com.example.ui.theme.LocalIcastsColors
import com.example.ui.theme.clampCollapseFraction
import com.example.ui.theme.iosPressScale
import com.example.ui.theme.settleCollapseTarget
import com.example.ui.viewmodel.IcastsViewModel
import com.example.ui.viewmodel.PodcastDetailState
import com.kyant.shapes.RoundedRectangle
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private sealed interface IcastsMainRoute {
    val depth: Int
    data class Tab(val tab: AppTab) : IcastsMainRoute { override val depth = 0 }
    data class Detail(val feedUrl: String) : IcastsMainRoute { override val depth = 1 }
    data class EpisodeDetail(val episodeId: String) : IcastsMainRoute { override val depth = 2 }
    data object Stations : IcastsMainRoute { override val depth = 1 }
    data object Stats : IcastsMainRoute { override val depth = 1 }
    data object Settings : IcastsMainRoute { override val depth = 1 }
    data object Appearance : IcastsMainRoute { override val depth = 2 }
}

@Composable
fun IcastsApp(viewModel: IcastsViewModel) {
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val settings by viewModel.appearanceSettings.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val activePlayer by viewModel.activePlayer.collectAsStateWithLifecycle()
    val artworkColors by viewModel.artworkColors.collectAsStateWithLifecycle()
    val isFullPlayerOpen by viewModel.isFullPlayerOpen.collectAsStateWithLifecycle()
    val isSettingsOpen by viewModel.isSettingsOpen.collectAsStateWithLifecycle()
    val isAppearanceOpen by viewModel.isAppearanceSettingsOpen.collectAsStateWithLifecycle()
    val podcastDetail by viewModel.podcastDetail.collectAsStateWithLifecycle()
    val selectedEpisodeDetail by viewModel.selectedEpisodeDetail.collectAsStateWithLifecycle()
    val episodeDetailChapters by viewModel.episodeDetailChapters.collectAsStateWithLifecycle()
    val episodeDetailTranscript by viewModel.episodeDetailTranscript.collectAsStateWithLifecycle()
    val isStationsOpen by viewModel.isStationsOpen.collectAsStateWithLifecycle()
    val isStatsOpen by viewModel.isStatsOpen.collectAsStateWithLifecycle()

    val featuredState by viewModel.featuredPodcastsState.collectAsStateWithLifecycle()
    val homeCategory by viewModel.selectedHomeCategory.collectAsStateWithLifecycle()
    val recommendedEpisodes by viewModel.recommendedEpisodes.collectAsStateWithLifecycle()
    val exploreState by viewModel.explorePodcastsState.collectAsStateWithLifecycle()
    val exploreCategory by viewModel.selectedExploreCategory.collectAsStateWithLifecycle()

    val subscriptions by viewModel.subscribedPodcasts.collectAsStateWithLifecycle()
    val subscribedEpisodes by viewModel.subscribedEpisodes.collectAsStateWithLifecycle()
    val continueListening by viewModel.continueListening.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val favourites by viewModel.favourites.collectAsStateWithLifecycle()
    val queue by viewModel.queueEpisodes.collectAsStateWithLifecycle()
    val customStations by viewModel.customStations.collectAsStateWithLifecycle()
    val allLibraryEpisodes by viewModel.allLibraryEpisodes.collectAsStateWithLifecycle()

    val librarySection by viewModel.librarySection.collectAsStateWithLifecycle()
    val librarySort by viewModel.librarySort.collectAsStateWithLifecycle()
    val libraryFilter by viewModel.libraryFilterQuery.collectAsStateWithLifecycle()
    val smartEpisodeFilter by viewModel.smartEpisodeFilter.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val currentEpisodeBookmarks by viewModel.currentEpisodeBookmarks.collectAsStateWithLifecycle()
    val storageSummary by viewModel.storageSummary.collectAsStateWithLifecycle()
    val listeningInsights by viewModel.listeningInsights.collectAsStateWithLifecycle()
    val statsDashboard by viewModel.statsDashboard.collectAsStateWithLifecycle()
    val selectedPodcastSettings by viewModel.selectedPodcastSettings.collectAsStateWithLifecycle()
    val currentShowSettings by viewModel.currentShowSettings.collectAsStateWithLifecycle()
    val isRefreshingHome by viewModel.isRefreshingHome.collectAsStateWithLifecycle()
    val isRefreshingExplore by viewModel.isRefreshingExplore.collectAsStateWithLifecycle()
    val isSyncingNow by viewModel.isSyncingNow.collectAsStateWithLifecycle()

    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val remoteSearch by viewModel.remoteSearchState.collectAsStateWithLifecycle()
    val localSearch by viewModel.localSearchEpisodes.collectAsStateWithLifecycle()
    val transcriptSearchHits by viewModel.transcriptSearchHits.collectAsStateWithLifecycle()
    val bookmarkSearchResults by viewModel.bookmarkSearchResults.collectAsStateWithLifecycle()
    val playbackPresets by viewModel.playbackPresets.collectAsStateWithLifecycle()
    val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()

    val transcriptState by viewModel.transcriptState.collectAsStateWithLifecycle()
    val chapters by viewModel.chaptersState.collectAsStateWithLifecycle()
    val audioDevices by viewModel.audioDevices.collectAsStateWithLifecycle()
    val volumeFraction by viewModel.volumeFraction.collectAsStateWithLifecycle()
    val activeDeviceName by viewModel.activeDeviceName.collectAsStateWithLifecycle()
    val downloadProgress by viewModel.downloadProgress.collectAsStateWithLifecycle()
    val toast by viewModel.toastMessage.collectAsStateWithLifecycle()

    val haptics = LocalHapticFeedback.current
    val baseContext = LocalContext.current
    val palette = LocalIcastsColors.current
    val activeLocale = remember(settings.appLanguage, baseContext.resources.configuration) {
        when (settings.appLanguage) {
            AppLanguage.ARABIC -> Locale("ar")
            AppLanguage.ENGLISH -> Locale.ENGLISH
            AppLanguage.SYSTEM -> baseContext.resources.configuration.locales[0] ?: Locale.getDefault()
        }
    }
    val localizedContext = remember(baseContext, settings.appLanguage, activeLocale) {
        if (settings.appLanguage == AppLanguage.SYSTEM) {
            baseContext
        } else {
            val config = Configuration(baseContext.resources.configuration)
            config.setLocale(activeLocale)
            config.setLayoutDirection(activeLocale)
            baseContext.createConfigurationContext(config)
        }
    }
    val layoutDirection = if (activeLocale.language == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr

    // Modal sheet states
    var episodeOptionsTarget by remember { mutableStateOf<EpisodeEntity?>(null) }
    var bookmarkSheetTarget by remember { mutableStateOf<Pair<EpisodeEntity, Long>?>(null) }
    var pendingBookmarkInitialNote by remember { mutableStateOf("") }
    var showPodcastSettingsSheet by remember { mutableStateOf(false) }
    var showAudioOutputSheet by remember { mutableStateOf(false) }
    var showSpeedSheet by remember { mutableStateOf(false) }
    var showSleepTimerSheet by remember { mutableStateOf(false) }
    var showChaptersSheet by remember { mutableStateOf(false) }
    var showAddRssSheet by remember { mutableStateOf(false) }
    var showInsightsSheet by remember { mutableStateOf(false) }
    var showProfileMenu by remember { mutableStateOf(false) }
    var isFullscreenVideoOpen by remember { mutableStateOf(false) }
    var contextMenuTarget by remember { mutableStateOf<ContextMenuTarget?>(null) }
    var quoteCardTarget by remember { mutableStateOf<QuoteCardData?>(null) }
    val playerExpandAnim = remember { Animatable(if (isFullPlayerOpen) 1f else 0f) }
    var isDraggingPlayerSheet by remember { mutableStateOf(false) }
    var rootBoundsInWindow by remember { mutableStateOf<Rect?>(null) }
    var miniArtworkBoundsInWindow by remember { mutableStateOf<Rect?>(null) }
    var fullArtworkBoundsInWindow by remember { mutableStateOf<Rect?>(null) }
    var canMorphFullArtwork by remember { mutableStateOf(true) }
    var showTransitionSourceBounds by remember { mutableStateOf<Rect?>(null) }
    var showTransitionPodcast by remember { mutableStateOf<com.example.data.model.PodcastEntity?>(null) }
    var showTargetHeroBounds by remember { mutableStateOf<Rect?>(null) }
    val showCoverAnim = remember { Animatable(0f) }
    LaunchedEffect(isFullPlayerOpen, settings.reduceMotion) {
        if (!isDraggingPlayerSheet) {
            val target = if (isFullPlayerOpen) 1f else 0f
            if (settings.reduceMotion) {
                playerExpandAnim.snapTo(target)
            } else {
                playerExpandAnim.animateTo(target, IcastsMotion.iosCoverMorphSpring())
            }
        }
    }
    LaunchedEffect(podcastDetail?.podcast?.feedUrl, settings.reduceMotion) {
        val activeFeed = podcastDetail?.podcast?.feedUrl
        if (activeFeed != null && showTransitionSourceBounds != null && showTransitionPodcast?.feedUrl == activeFeed) {
            if (settings.reduceMotion) {
                showCoverAnim.snapTo(1f)
                showTransitionSourceBounds = null
                showTransitionPodcast = null
            } else {
                showCoverAnim.snapTo(0f)
                showCoverAnim.animateTo(1f, IcastsMotion.iosCoverMorphSpring())
                showTransitionSourceBounds = null
                showTransitionPodcast = null
            }
        } else if (activeFeed == null) {
            showTransitionSourceBounds = null
            showTransitionPodcast = null
            showTargetHeroBounds = null
            showCoverAnim.snapTo(0f)
        }
    }
    var lastPodcastDetail by remember { mutableStateOf<PodcastDetailState?>(null) }
    LaunchedEffect(podcastDetail) {
        if (podcastDetail != null) lastPodcastDetail = podcastDetail
    }
    var lastEpisodeDetail by remember { mutableStateOf<EpisodeEntity?>(null) }
    LaunchedEffect(selectedEpisodeDetail) {
        if (selectedEpisodeDetail != null) lastEpisodeDetail = selectedEpisodeDetail
    }
    val collapseFraction = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val collapseRangePx = remember(density) { with(density) { 180.dp.toPx() } }
    val openPodcastWithBounds: (com.example.data.model.PodcastEntity, Rect?) -> Unit = { podcast, bounds ->
        if (bounds != null && !settings.reduceMotion) {
            showTransitionSourceBounds = bounds
            showTransitionPodcast = podcast
            showTargetHeroBounds = null
            scope.launch { showCoverAnim.snapTo(0f) }
        } else {
            showTransitionSourceBounds = null
            showTransitionPodcast = null
        }
        viewModel.openPodcast(podcast)
    }

    val currentMainRoute: IcastsMainRoute = when {
        isAppearanceOpen -> IcastsMainRoute.Appearance
        selectedEpisodeDetail != null -> IcastsMainRoute.EpisodeDetail(selectedEpisodeDetail!!.id)
        isSettingsOpen -> IcastsMainRoute.Settings
        isStationsOpen -> IcastsMainRoute.Stations
        isStatsOpen -> IcastsMainRoute.Stats
        podcastDetail != null -> IcastsMainRoute.Detail(podcastDetail!!.podcast.feedUrl)
        else -> IcastsMainRoute.Tab(selectedTab)
    }

    LaunchedEffect(selectedTab, isSettingsOpen, isAppearanceOpen, podcastDetail, selectedEpisodeDetail, isStationsOpen, isStatsOpen) {
        collapseFraction.animateTo(0f, IcastsMotion.iosMorphSpring())
    }

    val scrollCollapseConnection = remember(collapseRangePx, settings.reduceMotion) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                val dy = consumed.y
                if (kotlin.math.abs(dy) > 0.25f) {
                    val next = clampCollapseFraction(
                        current = collapseFraction.value,
                        consumedDeltaY = dy,
                        collapseRangePx = collapseRangePx,
                    )
                    scope.launch { collapseFraction.snapTo(next) }
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                val target = settleCollapseTarget(
                    currentFraction = collapseFraction.value,
                    velocityY = available.y,
                )
                if (settings.reduceMotion) {
                    collapseFraction.snapTo(target)
                } else {
                    collapseFraction.animateTo(target, IcastsMotion.iosMorphSpring())
                }
                return Velocity.Zero
            }
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toast) {
        toast?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeToast()
        }
    }
    LaunchedEffect(playerState.errorMessage) {
        playerState.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.playerController.clearError()
        }
    }

    // Core Kyant0 Backdrop layers: strictly scoped per surface context (no cross-screen blur bleed)
    val mainBackdrop = rememberIcastsBackdrop()
    val fullPlayerBackdrop = rememberIcastsBackdrop()
    val activeOverlayBackdrop = if (
        playerState.currentEpisode != null &&
        (playerExpandAnim.value > 0.5f || (isFullPlayerOpen && playerExpandAnim.value > 0.35f))
    ) {
        fullPlayerBackdrop
    } else {
        mainBackdrop
    }
    val hasMiniPlayer = playerState.currentEpisode != null
    val isDockedNav = settings.navBarStyle == NavBarStyle.DOCKED_GLASS
    val appAccent = palette.accent
    val appNavPillTint = palette.accent.copy(alpha = if (palette.isLight) 0.16f else 0.24f)
    val dynamicAccent = remember(artworkColors, hasMiniPlayer, settings.dynamicArtworkColors) {
        artworkColors.readableAccent(hasActiveEpisode = hasMiniPlayer, enabled = settings.dynamicArtworkColors)
    }
    val bottomPadding = when {
        hasMiniPlayer && isDockedNav -> 178.dp
        hasMiniPlayer -> 186.dp
        isDockedNav -> 108.dp
        else -> 116.dp
    }

    // IMPORTANT: Keep LocalBackdrop null inside the captured content layer so child composables
    // never sample mainBackdrop while mainBackdrop is recording itself (prevents HWUI cycle crashes).
    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedContext.resources.configuration,
        LocalLayoutDirection provides layoutDirection,
        LocalAppearanceSettings provides settings,
        LocalBackdrop provides null,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.void),
        ) {
            val isExpanded = maxWidth >= 840.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (isExpanded) {
                    NavigationRail(
                        containerColor = palette.surface,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = tab == selectedTab
                            val iconRes = when (tab) {
                                AppTab.HOME -> if (selected) R.drawable.ic_sf_house_fill else R.drawable.ic_sf_house
                                AppTab.EXPLORE -> if (selected) R.drawable.ic_sf_square_grid_fill else R.drawable.ic_sf_square_grid
                                AppTab.LIBRARY -> if (selected) R.drawable.ic_sf_podcasts_stack_fill else R.drawable.ic_sf_podcasts_stack
                                AppTab.SEARCH -> R.drawable.ic_sf_magnifyingglass
                            }
                            val tabLabel = stringResource(
                                when (tab) {
                                    AppTab.HOME -> R.string.nav_home
                                    AppTab.EXPLORE -> R.string.nav_explore
                                    AppTab.LIBRARY -> R.string.nav_library
                                    AppTab.SEARCH -> R.string.nav_search
                                }
                            )
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    viewModel.closeSettings()
                                    viewModel.closeEpisodeDetail()
                                    viewModel.closeStations()
                                    viewModel.closeStats()
                                    viewModel.closePodcastDetail()
                                    viewModel.selectTab(tab)
                                },
                                icon = { Icon(painter = painterResource(iconRes), contentDescription = tabLabel, modifier = Modifier.size(22.dp)) },
                                label = { Text(tabLabel) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = appAccent,
                                    selectedTextColor = palette.textPrimary,
                                    indicatorColor = appNavPillTint,
                                    unselectedIconColor = palette.textSecondary,
                                    unselectedTextColor = palette.textSecondary,
                                ),
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .onGloballyPositioned { coords ->
                            rootBoundsInWindow = coords.boundsInWindow()
                        },
                ) {
                    // 1. Captured Content Layer (everything rendered here is blurred/refracted by Kyant0!)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .nestedScroll(scrollCollapseConnection)
                            .captureIcastsBackdrop(mainBackdrop),
                    ) {
                        AnimatedContent(
                            targetState = currentMainRoute,
                            transitionSpec = {
                                if (settings.reduceMotion) {
                                    fadeIn(tween(1)) togetherWith fadeOut(tween(1))
                                } else {
                                    val isRtl = layoutDirection == LayoutDirection.Rtl
                                    val initialTab = (initialState as? IcastsMainRoute.Tab)?.tab
                                    val targetTab = (targetState as? IcastsMainRoute.Tab)?.tab
                                    when {
                                        targetState.depth > initialState.depth -> {
                                            (slideInHorizontally(IcastsMotion.iosIntOffsetSpring()) { it / 4 } +
                                                fadeIn(IcastsMotion.iosOverlaySpring())) togetherWith
                                                (slideOutHorizontally(IcastsMotion.iosIntOffsetSpring()) { -it / 10 } +
                                                    fadeOut(IcastsMotion.iosInteractiveSpring()))
                                        }
                                        targetState.depth < initialState.depth -> {
                                            (slideInHorizontally(IcastsMotion.iosIntOffsetSpring()) { -it / 10 } +
                                                fadeIn(IcastsMotion.iosOverlaySpring())) togetherWith
                                                (slideOutHorizontally(IcastsMotion.iosIntOffsetSpring()) { it / 3 } +
                                                    fadeOut(IcastsMotion.iosInteractiveSpring()))
                                        }
                                        initialTab != null && targetTab != null && initialTab != targetTab -> {
                                            val forward = targetTab.ordinal > initialTab.ordinal
                                            val dir = if (isRtl) { if (forward) -1 else 1 } else { if (forward) 1 else -1 }
                                            (slideInHorizontally(IcastsMotion.iosIntOffsetSpring()) { dir * (it / 8) } +
                                                fadeIn(tween(220))) togetherWith
                                                (slideOutHorizontally(IcastsMotion.iosIntOffsetSpring()) { -dir * (it / 10) } +
                                                    fadeOut(tween(180)))
                                        }
                                        else -> {
                                            (fadeIn(IcastsMotion.iosInteractiveSpring()) +
                                                scaleIn(IcastsMotion.iosInteractiveSpring(), initialScale = 0.97f)) togetherWith
                                                (fadeOut(IcastsMotion.iosInteractiveSpring()) +
                                                    scaleOut(IcastsMotion.iosInteractiveSpring(), targetScale = 0.985f))
                                        }
                                    }
                                }
                            },
                            label = "icasts_main_route_transition",
                        ) { route ->
                            when (route) {
                                is IcastsMainRoute.Appearance -> AppearanceSettingsScreen(
                                    settings = settings,
                                    artworkColors = artworkColors,
                                    dynamicAccent = appAccent,
                                    bottomContentPadding = bottomPadding,
                                    onBack = viewModel::closeAppearanceSettings,
                                    onFullPlayerStyle = viewModel::setFullPlayerStyle,
                                    onMiniPlayerStyle = viewModel::setMiniPlayerStyle,
                                    onNavBarStyle = viewModel::setNavBarStyle,
                                    onBlurIntensity = viewModel::setBlurIntensity,
                                    onRefractionStrength = viewModel::setRefractionStrength,
                                    onGlassTransparency = viewModel::setGlassTransparency,
                                    onGlassTint = viewModel::setGlassTint,
                                    onHighlightIntensity = viewModel::setHighlightIntensity,
                                    onDynamicArtworkColors = viewModel::setDynamicArtworkColors,
                                    onGradientAnimation = viewModel::setGradientAnimation,
                                    onGlassQuality = viewModel::setGlassQuality,
                                    onReduceMotion = viewModel::setReduceMotion,
                                    onBatterySaver = viewModel::setBatterySaver,
                                    onApplyGlassPreset = viewModel::applyGlassPreset,
                                    onResetDefaults = viewModel::resetAppearanceDefaults,
                                )
                                is IcastsMainRoute.EpisodeDetail -> {
                                    val epToRender = selectedEpisodeDetail ?: lastEpisodeDetail
                                    if (epToRender != null) {
                                        val isCurrent = playerState.currentEpisode?.id == epToRender.id
                                        EpisodeDetailScreen(
                                            episode = epToRender,
                                            isCurrentEpisode = isCurrent,
                                            isPlaying = isCurrent && playerState.isPlaying,
                                            currentPositionMs = if (isCurrent) playerState.positionMs else epToRender.positionMs,
                                            chapters = if (isCurrent) chapters else episodeDetailChapters,
                                            transcriptPreview = if (isCurrent) {
                                                (transcriptState as? com.example.data.model.UiState.Success)?.data.orEmpty()
                                            } else {
                                                episodeDetailTranscript
                                            },
                                            downloadProgress = downloadProgress[epToRender.id],
                                            accent = appAccent,
                                            bottomContentPadding = bottomPadding,
                                            onBack = viewModel::closeEpisodeDetail,
                                            onGoToShow = {
                                                viewModel.closeEpisodeDetail()
                                                viewModel.openPodcastByFeedUrl(
                                                    epToRender.podcastFeedUrl,
                                                    epToRender.podcastTitle,
                                                    epToRender.artworkUrl,
                                                )
                                            },
                                            onPlayOrToggle = {
                                                if (isCurrent) viewModel.togglePlayPause()
                                                else viewModel.playEpisode(epToRender)
                                            },
                                            onSeekToTimestamp = { posMs ->
                                                viewModel.seekEpisodeToTimestamp(epToRender, posMs)
                                            },
                                            onOpenTranscript = {
                                                if (!isCurrent) viewModel.playEpisode(epToRender)
                                                viewModel.closeEpisodeDetail()
                                                viewModel.openFullPlayer()
                                            },
                                            onDownloadOrDelete = {
                                                if (epToRender.localFilePath != null) viewModel.deleteDownload(epToRender)
                                                else viewModel.downloadEpisode(epToRender)
                                            },
                                            onToggleFavourite = { viewModel.toggleFavourite(epToRender) },
                                            onAddToQueue = { viewModel.addToQueue(epToRender, playNext = false) },
                                        )
                                    }
                                }
                                is IcastsMainRoute.Settings -> SettingsScreen(
                                    settings = settings,
                                    bottomContentPadding = bottomPadding,
                                    onBack = viewModel::closeSettings,
                                    onOpenAppearance = viewModel::openAppearanceSettings,
                                    onSelectNavBarStyle = viewModel::setNavBarStyle,
                                    onSelectThemeMode = viewModel::setThemeMode,
                                    onSelectAppLanguage = viewModel::setAppLanguage,
                                    onToggleReduceMotion = viewModel::setReduceMotion,
                                    onToggleBatterySaver = viewModel::setBatterySaver,
                                    onToggleSkipSilence = viewModel::setSkipSilence,
                                    onToggleSmartRewind = viewModel::setSmartRewindEnabled,
                                    onToggleAutoPlayNext = viewModel::setAutoPlayNext,
                                    onToggleAutoRemovePlayedFromQueue = viewModel::setAutoRemovePlayedFromQueue,
                                    onToggleOnDeviceTranscription = viewModel::setOnDeviceTranscriptionEnabled,
                                    onToggleAudioCrossfade = viewModel::setAudioCrossfadeEnabled,
                                    onSelectAudioCrossfadeSeconds = viewModel::setAudioCrossfadeSeconds,
                                    onSelectSkipBackSeconds = viewModel::setSkipBackSeconds,
                                    onSelectSkipForwardSeconds = viewModel::setSkipForwardSeconds,
                                    onToggleAutoRefresh = viewModel::setAutoRefresh,
                                    onToggleBackgroundSync = viewModel::setBackgroundSyncEnabled,
                                    onSelectSyncIntervalHours = viewModel::setSyncIntervalHours,
                                    onToggleAutoDownloadWifiOnly = viewModel::setAutoDownloadWifiOnly,
                                    onToggleAutoCleanPlayed = viewModel::setAutoCleanPlayedDownloads,
                                    onToggleNewEpisodeNotifications = viewModel::setNewEpisodeNotificationsEnabled,
                                    onOpenStats = {
                                        viewModel.closeSettings()
                                        viewModel.openStats()
                                    },
                                    onClearStatsAndHistory = viewModel::clearListeningStatsAndHistory,
                                    onImportOpmlXml = viewModel::importOpmlXml,
                                    onBuildOpmlXml = viewModel::buildOpmlXml,
                                    onSyncNow = viewModel::triggerManualSync,
                                    isSyncingNow = isSyncingNow,
                                    dynamicAccent = appAccent,
                                    onAddRssClick = { showAddRssSheet = true },
                                )
                                is IcastsMainRoute.Stations -> StationsScreen(
                                    customStations = customStations,
                                    allEpisodes = allLibraryEpisodes,
                                    subscribedShows = subscriptions,
                                    accent = appAccent,
                                    bottomContentPadding = bottomPadding,
                                    currentEpisodeId = playerState.currentEpisode?.id,
                                    onBack = viewModel::closeStations,
                                    onSaveStation = viewModel::saveStation,
                                    onDeleteStation = viewModel::deleteStation,
                                    onPlayStation = viewModel::playAll,
                                    onPlayEpisode = viewModel::playEpisode,
                                    onOpenEpisodeDetail = viewModel::openEpisodeDetail,
                                    onEpisodeMore = { episodeOptionsTarget = it },
                                    onEpisodeContextMenu = { ep, bounds ->
                                        contextMenuTarget = ContextMenuTarget.Episode(
                                            episode = ep,
                                            originBounds = bounds,
                                            style = inferContextMenuStyle(bounds, ContextMenuStyle.COMPACT_ROW),
                                        )
                                    },
                                )
                                is IcastsMainRoute.Stats -> StatsScreen(
                                    stats = statsDashboard,
                                    accent = appAccent,
                                    bottomContentPadding = bottomPadding,
                                    onBack = viewModel::closeStats,
                                    onExploreClick = {
                                        viewModel.closeStats()
                                        viewModel.selectTab(AppTab.EXPLORE)
                                    },
                                    onClearStats = viewModel::clearListeningStatsAndHistory,
                                )
                                is IcastsMainRoute.Detail -> {
                                    val detailToRender = podcastDetail ?: lastPodcastDetail
                                    if (detailToRender != null) {
                                        val isShowMorphingHere = !settings.reduceMotion &&
                                            showTransitionSourceBounds != null &&
                                            showTransitionPodcast?.feedUrl == detailToRender.podcast.feedUrl &&
                                            showCoverAnim.value < 0.998f
                                        PodcastDetailScreen(
                                            state = detailToRender,
                                            showSettings = selectedPodcastSettings,
                                            bottomContentPadding = bottomPadding,
                                            currentEpisodeId = playerState.currentEpisode?.id,
                                            onBack = viewModel::closePodcastDetail,
                                            onToggleSubscribe = viewModel::toggleSubscribe,
                                            onToggleShowNotifications = viewModel::toggleShowNotifications,
                                            onOpenShowSettings = { showPodcastSettingsSheet = true },
                                            onPlayEpisode = viewModel::playEpisode,
                                            onOpenEpisodeDetail = viewModel::openEpisodeDetail,
                                            onEpisodeMore = { episodeOptionsTarget = it },
                                            onEpisodeContextMenu = { ep, bounds ->
                                                contextMenuTarget = ContextMenuTarget.Episode(
                                                    episode = ep,
                                                    originBounds = bounds,
                                                    style = inferContextMenuStyle(bounds, ContextMenuStyle.COMPACT_ROW),
                                                )
                                            },
                                            onPodcastArtworkClick = { show, bounds ->
                                                contextMenuTarget = ContextMenuTarget.Podcast(
                                                    podcast = show,
                                                    originBounds = bounds,
                                                    style = ContextMenuStyle.FEATURED_CARD,
                                                )
                                            },
                                            onPlayNext = { ep -> viewModel.addToQueue(ep, playNext = true) },
                                            onTogglePlayed = viewModel::togglePlayed,
                                            onToggleFavourite = viewModel::toggleFavourite,
                                            hideHeroArtworkForTransition = isShowMorphingHere,
                                            onHeroArtworkBoundsChanged = { bounds ->
                                                showTargetHeroBounds = bounds
                                            },
                                        )
                                    }
                                }
                                is IcastsMainRoute.Tab -> when (route.tab) {
                                    AppTab.HOME -> HomeScreen(
                                        categories = viewModel.categories,
                                        selectedCategory = homeCategory,
                                        featuredPodcastsState = featuredState,
                                        recommendedEpisodes = recommendedEpisodes,
                                        continueListening = continueListening,
                                        subscribedEpisodes = subscribedEpisodes,
                                        dynamicAccent = appAccent,
                                        isRefreshing = isRefreshingHome,
                                        onRefresh = viewModel::refreshHome,
                                        bottomContentPadding = bottomPadding,
                                        onSelectCategory = viewModel::selectHomeCategory,
                                        onOpenPodcast = viewModel::openPodcast,
                                        onPlayEpisode = viewModel::playEpisode,
                                        onEpisodeMore = { episodeOptionsTarget = it },
                                        onEpisodeContextMenu = { ep, bounds ->
                                            contextMenuTarget = ContextMenuTarget.Episode(
                                                episode = ep,
                                                originBounds = bounds,
                                                style = inferContextMenuStyle(bounds, ContextMenuStyle.COMPACT_ROW),
                                            )
                                        },
                                        onPodcastContextMenu = { show, bounds ->
                                            contextMenuTarget = ContextMenuTarget.Podcast(
                                                podcast = show,
                                                originBounds = bounds,
                                                style = inferContextMenuStyle(bounds, ContextMenuStyle.FEATURED_CARD),
                                            )
                                        },
                                        onPlayNext = { ep -> viewModel.addToQueue(ep, playNext = true) },
                                        onTogglePlayed = viewModel::togglePlayed,
                                        onToggleFavourite = viewModel::toggleFavourite,
                                        onPlayAll = viewModel::playAll,
                                        onToggleProfileMenu = { showProfileMenu = !showProfileMenu },
                                        onOpenHistory = {
                                            viewModel.selectLibrarySection(LibrarySection.HISTORY)
                                            viewModel.selectTab(AppTab.LIBRARY)
                                        },
                                        onOpenInsights = { viewModel.openStats() },
                                        onRetry = { viewModel.loadHomeAndExploreCharts(null) },
                                        currentEpisodeId = playerState.currentEpisode?.id,
                                        onOpenPodcastWithBounds = openPodcastWithBounds,
                                    )
                                    AppTab.EXPLORE -> ExploreScreen(
                                        categories = viewModel.categories,
                                        selectedCategory = exploreCategory,
                                        podcastsState = exploreState,
                                        isRefreshing = isRefreshingExplore,
                                        onRefresh = viewModel::refreshExplore,
                                        bottomContentPadding = bottomPadding,
                                        onSelectCategory = viewModel::selectExploreCategory,
                                        onOpenPodcast = viewModel::openPodcast,
                                        onPodcastContextMenu = { show, bounds ->
                                            contextMenuTarget = ContextMenuTarget.Podcast(
                                                podcast = show,
                                                originBounds = bounds,
                                                style = inferContextMenuStyle(bounds, ContextMenuStyle.FEATURED_CARD),
                                            )
                                        },
                                        onOpenSearch = { viewModel.selectTab(AppTab.SEARCH) },
                                        onOpenSettings = viewModel::openSettings,
                                        dynamicAccent = appAccent,
                                        onOpenPodcastWithBounds = openPodcastWithBounds,
                                    )
                                    AppTab.LIBRARY -> LibraryScreen(
                                        section = librarySection,
                                        smartFilter = smartEpisodeFilter,
                                        sortOption = librarySort,
                                        filterQuery = libraryFilter,
                                        subscriptions = subscriptions,
                                        episodes = subscribedEpisodes,
                                        bookmarks = bookmarks,
                                        downloads = downloads,
                                        history = history,
                                        favourites = favourites,
                                        storageSummary = storageSummary,
                                        listeningInsights = listeningInsights,
                                        stationsCount = 4 + customStations.size,
                                        customStations = customStations,
                                        bottomContentPadding = bottomPadding,
                                        onSelectSection = viewModel::selectLibrarySection,
                                        onSelectSmartFilter = viewModel::selectSmartEpisodeFilter,
                                        onSelectSort = viewModel::selectLibrarySort,
                                        onFilterChange = viewModel::updateLibraryFilter,
                                        onOpenPodcast = viewModel::openPodcast,
                                        onPodcastContextMenu = { show, bounds ->
                                            contextMenuTarget = ContextMenuTarget.Podcast(
                                                podcast = show,
                                                originBounds = bounds,
                                                style = inferContextMenuStyle(bounds, ContextMenuStyle.FEATURED_CARD),
                                            )
                                        },
                                        onPlayEpisode = viewModel::playEpisode,
                                        onOpenEpisodeDetail = viewModel::openEpisodeDetail,
                                        onOpenStations = viewModel::openStations,
                                        onOpenStats = viewModel::openStats,
                                        onEpisodeMore = { episodeOptionsTarget = it },
                                        onEpisodeContextMenu = { ep, bounds ->
                                            contextMenuTarget = ContextMenuTarget.Episode(
                                                episode = ep,
                                                originBounds = bounds,
                                                style = inferContextMenuStyle(bounds, ContextMenuStyle.COMPACT_ROW),
                                            )
                                        },
                                        onPlayNext = { ep -> viewModel.addToQueue(ep, playNext = true) },
                                        onTogglePlayed = viewModel::togglePlayed,
                                        onToggleFavourite = viewModel::toggleFavourite,
                                        onJumpToBookmark = viewModel::jumpToBookmark,
                                        onDeleteBookmark = viewModel::deleteBookmark,
                                        onCleanPlayedDownloads = viewModel::cleanPlayedDownloads,
                                        onBatchMarkPlayed = viewModel::batchMarkPlayed,
                                        onBatchAddToQueue = viewModel::batchAddToQueue,
                                        onBatchAddToStation = viewModel::batchAddToStation,
                                        onBatchDeleteDownloads = viewModel::batchDeleteDownloads,
                                        onAddRssClick = { showAddRssSheet = true },
                                        onExploreClick = { viewModel.selectTab(AppTab.EXPLORE) },
                                        dynamicAccent = appAccent,
                                        currentEpisodeId = playerState.currentEpisode?.id,
                                        onOpenPodcastWithBounds = openPodcastWithBounds,
                                    )
                                    AppTab.SEARCH -> SearchScreen(
                                        query = searchQuery,
                                        categories = viewModel.categories,
                                        remoteState = remoteSearch,
                                        localEpisodes = localSearch,
                                        transcriptHits = transcriptSearchHits,
                                        matchingBookmarks = bookmarkSearchResults,
                                        searchHistory = searchHistory,
                                        bottomContentPadding = bottomPadding,
                                        onQueryChange = viewModel::updateSearchQuery,
                                        onSubmit = viewModel::submitSearch,
                                        onClearSearch = viewModel::clearSearch,
                                        onDeleteHistoryItem = viewModel::deleteSearchHistoryItem,
                                        onClearHistory = viewModel::clearSearchHistory,
                                        onOpenPodcast = viewModel::openPodcast,
                                        onPodcastContextMenu = { show, bounds ->
                                            contextMenuTarget = ContextMenuTarget.Podcast(
                                                podcast = show,
                                                originBounds = bounds,
                                                style = inferContextMenuStyle(bounds, ContextMenuStyle.FEATURED_CARD),
                                            )
                                        },
                                        onPlayEpisode = viewModel::playEpisode,
                                        onOpenTranscriptHit = viewModel::jumpToTranscriptHit,
                                        onOpenBookmark = viewModel::jumpToBookmark,
                                        onEpisodeMore = { episodeOptionsTarget = it },
                                        onEpisodeContextMenu = { ep, bounds ->
                                            contextMenuTarget = ContextMenuTarget.Episode(
                                                episode = ep,
                                                originBounds = bounds,
                                                style = inferContextMenuStyle(bounds, ContextMenuStyle.COMPACT_ROW),
                                            )
                                        },
                                        onPlayNext = { ep -> viewModel.addToQueue(ep, playNext = true) },
                                        onTogglePlayed = viewModel::togglePlayed,
                                        onToggleFavourite = viewModel::toggleFavourite,
                                        onAddRssClick = { showAddRssSheet = true },
                                        dynamicAccent = appAccent,
                                        currentEpisodeId = playerState.currentEpisode?.id,
                                        onOpenPodcastWithBounds = openPodcastWithBounds,
                                    )
                                }
                            }
                        }
                    }

                    val pExpand = playerExpandAnim.value.coerceIn(0f, 1f)
                    val isHeroCoverActive = !settings.reduceMotion &&
                        playerState.currentEpisode != null &&
                        canMorphFullArtwork &&
                        pExpand > 0.002f && pExpand < 0.998f &&
                        rootBoundsInWindow != null &&
                        miniArtworkBoundsInWindow != null

                    // 1.5. Interactive backdrop scrim while opening or dragging FullPlayerSheet
                    if (pExpand > 0.004f && pExpand < 0.998f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Color.Black.copy(
                                        alpha = (pExpand * 0.56f).coerceIn(0f, 0.56f)
                                    )
                                )
                        )
                    }

                    // 2. Bottom Chrome Layer — continuous scroll-linked morph using ONE unified MiniPlayerBar
                    val chromeAlpha = (1f - pExpand * 2.4f).coerceIn(0f, 1f)
                    if (chromeAlpha > 0.01f) {
                        val cf = if (isExpanded) 0f else collapseFraction.value.coerceIn(0f, 1f)
                        val navBarAlpha = (1f - cf * 1.65f).coerceIn(0f, 1f)
                        val collapsedCirclesAlpha = ((cf - 0.18f) / 0.67f).coerceIn(0f, 1f)
                        val collapsedCircleScale = 0.78f + collapsedCirclesAlpha * 0.22f
                        val miniHorizontalPadding = if (isExpanded) 14.dp else lerp(14.dp, 78.dp, cf)
                        val miniBottomPadding = if (isExpanded) {
                            14.dp
                        } else {
                            lerp(if (isDockedNav) 84.dp else 82.dp, 10.dp, cf)
                        }

                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .graphicsLayer {
                                    alpha = chromeAlpha
                                    translationY = pExpand * 28.dp.toPx()
                                },
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            if (!isExpanded && navBarAlpha > 0.01f) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .zIndex(if (cf < 0.5f) 2f else 1f)
                                        .then(
                                            if (isDockedNav) Modifier
                                            else Modifier
                                                .navigationBarsPadding()
                                                .padding(bottom = 10.dp)
                                        )
                                        .graphicsLayer {
                                            alpha = navBarAlpha
                                            translationY = cf * 32.dp.toPx()
                                            scaleX = 1f - (cf * 0.08f)
                                            scaleY = 1f - (cf * 0.08f)
                                        },
                                ) {
                                    LiquidBottomTabsBar(
                                        selectedTab = selectedTab,
                                        onTabSelected = { tab ->
                                            if (collapseFraction.value < 0.65f && pExpand < 0.2f) {
                                                IcastsHaptics.tick(haptics)
                                                viewModel.closeSettings()
                                                viewModel.closeEpisodeDetail()
                                                viewModel.closeStations()
                                                viewModel.closeStats()
                                                viewModel.closePodcastDetail()
                                                viewModel.selectTab(tab)
                                            }
                                        },
                                        backdrop = mainBackdrop,
                                        navBarStyle = settings.navBarStyle,
                                        dynamicAccent = appAccent,
                                        pillTint = appNavPillTint,
                                        modifier = if (isDockedNav) {
                                            Modifier.fillMaxWidth()
                                        } else {
                                            Modifier.padding(horizontal = 24.dp)
                                        },
                                    )
                                }
                            }

                            if (!isExpanded && collapsedCirclesAlpha > 0.01f) {
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .zIndex(if (cf >= 0.5f) 2f else 1f)
                                        .navigationBarsPadding()
                                        .padding(bottom = 10.dp, start = 16.dp, end = 16.dp)
                                        .height(54.dp)
                                        .testTag("compact_collapsed_chrome_row"),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    CollapsedNavCircleButton(
                                        selectedTab = selectedTab,
                                        backdrop = mainBackdrop,
                                        dynamicAccent = appAccent,
                                        onClick = {
                                            if (collapseFraction.value >= 0.35f) {
                                                IcastsHaptics.tick(haptics)
                                                scope.launch {
                                                    collapseFraction.animateTo(0f, IcastsMotion.iosMorphSpring())
                                                }
                                            }
                                        },
                                        modifier = Modifier.graphicsLayer {
                                            alpha = collapsedCirclesAlpha
                                            scaleX = collapsedCircleScale
                                            scaleY = collapsedCircleScale
                                            translationX = (1f - collapsedCirclesAlpha) * -18.dp.toPx()
                                        },
                                    )
                                    CollapsedSearchCircleButton(
                                        selectedTab = selectedTab,
                                        backdrop = mainBackdrop,
                                        dynamicAccent = appAccent,
                                        onClick = {
                                            if (collapseFraction.value >= 0.35f) {
                                                IcastsHaptics.tick(haptics)
                                                viewModel.closeSettings()
                                                viewModel.closePodcastDetail()
                                                viewModel.selectTab(AppTab.SEARCH)
                                                scope.launch {
                                                    collapseFraction.animateTo(0f, IcastsMotion.iosMorphSpring())
                                                }
                                            }
                                        },
                                        modifier = Modifier.graphicsLayer {
                                            alpha = collapsedCirclesAlpha
                                            scaleX = collapsedCircleScale
                                            scaleY = collapsedCircleScale
                                            translationX = (1f - collapsedCirclesAlpha) * 18.dp.toPx()
                                        },
                                    )
                                }
                            }

                            androidx.compose.animation.AnimatedVisibility(
                                visible = hasMiniPlayer,
                                enter = fadeIn() + slideInVertically(IcastsMotion.iosIntOffsetSpring()) { it / 2 },
                                exit = fadeOut(tween(180)) + slideOutVertically(IcastsMotion.iosIntOffsetSpring()) { it / 2 },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .zIndex(3f)
                                    .navigationBarsPadding()
                                    .padding(bottom = miniBottomPadding),
                            ) {
                                MiniPlayerBar(
                                    playerState = playerState,
                                    artworkColors = artworkColors,
                                    backdrop = mainBackdrop,
                                    collapseFraction = cf,
                                    hideArtworkForHeroMorph = isHeroCoverActive,
                                    onArtworkBoundsChanged = { bounds ->
                                        miniArtworkBoundsInWindow = bounds
                                    },
                                    onExpand = {
                                        if (pExpand < 0.25f) {
                                            isDraggingPlayerSheet = false
                                            viewModel.openFullPlayer()
                                        }
                                    },
                                    onTogglePlayPause = viewModel::togglePlayPause,
                                    onSkipNext = viewModel::skipNext,
                                    onSkipPrevious = viewModel::skipPrevious,
                                    onArtworkClick = playerState.currentEpisode?.let { ep ->
                                        { bounds ->
                                            if (pExpand < 0.2f) {
                                                contextMenuTarget = ContextMenuTarget.Episode(
                                                    episode = ep,
                                                    originBounds = bounds,
                                                    style = ContextMenuStyle.COMPACT_ROW,
                                                )
                                            }
                                        }
                                    },
                                    onExpandDragProgress = { progress ->
                                        isDraggingPlayerSheet = true
                                        scope.launch { playerExpandAnim.snapTo(progress) }
                                    },
                                    onExpandDragFinish = { shouldOpen ->
                                        isDraggingPlayerSheet = false
                                        if (shouldOpen) {
                                            viewModel.openFullPlayer()
                                        } else {
                                            scope.launch {
                                                if (settings.reduceMotion) playerExpandAnim.snapTo(0f)
                                                else playerExpandAnim.animateTo(0f, IcastsMotion.iosCoverMorphSpring())
                                            }
                                        }
                                    },
                                    modifier = Modifier.padding(horizontal = miniHorizontalPadding),
                                )
                            }
                        }
                    }

                    // Snackbar feedback anchored above floating nav chrome
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = if (hasMiniPlayer) 156.dp else 88.dp, start = 20.dp, end = 20.dp),
                    )

                    // 2.5. Floating Liquid Glass Profile Popover (sibling OUTSIDE captured layer for safe real blur)
                    if (showProfileMenu && !isFullPlayerOpen) {
                        HomeProfilePopover(
                            backdrop = mainBackdrop,
                            subtitle = if (listeningInsights.totalMinutesListened > 0L) {
                                "${listeningInsights.totalMinutesListened}m • ${listeningInsights.completedEpisodes} done"
                            } else {
                                stringResource(R.string.lib_section_subscriptions)
                            },
                            onDismiss = { showProfileMenu = false },
                            onOpenHistory = {
                                viewModel.selectLibrarySection(LibrarySection.HISTORY)
                                viewModel.selectTab(AppTab.LIBRARY)
                            },
                            onRefreshCharts = {
                                viewModel.loadHomeAndExploreCharts(null)
                            },
                            onOpenSettings = {
                                viewModel.openSettings()
                            },
                        )
                    }

                    // 3. Full Player Overlay Sheet (continuous expandProgress + live dismiss drag)
                    if (pExpand > 0.002f || isFullPlayerOpen) {
                        CompositionLocalProvider(LocalIcastsColors provides DarkIcastsColors) {
                            FullPlayerSheet(
                                playerState = playerState,
                                artworkColors = artworkColors,
                                queue = queue,
                                transcriptState = transcriptState,
                                chapters = chapters,
                                bookmarks = currentEpisodeBookmarks,
                                volumeFraction = volumeFraction,
                                activeDeviceName = activeDeviceName,
                                backdrop = mainBackdrop,
                                canvasBackdrop = fullPlayerBackdrop,
                                expandProgress = pExpand,
                                hideArtworkForHeroMorph = isHeroCoverActive,
                                onArtworkBoundsChanged = { bounds ->
                                    fullArtworkBoundsInWindow = bounds
                                },
                                onCanMorphArtworkChanged = { canMorph ->
                                    canMorphFullArtwork = canMorph
                                },
                                onDismissDragProgress = { dismissFrac ->
                                    isDraggingPlayerSheet = true
                                    scope.launch {
                                        playerExpandAnim.snapTo((1f - dismissFrac).coerceIn(0f, 1f))
                                    }
                                },
                                onDismissDragFinish = { shouldDismiss ->
                                    isDraggingPlayerSheet = false
                                    if (shouldDismiss) {
                                        viewModel.closeFullPlayer()
                                    } else {
                                        scope.launch {
                                            if (settings.reduceMotion) playerExpandAnim.snapTo(1f)
                                            else playerExpandAnim.animateTo(1f, IcastsMotion.iosCoverMorphSpring())
                                        }
                                    }
                                },
                                onDismiss = {
                                    isDraggingPlayerSheet = false
                                    viewModel.closeFullPlayer()
                                },
                                onTogglePlayPause = viewModel::togglePlayPause,
                                onSeek = viewModel::seekTo,
                                onSkipNext = viewModel::skipNext,
                                onSkipPrevious = viewModel::skipPrevious,
                                onSkipBack = viewModel::skipBack,
                                onSkipForward = viewModel::skipForward,
                                rememberSpeedForShow = currentShowSettings?.customSpeed != null,
                                onToggleFavourite = viewModel::toggleFavourite,
                                onToggleShuffle = viewModel::toggleShuffle,
                                onToggleRepeat = viewModel::toggleRepeat,
                                onVolumeChange = viewModel::setVolume,
                                onSelectQueueEpisode = { ep -> viewModel.playEpisode(ep, queue) },
                                onMoveQueueItem = viewModel::moveQueueItem,
                                onRemoveQueueItem = viewModel::removeFromQueue,
                                onRemoveMultipleQueueItems = viewModel::removeMultipleFromQueue,
                                onClearQueue = viewModel::clearQueue,
                                onOpenAudioOutput = {
                                    viewModel.refreshAudioDevices()
                                    showAudioOutputSheet = true
                                },
                                onOpenSpeed = { showSpeedSheet = true },
                                onOpenSleepTimer = { showSleepTimerSheet = true },
                                onOpenMoreOptions = { episodeOptionsTarget = it },
                                onOpenChapters = { showChaptersSheet = true },
                                activePlayer = activePlayer,
                                onSetVideoMode = viewModel::setVideoModeEnabled,
                                onExpandVideoFullscreen = { isFullscreenVideoOpen = true },
                                onToggleVoiceBoost = viewModel::toggleVoiceBoost,
                                onDownloadEpisode = viewModel::downloadEpisode,
                                onAddToQueue = viewModel::addToQueue,
                                onGoToShow = { ep ->
                                    viewModel.openPodcastByFeedUrl(ep.podcastFeedUrl, ep.podcastTitle, ep.artworkUrl)
                                },
                                onOpenCoverContextMenu = { ep, bounds ->
                                    contextMenuTarget = ContextMenuTarget.Episode(
                                        episode = ep,
                                        originBounds = bounds,
                                        style = ContextMenuStyle.FEATURED_CARD,
                                    )
                                },
                                dynamicAccent = dynamicAccent,
                                onSaveQuoteBookmark = { seg ->
                                    playerState.currentEpisode?.let { ep ->
                                        viewModel.addBookmark(ep, seg.startMs, seg.text)
                                    }
                                },
                                onBookmarkWithNote = { seg ->
                                    playerState.currentEpisode?.let { ep ->
                                        pendingBookmarkInitialNote = seg.text
                                        bookmarkSheetTarget = ep to seg.startMs
                                    }
                                },
                                onShareQuote = { seg ->
                                    playerState.currentEpisode?.let { ep ->
                                        quoteCardTarget = QuoteCardData(
                                            quoteText = seg.text,
                                            speaker = seg.speaker,
                                            timestampLabel = formatTimeMs(seg.startMs),
                                            episodeTitle = ep.title,
                                            podcastTitle = ep.podcastTitle,
                                            artworkUrl = ep.artworkUrl,
                                            primaryColor = artworkColors.primary,
                                            secondaryColor = artworkColors.secondary,
                                            accentColor = dynamicAccent,
                                        )
                                    }
                                },
                                onTranscriptGenerated = { segments ->
                                    playerState.currentEpisode?.let { ep ->
                                        viewModel.saveOnDeviceTranscript(ep, segments)
                                    }
                                },
                                onRetryTranscript = viewModel::reloadCurrentTranscript,
                                onTogglePlayed = viewModel::togglePlayed,
                                onOpenEpisodeDetail = { ep ->
                                    viewModel.closeFullPlayer()
                                    viewModel.openEpisodeDetail(ep)
                                },
                                onRemoveQueueItemWithUndo = { ep, idx ->
                                    viewModel.removeFromQueue(ep.id)
                                    scope.launch {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        val res = snackbarHostState.showSnackbar(
                                            message = localizedContext.getString(R.string.queue_removed_undo, ep.title),
                                            actionLabel = localizedContext.getString(R.string.action_undo),
                                            duration = SnackbarDuration.Short,
                                        )
                                        if (res == SnackbarResult.ActionPerformed) {
                                            viewModel.restoreQueueItemAt(ep, idx)
                                        }
                                    }
                                },
                                onShowMessage = { msg ->
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                },
                                onExtendSleepTimer = { viewModel.extendSleepTimer(5) },
                                onClearIntroTrimmedBadge = viewModel::clearIntroTrimmedBadge,
                            )
                        }
                    }

                    // 3.5. Continuous Hero Artwork Cover Overlay (morphs seamlessly between MiniPlayer and FullPlayer)
                    if (isHeroCoverActive) {
                        val rootRect = rootBoundsInWindow!!
                        val miniRectWin = miniArtworkBoundsInWindow!!
                        val miniLocal = Rect(
                            left = miniRectWin.left - rootRect.left,
                            top = miniRectWin.top - rootRect.top,
                            right = miniRectWin.right - rootRect.left,
                            bottom = miniRectWin.bottom - rootRect.top,
                        )
                        val fullWin = fullArtworkBoundsInWindow
                        val fullLocal = if (fullWin != null && !fullWin.isEmpty) {
                            Rect(
                                left = fullWin.left - rootRect.left,
                                top = fullWin.top - rootRect.top,
                                right = fullWin.right - rootRect.left,
                                bottom = fullWin.bottom - rootRect.top,
                            )
                        } else {
                            val artSizePx = minOf(
                                rootRect.width - with(density) { 56.dp.toPx() },
                                with(density) { 356.dp.toPx() },
                            )
                            val artLeft = (rootRect.width - artSizePx) * 0.5f
                            val artTop = with(density) { 104.dp.toPx() }
                            Rect(artLeft, artTop, artLeft + artSizePx, artTop + artSizePx)
                        }
                        val interpLeft = miniLocal.left + (fullLocal.left - miniLocal.left) * pExpand
                        val interpTop = miniLocal.top + (fullLocal.top - miniLocal.top) * pExpand
                        val interpWidthPx = miniLocal.width + (fullLocal.width - miniLocal.width) * pExpand
                        val interpHeightPx = miniLocal.height + (fullLocal.height - miniLocal.height) * pExpand
                        val interpWidthDp = with(density) { interpWidthPx.toDp() }
                        val interpHeightDp = with(density) { interpHeightPx.toDp() }
                        val interpCorner = lerp(11.dp, 20.dp, pExpand)
                        val interpShadow = lerp(4.dp, 24.dp, pExpand)
                        val ep = playerState.currentEpisode
                        if (ep != null && interpWidthPx > 1f && interpHeightPx > 1f) {
                            PodcastArtwork(
                                url = ep.artworkUrl,
                                contentDescription = null,
                                cornerRadius = interpCorner,
                                modifier = Modifier
                                    .zIndex(8f)
                                    .offset { IntOffset(interpLeft.roundToInt(), interpTop.roundToInt()) }
                                    .size(width = interpWidthDp, height = interpHeightDp)
                                    .shadow(
                                        elevation = interpShadow,
                                        shape = RoundedCornerShape(interpCorner),
                                        ambientColor = Color.Black.copy(alpha = 0.5f),
                                        spotColor = Color.Black.copy(alpha = 0.65f),
                                    )
                                    .border(0.5.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(interpCorner)),
                            )
                        }
                    }

                    // 1.25. Shared Show Cover Morph Overlay (card artwork -> PodcastDetail hero artwork)
                    val sAnim = showCoverAnim.value.coerceIn(0f, 1f)
                    val isShowCoverMorphActive = !settings.reduceMotion &&
                        podcastDetail != null &&
                        showTransitionSourceBounds != null &&
                        showTransitionPodcast?.feedUrl == podcastDetail?.podcast?.feedUrl &&
                        rootBoundsInWindow != null &&
                        sAnim < 0.998f
                    if (isShowCoverMorphActive) {
                        val rootRect = rootBoundsInWindow!!
                        val srcWin = showTransitionSourceBounds!!
                        val srcLocal = Rect(
                            left = srcWin.left - rootRect.left,
                            top = srcWin.top - rootRect.top,
                            right = srcWin.right - rootRect.left,
                            bottom = srcWin.bottom - rootRect.top,
                        )
                        val dstWin = showTargetHeroBounds
                        val dstLocal = if (dstWin != null && !dstWin.isEmpty) {
                            Rect(
                                left = dstWin.left - rootRect.left,
                                top = dstWin.top - rootRect.top,
                                right = dstWin.right - rootRect.left,
                                bottom = dstWin.bottom - rootRect.top,
                            )
                        } else {
                            val heroSizePx = with(density) { 212.dp.toPx() }
                            val heroLeft = (rootRect.width - heroSizePx) * 0.5f
                            val heroTop = with(density) { 104.dp.toPx() }
                            Rect(heroLeft, heroTop, heroLeft + heroSizePx, heroTop + heroSizePx)
                        }
                        val interpLeft = srcLocal.left + (dstLocal.left - srcLocal.left) * sAnim
                        val interpTop = srcLocal.top + (dstLocal.top - srcLocal.top) * sAnim
                        val interpWidthPx = srcLocal.width + (dstLocal.width - srcLocal.width) * sAnim
                        val interpHeightPx = srcLocal.height + (dstLocal.height - srcLocal.height) * sAnim
                        val interpCorner = lerp(14.dp, 22.dp, sAnim)
                        val interpShadow = lerp(6.dp, 20.dp, sAnim)
                        val show = showTransitionPodcast
                        if (show != null && interpWidthPx > 1f && interpHeightPx > 1f) {
                            PodcastArtwork(
                                url = show.artworkUrl,
                                contentDescription = null,
                                cornerRadius = interpCorner,
                                modifier = Modifier
                                    .zIndex(7f)
                                    .offset { IntOffset(interpLeft.roundToInt(), interpTop.roundToInt()) }
                                    .size(
                                        width = with(density) { interpWidthPx.toDp() },
                                        height = with(density) { interpHeightPx.toDp() },
                                    )
                                    .shadow(
                                        elevation = interpShadow,
                                        shape = RoundedCornerShape(interpCorner),
                                        ambientColor = Color.Black.copy(alpha = 0.45f),
                                        spotColor = Color.Black.copy(alpha = 0.55f),
                                    )
                                    .border(0.6.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(interpCorner)),
                            )
                        }
                    }

                    // 4. Card-Anchored Dark Apple Music Liquid Glass Context Menu Overlay (outside captured backdrop layer!)
                    contextMenuTarget?.let { target ->
                        val activeDownloadFrac = (target as? ContextMenuTarget.Episode)?.let { epTarget ->
                            downloadProgress[epTarget.episode.id]
                        }
                        IcastsContextMenuOverlay(
                            target = target,
                            backdrop = activeOverlayBackdrop,
                            dynamicAccent = dynamicAccent,
                            sleepTimerOption = playerState.sleepTimerOption,
                            sleepTimerRemainingSec = playerState.sleepTimerRemainingSec,
                            isSleepTimerFading = playerState.isSleepTimerFading,
                            downloadProgressFraction = activeDownloadFrac,
                            onDismiss = { contextMenuTarget = null },
                            onPlayNext = { ep -> viewModel.addToQueue(ep, playNext = true) },
                            onAddToQueue = { ep -> viewModel.addToQueue(ep, playNext = false) },
                            onGoToShow = { feedUrl, title, art ->
                                viewModel.openPodcastByFeedUrl(feedUrl, title, art)
                            },
                            onToggleFavourite = viewModel::toggleFavourite,
                            onTogglePlayed = viewModel::togglePlayed,
                            onDownload = viewModel::downloadEpisode,
                            onDeleteDownload = viewModel::deleteDownload,
                            onOpenSleepTimer = { showSleepTimerSheet = true },
                            onOpenMoreOptions = { ep -> episodeOptionsTarget = ep },
                            onOpenPodcast = { show ->
                                viewModel.closeFullPlayer()
                                viewModel.openPodcast(show)
                            },
                            onToggleSubscribe = viewModel::toggleSubscribe,
                        )
                    }

                    // 5. Fullscreen Landscape Podcast Video Overlay (root level, synced with Media3 player)
                    if (isFullscreenVideoOpen) {
                        playerState.currentEpisode?.let { ep ->
                            CompositionLocalProvider(LocalIcastsColors provides DarkIcastsColors) {
                                FullscreenVideoOverlay(
                                    player = activePlayer,
                                    playerState = playerState,
                                    episode = ep,
                                    chapters = chapters,
                                    volumeFraction = volumeFraction,
                                    onVolumeChange = viewModel::setVolume,
                                    onExitFullscreen = { isFullscreenVideoOpen = false },
                                    onCollapseToMiniPlayer = {
                                        isFullscreenVideoOpen = false
                                        viewModel.closeFullPlayer()
                                    },
                                    onTogglePlayPause = viewModel::togglePlayPause,
                                    onSeek = viewModel::seekTo,
                                    onSkipBack = viewModel::skipBack,
                                    onSkipForward = viewModel::skipForward,
                                    onSelectSpeed = viewModel::setSpeed,
                                    onSelectSleepTimer = viewModel::setSleepTimer,
                                    onSwitchToAudio = {
                                        isFullscreenVideoOpen = false
                                        viewModel.setVideoModeEnabled(false)
                                    },
                                    onOpenEpisodeInfo = {
                                        isFullscreenVideoOpen = false
                                        viewModel.closeFullPlayer()
                                        viewModel.openEpisodeDetail(ep)
                                    },
                                )
                            }
                        }
                    }
                }
            }

            // Glass Modal Sheets (sample strictly the currently active backdrop directly underneath)
            CompositionLocalProvider(
                LocalBackdrop provides activeOverlayBackdrop,
            ) {
                episodeOptionsTarget?.let { ep ->
                    val isCurrentEpisode = ep.id == playerState.currentEpisode?.id
                    EpisodeOptionsSheet(
                        episode = ep,
                        downloadProgress = downloadProgress[ep.id],
                        accent = if (isCurrentEpisode) dynamicAccent else appAccent,
                        showPlaybackTools = isCurrentEpisode,
                        playbackSpeed = playerState.playbackSpeed,
                        skipBackSeconds = settings.skipBackSeconds,
                        skipForwardSeconds = settings.skipForwardSeconds,
                        voiceBoostEnabled = playerState.voiceBoostEnabled,
                        sleepTimerRemainingSec = playerState.sleepTimerRemainingSec,
                        isSleepTimerFading = playerState.isSleepTimerFading,
                        sleepTimerOption = playerState.sleepTimerOption,
                        bookmarkCount = if (isCurrentEpisode) currentEpisodeBookmarks.size else 0,
                        chaptersCount = if (isCurrentEpisode) chapters.size else 0,
                        onOpenSpeed = { showSpeedSheet = true },
                        onOpenSleepTimer = { showSleepTimerSheet = true },
                        onExtendSleepTimer = { viewModel.extendSleepTimer(5) },
                        onToggleVoiceBoost = viewModel::toggleVoiceBoost,
                        onAddBookmark = {
                            pendingBookmarkInitialNote = ""
                            bookmarkSheetTarget = ep to playerState.positionMs
                        },
                        onOpenChapters = { showChaptersSheet = true },
                        onShareQuoteCard = {
                            val excerpt = ep.description.trim().ifBlank { ep.title }
                            quoteCardTarget = QuoteCardData(
                                quoteText = excerpt,
                                timestampLabel = if (isCurrentEpisode && playerState.positionMs > 0L) formatTimeMs(playerState.positionMs) else null,
                                episodeTitle = ep.title,
                                podcastTitle = ep.podcastTitle,
                                artworkUrl = ep.artworkUrl,
                                primaryColor = artworkColors.primary,
                                secondaryColor = artworkColors.secondary,
                                accentColor = dynamicAccent,
                            )
                        },
                        onSkipBack = viewModel::skipBack,
                        onSkipForward = viewModel::skipForward,
                        onPlayNext = { viewModel.addToQueue(ep, playNext = true) },
                        onAddToQueue = { viewModel.addToQueue(ep, playNext = false) },
                        onToggleFavourite = { viewModel.toggleFavourite(ep) },
                        onTogglePlayed = { viewModel.togglePlayed(ep) },
                        onDownload = { viewModel.downloadEpisode(ep) },
                        onDeleteDownload = { viewModel.deleteDownload(ep) },
                        onDismiss = { episodeOptionsTarget = null },
                    )
                }
                quoteCardTarget?.let { cardData ->
                    ShareQuoteCardSheet(
                        data = cardData,
                        onDismiss = { quoteCardTarget = null },
                        onError = { err ->
                            scope.launch { snackbarHostState.showSnackbar(err) }
                        },
                    )
                }
                if (showInsightsSheet) {
                    ListeningInsightsSheet(
                        insights = listeningInsights,
                        accent = appAccent,
                        onDismiss = { showInsightsSheet = false },
                    )
                }
                if (showAudioOutputSheet) {
                    AudioOutputSheet(
                        devices = audioDevices,
                        volumeFraction = volumeFraction,
                        playbackSpeed = playerState.playbackSpeed,
                        skipSilenceEnabled = playerState.skipSilenceEnabled,
                        voiceBoostEnabled = playerState.voiceBoostEnabled,
                        accent = dynamicAccent,
                        eqPreset = playerState.eqPreset,
                        loudnessBoostMb = playerState.loudnessBoostMb,
                        isEqualizerSupported = playerState.isEqualizerSupported,
                        onSelectEqPreset = viewModel::setEqPreset,
                        onSelectLoudnessBoost = viewModel::setLoudnessBoost,
                        onToggleVoiceBoost = viewModel::toggleVoiceBoost,
                        onVolumeChange = viewModel::setVolume,
                        onDismiss = { showAudioOutputSheet = false },
                    )
                }
                if (showSpeedSheet) {
                    PlaybackSpeedSheet(
                        currentSpeed = playerState.playbackSpeed,
                        showTitle = playerState.currentEpisode?.podcastTitle,
                        rememberForShow = currentShowSettings?.customSpeed != null,
                        playbackPresets = playbackPresets,
                        accent = dynamicAccent,
                        onSelectSpeed = viewModel::setSpeed,
                        onToggleRememberForShow = viewModel::setRememberSpeedForCurrentShow,
                        onApplyPreset = viewModel::applyPlaybackPreset,
                        onSavePreset = viewModel::savePlaybackPreset,
                        onDeletePreset = viewModel::deletePlaybackPreset,
                        onDismiss = { showSpeedSheet = false },
                    )
                }
                if (showSleepTimerSheet) {
                    SleepTimerSheet(
                        currentOption = playerState.sleepTimerOption,
                        remainingSec = playerState.sleepTimerRemainingSec,
                        isFading = playerState.isSleepTimerFading,
                        accent = dynamicAccent,
                        onSelect = viewModel::setSleepTimer,
                        onExtend5Min = { viewModel.extendSleepTimer(5) },
                        onDismiss = { showSleepTimerSheet = false },
                    )
                }
                bookmarkSheetTarget?.let { (ep, posMs) ->
                    BookmarkNoteSheet(
                        episodeTitle = ep.title,
                        positionMs = posMs,
                        initialNote = pendingBookmarkInitialNote,
                        accent = dynamicAccent,
                        onSave = { note -> viewModel.addBookmark(ep, posMs, note) },
                        onDismiss = {
                            bookmarkSheetTarget = null
                            pendingBookmarkInitialNote = ""
                        },
                    )
                }
                if (showPodcastSettingsSheet) {
                    podcastDetail?.let { detail ->
                        PodcastSettingsSheet(
                            podcastTitle = detail.podcast.title,
                            initialSettings = selectedPodcastSettings,
                            accent = appAccent,
                            onSave = viewModel::savePodcastSettings,
                            onDismiss = { showPodcastSettingsSheet = false },
                        )
                    }
                }
                if (showChaptersSheet) {
                    ChaptersSheet(
                        chapters = chapters,
                        positionMs = playerState.positionMs,
                        accent = dynamicAccent,
                        onSeek = viewModel::seekTo,
                        onDismiss = { showChaptersSheet = false },
                    )
                }
                if (showAddRssSheet) {
                    AddRssFeedSheet(
                        accent = appAccent,
                        onAdd = viewModel::addRssFeed,
                        onDismiss = { showAddRssSheet = false },
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeProfilePopover(
    backdrop: com.kyant.backdrop.Backdrop?,
    subtitle: String,
    onDismiss: () -> Unit,
    onOpenHistory: () -> Unit,
    onRefreshCharts: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val palette = LocalIcastsColors.current
    val settings = LocalAppearanceSettings.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val reveal = remember { Animatable(0f) }
    var isDismissing by remember { mutableStateOf(false) }

    fun dismissAnimated(after: () -> Unit = {}) {
        if (isDismissing) return
        isDismissing = true
        scope.launch {
            if (settings.reduceMotion) {
                reveal.snapTo(0f)
            } else {
                reveal.animateTo(0f, IcastsMotion.iosInteractiveSpring())
            }
            onDismiss()
            after()
        }
    }

    LaunchedEffect(Unit) {
        if (settings.reduceMotion) {
            reveal.snapTo(1f)
        } else {
            reveal.animateTo(1f, IcastsMotion.iosOverlaySpring())
        }
    }

    BackHandler { dismissAnimated() }

    val p = reveal.value.coerceIn(0f, 1.08f)
    val alphaClamped = reveal.value.coerceIn(0f, 1f)
    val tintColor = if (palette.isLight) Color(0xFFF7F7FC) else Color(0xFF181B22)
    val tintAlpha = if (palette.isLight) 0.84f else 0.72f

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = (if (palette.isLight) 0.18f else 0.34f) * alphaClamped))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { dismissAnimated() },
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 60.dp, end = 16.dp)
                .width(268.dp)
                .graphicsLayer {
                    val s = 0.88f + 0.12f * p
                    scaleX = s
                    scaleY = s
                    translationY = (1f - p) * -16f
                    alpha = alphaClamped
                    transformOrigin = TransformOrigin(0.92f, 0f)
                }
                .icastsGlass(
                    backdrop = backdrop,
                    shape = RoundedRectangle(26.dp),
                    preset = GlassPreset.FLOATING,
                    customTint = tintColor,
                    overrideTintAlpha = tintAlpha,
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(palette.textPrimary.copy(alpha = if (palette.isLight) 0.08f else 0.12f))
                        .border(0.75.dp, palette.rimBright, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    IcastsLogoMark(size = 24.dp)
                }
                Column {
                    Text(
                        text = "icasts",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                    )
                }
            }
            HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(vertical = 4.dp))
            ProfilePopoverRowRes(
                iconRes = R.drawable.ic_sf_clock,
                label = stringResource(R.string.lib_section_history),
                onClick = {
                    IcastsHaptics.tick(haptics)
                    dismissAnimated(onOpenHistory)
                },
            )
            ProfilePopoverRow(
                icon = Icons.Rounded.Refresh,
                label = "Refresh Charts",
                onClick = {
                    IcastsHaptics.tick(haptics)
                    dismissAnimated(onRefreshCharts)
                },
            )
            ProfilePopoverRow(
                icon = Icons.Outlined.Settings,
                label = stringResource(R.string.settings_title),
                onClick = {
                    IcastsHaptics.tick(haptics)
                    dismissAnimated(onOpenSettings)
                },
                modifier = Modifier.testTag("popover_settings_button"),
            )
        }
    }
}

@Composable
private fun ProfilePopoverRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val textPrimary = LocalIcastsColors.current.textPrimary
    val reduceMotion = LocalAppearanceSettings.current.reduceMotion
    val interaction = remember(label) { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .iosPressScale(interaction, pressedScale = 0.96f, reduceMotion = reduceMotion)
            .clip(RoundedCornerShape(14.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = textPrimary, modifier = Modifier.size(20.dp))
        Text(text = label, style = MaterialTheme.typography.titleSmall, color = textPrimary)
    }
}

@Composable
private fun ProfilePopoverRowRes(
    @DrawableRes iconRes: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val textPrimary = LocalIcastsColors.current.textPrimary
    val reduceMotion = LocalAppearanceSettings.current.reduceMotion
    val interaction = remember(label) { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .iosPressScale(interaction, pressedScale = 0.96f, reduceMotion = reduceMotion)
            .clip(RoundedCornerShape(14.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(painter = painterResource(iconRes), contentDescription = null, tint = textPrimary, modifier = Modifier.size(20.dp))
        Text(text = label, style = MaterialTheme.typography.titleSmall, color = textPrimary)
    }
}
