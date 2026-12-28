package com.example.ui.viewmodel

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.IcastsApplication
import com.example.data.local.AppLanguage
import com.example.data.local.AppearanceSettings
import com.example.data.local.FullPlayerStyle
import com.example.data.local.GlassPreset
import com.example.data.local.GlassQuality
import com.example.data.local.GlassTintPreset
import com.example.data.local.MiniPlayerStyle
import com.example.data.local.NavBarStyle
import com.example.data.local.ThemeMode
import com.example.data.model.AppTab
import com.example.data.model.AudioOutputDeviceInfo
import com.example.data.model.BookmarkEntity
import com.example.data.model.ChapterItem
import com.example.data.model.EpisodeEntity
import com.example.data.model.EpisodeSortOption
import com.example.data.model.ExploreCategory
import com.example.data.model.LibrarySection
import com.example.data.model.ListeningInsights
import com.example.data.model.PlaybackPresetEntity
import com.example.data.model.PodcastEntity
import com.example.data.model.PodcastExpansionHelpers
import com.example.data.model.PodcastSettingsEntity
import com.example.data.model.PodcastShowStat
import com.example.data.model.SearchHistoryEntity
import com.example.data.model.SmartEpisodeFilter
import com.example.data.model.StationEntity
import com.example.data.model.StatsDashboardState
import com.example.data.model.StorageSummary
import com.example.data.model.TranscriptSearchHit
import com.example.data.model.TranscriptSegment
import com.example.data.model.UiState
import com.example.player.AudioEqPreset
import com.example.player.PlayerUiState
import com.example.player.SleepTimerOption
import com.example.ui.theme.ArtworkColors
import com.example.ui.theme.extractArtworkColors
import com.example.worker.PodcastSyncWorker
import com.example.worker.SyncScheduler
import java.io.File
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class PodcastDetailState(
    val podcast: PodcastEntity,
    val episodes: List<EpisodeEntity> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class IcastsViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as IcastsApplication).container
    private val repository = container.repository
    private val prefs = container.appearancePreferences
    val playerController = container.playerController
    val audioOutputMonitor = container.audioOutputMonitor

    // Navigation
    private val _selectedTab = MutableStateFlow(AppTab.HOME)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _isFullPlayerOpen = MutableStateFlow(false)
    val isFullPlayerOpen: StateFlow<Boolean> = _isFullPlayerOpen.asStateFlow()

    private val _isSettingsOpen = MutableStateFlow(false)
    val isSettingsOpen: StateFlow<Boolean> = _isSettingsOpen.asStateFlow()

    private val _isAppearanceSettingsOpen = MutableStateFlow(false)
    val isAppearanceSettingsOpen: StateFlow<Boolean> = _isAppearanceSettingsOpen.asStateFlow()

    private val _selectedEpisodeDetail = MutableStateFlow<EpisodeEntity?>(null)
    val selectedEpisodeDetail: StateFlow<EpisodeEntity?> = _selectedEpisodeDetail.asStateFlow()

    private val _episodeDetailChapters = MutableStateFlow<List<ChapterItem>>(emptyList())
    val episodeDetailChapters: StateFlow<List<ChapterItem>> = _episodeDetailChapters.asStateFlow()

    private val _episodeDetailTranscript = MutableStateFlow<List<TranscriptSegment>>(emptyList())
    val episodeDetailTranscript: StateFlow<List<TranscriptSegment>> = _episodeDetailTranscript.asStateFlow()

    private val _isStationsOpen = MutableStateFlow(false)
    val isStationsOpen: StateFlow<Boolean> = _isStationsOpen.asStateFlow()

    private val _isStatsOpen = MutableStateFlow(false)
    val isStatsOpen: StateFlow<Boolean> = _isStatsOpen.asStateFlow()

    private val _selectedPodcastFeed = MutableStateFlow<PodcastEntity?>(null)
    val podcastDetail: StateFlow<PodcastDetailState?> = _selectedPodcastFeed
        .flatMapLatest { podcast ->
            if (podcast == null) {
                flowOf(null)
            } else {
                combine(
                    repository.observePodcast(podcast.feedUrl),
                    repository.observeEpisodesForPodcast(podcast.feedUrl),
                    _detailLoading,
                    _detailError,
                ) { dbPodcast, episodes, loading, error ->
                    PodcastDetailState(
                        podcast = dbPodcast ?: podcast,
                        episodes = episodes,
                        isLoading = loading,
                        error = error,
                    )
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _detailLoading = MutableStateFlow(false)
    private val _detailError = MutableStateFlow<String?>(null)

    val selectedPodcastSettings: StateFlow<PodcastSettingsEntity> = _selectedPodcastFeed
        .flatMapLatest { podcast ->
            if (podcast == null) flowOf(PodcastSettingsEntity(feedUrl = ""))
            else repository.observePodcastSettings(podcast.feedUrl)
                .flatMapLatest { saved -> flowOf(saved ?: PodcastSettingsEntity(feedUrl = podcast.feedUrl)) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PodcastSettingsEntity(feedUrl = ""))

    // Appearance settings (DataStore)
    val appearanceSettings: StateFlow<AppearanceSettings> = prefs.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppearanceSettings())

    // Playback & Audio Output
    val playerState: StateFlow<PlayerUiState> = playerController.state
    val activePlayer: StateFlow<androidx.media3.common.Player?> = playerController.activePlayer
    val audioDevices: StateFlow<List<AudioOutputDeviceInfo>> = audioOutputMonitor.devices
    val volumeFraction: StateFlow<Float> = audioOutputMonitor.volumeFraction
    val activeDeviceName: StateFlow<String> = audioOutputMonitor.activeDeviceName

    val currentShowSettings: StateFlow<PodcastSettingsEntity?> = playerState
        .flatMapLatest { ps ->
            val feedUrl = ps.currentEpisode?.podcastFeedUrl
            if (feedUrl.isNullOrBlank()) flowOf(null) else repository.observePodcastSettings(feedUrl)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _artworkColors = MutableStateFlow(ArtworkColors())
    val artworkColors: StateFlow<ArtworkColors> = _artworkColors.asStateFlow()

    // Home & Explore
    val categories: List<ExploreCategory> = repository.exploreCategories()
    private val _selectedHomeCategory = MutableStateFlow<ExploreCategory?>(null)
    val selectedHomeCategory: StateFlow<ExploreCategory?> = _selectedHomeCategory.asStateFlow()

    private val _featuredPodcastsState = MutableStateFlow<UiState<List<PodcastEntity>>>(UiState.Loading)
    val featuredPodcastsState: StateFlow<UiState<List<PodcastEntity>>> = _featuredPodcastsState.asStateFlow()

    private val _recommendedEpisodes = MutableStateFlow<List<EpisodeEntity>>(emptyList())
    val recommendedEpisodes: StateFlow<List<EpisodeEntity>> = _recommendedEpisodes.asStateFlow()

    private val _explorePodcastsState = MutableStateFlow<UiState<List<PodcastEntity>>>(UiState.Loading)
    val explorePodcastsState: StateFlow<UiState<List<PodcastEntity>>> = _explorePodcastsState.asStateFlow()

    private val _selectedExploreCategory = MutableStateFlow<ExploreCategory?>(null)
    val selectedExploreCategory: StateFlow<ExploreCategory?> = _selectedExploreCategory.asStateFlow()

    // Library
    val subscribedPodcasts: StateFlow<List<PodcastEntity>> = repository.subscribedPodcasts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val subscribedEpisodes: StateFlow<List<EpisodeEntity>> = repository.subscribedEpisodes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val continueListening: StateFlow<List<EpisodeEntity>> = repository.continueListening
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val history: StateFlow<List<EpisodeEntity>> = repository.history
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val downloads: StateFlow<List<EpisodeEntity>> = repository.downloads
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val favourites: StateFlow<List<EpisodeEntity>> = repository.favourites
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val queueEpisodes: StateFlow<List<EpisodeEntity>> = repository.queueEpisodes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val customStations: StateFlow<List<StationEntity>> = repository.stations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allLibraryEpisodes: StateFlow<List<EpisodeEntity>> = combine(
        subscribedEpisodes,
        downloads,
        history,
        favourites,
        recommendedEpisodes,
    ) { sub, dl, hist, fav, rec ->
        (sub + dl + hist + fav + rec).distinctBy { it.id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _librarySection = MutableStateFlow(LibrarySection.SUBSCRIPTIONS)
    val librarySection: StateFlow<LibrarySection> = _librarySection.asStateFlow()

    private val _librarySort = MutableStateFlow(EpisodeSortOption.NEWEST)
    val librarySort: StateFlow<EpisodeSortOption> = _librarySort.asStateFlow()

    private val _libraryFilterQuery = MutableStateFlow("")
    val libraryFilterQuery: StateFlow<String> = _libraryFilterQuery.asStateFlow()

    private val _smartEpisodeFilter = MutableStateFlow(SmartEpisodeFilter.ALL)
    val smartEpisodeFilter: StateFlow<SmartEpisodeFilter> = _smartEpisodeFilter.asStateFlow()

    val bookmarks: StateFlow<List<BookmarkEntity>> = repository.bookmarks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentEpisodeBookmarks: StateFlow<List<BookmarkEntity>> = playerState
        .flatMapLatest { ps ->
            val epId = ps.currentEpisode?.id
            if (epId == null) flowOf(emptyList()) else repository.observeBookmarksForEpisode(epId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val storageSummary: StateFlow<StorageSummary> = downloads
        .combine(MutableStateFlow(Unit)) { list, _ ->
            var totalBytes = 0L
            var playedBytes = 0L
            var playedCount = 0
            list.forEach { ep ->
                val actualBytes = ep.localFilePath?.let { path ->
                    val f = File(path)
                    if (f.exists()) f.length() else ep.fileSizeBytes
                } ?: ep.fileSizeBytes
                totalBytes += actualBytes
                if (ep.isPlayed) {
                    playedBytes += actualBytes
                    playedCount++
                }
            }
            StorageSummary(
                totalBytes = totalBytes,
                downloadedCount = list.size,
                playedDownloadedBytes = playedBytes,
                playedDownloadedCount = playedCount,
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StorageSummary())

    val listeningInsights: StateFlow<ListeningInsights> = combine(
        repository.playedAndHistoryEpisodes,
        bookmarks,
    ) { episodes, savedBookmarks ->
        var totalMs = 0L
        var completed = 0
        var inProgress = 0
        val byShow = linkedMapOf<String, Triple<String, String, Pair<Long, Int>>>()
        episodes.forEach { ep ->
            val listenedMs = when {
                ep.isPlayed && ep.durationMs > 0L -> ep.durationMs
                else -> ep.positionMs.coerceAtLeast(0L)
            }
            totalMs += listenedMs
            if (ep.isPlayed) completed++ else if (ep.positionMs > 0L) inProgress++
            val existing = byShow[ep.podcastFeedUrl]
            val prevMs = existing?.third?.first ?: 0L
            val prevCount = existing?.third?.second ?: 0
            byShow[ep.podcastFeedUrl] = Triple(
                ep.podcastTitle,
                ep.artworkUrl,
                (prevMs + listenedMs) to (prevCount + 1),
            )
        }
        val topShows = byShow.entries
            .map { (feedUrl, triple) ->
                PodcastShowStat(
                    feedUrl = feedUrl,
                    title = triple.first,
                    artworkUrl = triple.second,
                    minutesListened = (triple.third.first / 60_000L),
                    episodesTouched = triple.third.second,
                )
            }
            .sortedByDescending { it.minutesListened }
            .take(3)
        ListeningInsights(
            totalMinutesListened = totalMs / 60_000L,
            completedEpisodes = completed,
            inProgressEpisodes = inProgress,
            bookmarksCount = savedBookmarks.size,
            topShows = topShows,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ListeningInsights())

    val statsDashboard: StateFlow<StatsDashboardState> = combine(
        repository.dailyListeningStats,
        repository.showListeningStats,
        repository.playedAndHistoryEpisodes,
        bookmarks,
    ) { dailyStats, showStats, episodes, savedBookmarks ->
        val weeklyPoints = PodcastExpansionHelpers.buildWeeklyChartPoints(dailyStats)
        val weeklyMinutes = weeklyPoints.sumOf { it.minutesListened }
        val monthlyMinutes = PodcastExpansionHelpers.computeMonthlyMinutes(dailyStats)
        val streakDays = PodcastExpansionHelpers.computeListeningStreak(dailyStats)
        val timeSavedMinutes = PodcastExpansionHelpers.computeTimeSavedMinutes(dailyStats)

        val completed = episodes.count { it.isPlayed }
        val inProgress = episodes.count { !it.isPlayed && it.positionMs > 0L }
        val touched = completed + inProgress
        val completionRate = if (touched > 0) ((completed * 100f) / touched).toInt().coerceIn(0, 100) else 0

        val totalWallMinutes = dailyStats.sumOf { it.secondsListened } / 60L
        val fallbackEpisodeMinutes = episodes.sumOf { ep ->
            if (ep.isPlayed && ep.durationMs > 0L) ep.durationMs else ep.positionMs.coerceAtLeast(0L)
        } / 60_000L
        val totalMinutes = maxOf(totalWallMinutes, fallbackEpisodeMinutes)

        val telemetryShows = showStats
            .filter { it.secondsListened > 0L || it.episodesCompleted > 0 }
            .map { stat ->
                PodcastShowStat(
                    feedUrl = stat.feedUrl,
                    title = stat.title,
                    artworkUrl = stat.artworkUrl,
                    minutesListened = stat.secondsListened / 60L,
                    episodesTouched = stat.episodesCompleted,
                )
            }
            .sortedByDescending { it.minutesListened }
            .take(5)

        val resolvedTopShows = if (telemetryShows.isNotEmpty()) {
            telemetryShows
        } else {
            val byShow = linkedMapOf<String, Triple<String, String, Pair<Long, Int>>>()
            episodes.forEach { ep ->
                val listenedMs = if (ep.isPlayed && ep.durationMs > 0L) ep.durationMs else ep.positionMs.coerceAtLeast(0L)
                val existing = byShow[ep.podcastFeedUrl]
                byShow[ep.podcastFeedUrl] = Triple(
                    ep.podcastTitle,
                    ep.artworkUrl,
                    ((existing?.third?.first ?: 0L) + listenedMs) to ((existing?.third?.second ?: 0) + 1),
                )
            }
            byShow.entries
                .map { (feedUrl, triple) ->
                    PodcastShowStat(
                        feedUrl = feedUrl,
                        title = triple.first,
                        artworkUrl = triple.second,
                        minutesListened = triple.third.first / 60_000L,
                        episodesTouched = triple.third.second,
                    )
                }
                .sortedByDescending { it.minutesListened }
                .take(5)
        }

        StatsDashboardState(
            totalMinutesListened = totalMinutes,
            weeklyMinutes = weeklyMinutes,
            monthlyMinutes = monthlyMinutes,
            currentStreakDays = streakDays,
            completedEpisodes = completed,
            inProgressEpisodes = inProgress,
            completionRatePercent = completionRate,
            bookmarksCount = savedBookmarks.size,
            timeSavedMinutes = timeSavedMinutes,
            weeklyPoints = weeklyPoints,
            topShows = resolvedTopShows,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StatsDashboardState())

    private val _isRefreshingHome = MutableStateFlow(false)
    val isRefreshingHome: StateFlow<Boolean> = _isRefreshingHome.asStateFlow()

    private val _isRefreshingExplore = MutableStateFlow(false)
    val isRefreshingExplore: StateFlow<Boolean> = _isRefreshingExplore.asStateFlow()

    private val _isSyncingNow = MutableStateFlow(false)
    val isSyncingNow: StateFlow<Boolean> = _isSyncingNow.asStateFlow()

    // Search
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _remoteSearchState = MutableStateFlow<UiState<List<PodcastEntity>>>(UiState.Success(emptyList()))
    val remoteSearchState: StateFlow<UiState<List<PodcastEntity>>> = _remoteSearchState.asStateFlow()

    val localSearchEpisodes: StateFlow<List<EpisodeEntity>> = _searchQuery
        .flatMapLatest { q ->
            if (q.isBlank()) flowOf(emptyList()) else repository.searchLocalEpisodes(q)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transcriptSearchHits: StateFlow<List<TranscriptSearchHit>> = _searchQuery
        .flatMapLatest { q ->
            if (q.isBlank()) flowOf(emptyList()) else repository.searchTranscriptHits(q)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bookmarkSearchResults: StateFlow<List<BookmarkEntity>> = _searchQuery
        .flatMapLatest { q ->
            if (q.isBlank()) flowOf(emptyList()) else repository.searchBookmarks(q)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playbackPresets: StateFlow<List<PlaybackPresetEntity>> = repository.playbackPresets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val searchHistory: StateFlow<List<SearchHistoryEntity>> = repository.searchHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Transcript & Chapters
    private val _transcriptState = MutableStateFlow<UiState<List<TranscriptSegment>>>(UiState.Success(emptyList()))
    val transcriptState: StateFlow<UiState<List<TranscriptSegment>>> = _transcriptState.asStateFlow()

    private val _chaptersState = MutableStateFlow<List<ChapterItem>>(emptyList())
    val chaptersState: StateFlow<List<ChapterItem>> = _chaptersState.asStateFlow()

    // Download progress map
    private val _downloadProgress = MutableStateFlow<Map<String, Float>>(emptyMap())
    val downloadProgress: StateFlow<Map<String, Float>> = _downloadProgress.asStateFlow()

    // Transient feedback message
    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private var searchJob: Job? = null
    private var transcriptJob: Job? = null
    private var lastLoadedTranscriptId: String? = null
    private var lastExtractedArtworkUrl: String? = null

    init {
        loadHomeAndExploreCharts()
        observeCurrentEpisodeArtwork()
        observeSkipSilenceSetting()
        observeLiveQueueSync()
        refreshSubscriptionsIfEnabled()
    }

    private fun observeLiveQueueSync() {
        viewModelScope.launch {
            queueEpisodes.collect { queue ->
                playerController.syncUpcomingQueue(queue)
            }
        }
    }

    private fun observeSkipSilenceSetting() {
        viewModelScope.launch {
            var lastSkipSilence: Boolean? = null
            var lastEqName: String? = null
            var lastBoostMb: Int? = null
            var lastSkipBack: Int? = null
            var lastSkipForward: Int? = null
            var lastSmartRewind: Boolean? = null
            var lastAutoPlayNext: Boolean? = null
            var lastAutoRemoveQueue: Boolean? = null
            var lastCrossfadeEnabled: Boolean? = null
            var lastCrossfadeSeconds: Int? = null
            prefs.settingsFlow.collect { s ->
                if (lastSkipSilence != s.skipSilence) {
                    lastSkipSilence = s.skipSilence
                    playerController.applySkipSilence(s.skipSilence)
                }
                if (lastEqName != s.eqPresetName) {
                    lastEqName = s.eqPresetName
                    val preset = AudioEqPreset.entries.find { it.name == s.eqPresetName } ?: AudioEqPreset.FLAT
                    playerController.applyEqPreset(preset)
                }
                if (lastBoostMb != s.loudnessBoostMb) {
                    lastBoostMb = s.loudnessBoostMb
                    playerController.applyLoudnessBoost(s.loudnessBoostMb)
                }
                if (lastSkipBack != s.skipBackSeconds || lastSkipForward != s.skipForwardSeconds) {
                    lastSkipBack = s.skipBackSeconds
                    lastSkipForward = s.skipForwardSeconds
                    playerController.applySkipIntervals(s.skipBackSeconds, s.skipForwardSeconds)
                }
                if (lastSmartRewind != s.smartRewindEnabled) {
                    lastSmartRewind = s.smartRewindEnabled
                    playerController.setSmartRewindEnabled(s.smartRewindEnabled)
                }
                if (lastAutoPlayNext != s.autoPlayNext) {
                    lastAutoPlayNext = s.autoPlayNext
                    playerController.setAutoPlayNext(s.autoPlayNext)
                }
                if (lastAutoRemoveQueue != s.autoRemovePlayedFromQueue) {
                    lastAutoRemoveQueue = s.autoRemovePlayedFromQueue
                    playerController.setAutoRemovePlayedFromQueue(s.autoRemovePlayedFromQueue)
                }
                if (lastCrossfadeEnabled != s.audioCrossfadeEnabled || lastCrossfadeSeconds != s.audioCrossfadeSeconds) {
                    lastCrossfadeEnabled = s.audioCrossfadeEnabled
                    lastCrossfadeSeconds = s.audioCrossfadeSeconds
                    playerController.setCrossfadeConfig(s.audioCrossfadeEnabled, s.audioCrossfadeSeconds)
                }
            }
        }
    }

    private fun refreshSubscriptionsIfEnabled() {
        viewModelScope.launch {
            if (!appearanceSettings.value.autoRefreshOnLaunch) return@launch
            subscribedPodcasts.value.take(10).forEach { podcast ->
                try {
                    repository.loadAndCacheFeed(podcast.feedUrl, forceSubscribe = true)
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun observeCurrentEpisodeArtwork() {
        viewModelScope.launch {
            playerState.collect { state ->
                val artUrl = state.currentEpisode?.artworkUrl
                if (!artUrl.isNullOrBlank() && artUrl != lastExtractedArtworkUrl) {
                    lastExtractedArtworkUrl = artUrl
                    val colors = extractArtworkColors(getApplication(), artUrl)
                    _artworkColors.value = colors
                }
                if (state.currentEpisode?.id != null && state.currentEpisode.id != lastLoadedTranscriptId) {
                    lastLoadedTranscriptId = state.currentEpisode.id
                    loadTranscriptAndChapters(state.currentEpisode)
                }
            }
        }
    }

    fun loadHomeAndExploreCharts(genreId: Int? = null) {
        viewModelScope.launch {
            if (genreId == null) _featuredPodcastsState.value = UiState.Loading
            _explorePodcastsState.value = UiState.Loading
            try {
                val podcasts = repository.fetchTopPodcasts(genreId = genreId, limit = 20)
                if (genreId == null) {
                    _featuredPodcastsState.value = UiState.Success(podcasts)
                    // Load real episodes from top 3 feeds for Quick Picks / Recommendations
                    val sampleEpisodes = mutableListOf<EpisodeEntity>()
                    podcasts.take(3).forEach { podcast ->
                        try {
                            val parsed = repository.loadAndCacheFeed(podcast.feedUrl)
                            sampleEpisodes.addAll(parsed.episodes.take(4))
                        } catch (_: Exception) {
                        }
                    }
                    if (sampleEpisodes.isNotEmpty()) {
                        _recommendedEpisodes.value = sampleEpisodes.sortedByDescending { it.publishedAtMs }
                    }
                }
                _explorePodcastsState.value = UiState.Success(podcasts)
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: "Couldn't load podcasts. Check your connection."
                if (genreId == null) _featuredPodcastsState.value = UiState.Error(msg)
                _explorePodcastsState.value = UiState.Error(msg)
            }
        }
    }

    fun refreshHome() {
        viewModelScope.launch {
            _isRefreshingHome.value = true
            try {
                val category = _selectedHomeCategory.value
                val list = repository.fetchTopPodcasts(genreId = category?.genreId, limit = 20)
                _featuredPodcastsState.value = UiState.Success(list)
                if (category == null) {
                    val sampleEpisodes = mutableListOf<EpisodeEntity>()
                    list.take(3).forEach { podcast ->
                        try {
                            val parsed = repository.loadAndCacheFeed(podcast.feedUrl)
                            sampleEpisodes.addAll(parsed.episodes.take(4))
                        } catch (_: Exception) {
                        }
                    }
                    if (sampleEpisodes.isNotEmpty()) {
                        _recommendedEpisodes.value = sampleEpisodes.sortedByDescending { it.publishedAtMs }
                    }
                }
                subscribedPodcasts.value.take(6).forEach { podcast ->
                    try {
                        repository.loadAndCacheFeed(podcast.feedUrl, forceSubscribe = true)
                    } catch (_: Exception) {
                    }
                }
            } catch (e: Exception) {
                _toastMessage.value = e.localizedMessage ?: "Couldn't refresh"
            } finally {
                _isRefreshingHome.value = false
            }
        }
    }

    fun refreshExplore() {
        viewModelScope.launch {
            _isRefreshingExplore.value = true
            try {
                val category = _selectedExploreCategory.value
                val results = when {
                    category == null -> repository.fetchTopPodcasts(genreId = null, limit = 20)
                    category.id == "arabic" -> repository.searchRemotePodcasts(category.searchTerm)
                    else -> repository.fetchTopPodcasts(genreId = category.genreId, limit = 20)
                }
                _explorePodcastsState.value = UiState.Success(results)
            } catch (e: Exception) {
                _toastMessage.value = e.localizedMessage ?: "Couldn't refresh"
            } finally {
                _isRefreshingExplore.value = false
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun selectHomeCategory(category: ExploreCategory?) {
        _selectedHomeCategory.value = category
        viewModelScope.launch {
            _featuredPodcastsState.value = UiState.Loading
            try {
                val list = repository.fetchTopPodcasts(genreId = category?.genreId, limit = 18)
                _featuredPodcastsState.value = UiState.Success(list)
            } catch (e: Exception) {
                _featuredPodcastsState.value = UiState.Error(e.localizedMessage ?: "Network error")
            }
        }
    }

    fun selectExploreCategory(category: ExploreCategory?) {
        _selectedExploreCategory.value = category
        if (category == null) {
            loadHomeAndExploreCharts(null)
            return
        }
        viewModelScope.launch {
            _explorePodcastsState.value = UiState.Loading
            try {
                val results = if (category.id == "arabic") {
                    repository.searchRemotePodcasts(category.searchTerm)
                } else {
                    repository.fetchTopPodcasts(genreId = category.genreId, limit = 20)
                }
                _explorePodcastsState.value = UiState.Success(results)
            } catch (e: Exception) {
                _explorePodcastsState.value = UiState.Error(e.localizedMessage ?: "Failed to load category")
            }
        }
    }

    fun openPodcast(podcast: PodcastEntity) {
        _selectedPodcastFeed.value = podcast
        _detailLoading.value = true
        _detailError.value = null
        viewModelScope.launch {
            try {
                repository.loadAndCacheFeed(podcast.feedUrl)
                _detailLoading.value = false
            } catch (e: Exception) {
                _detailLoading.value = false
                _detailError.value = e.localizedMessage ?: "Could not load RSS feed"
            }
        }
    }

    fun openPodcastByFeedUrl(
        feedUrl: String,
        fallbackTitle: String = "",
        fallbackArtwork: String = "",
    ) {
        if (feedUrl.isBlank()) return
        val existing = subscribedPodcasts.value.find { it.feedUrl == feedUrl }
            ?: (featuredPodcastsState.value as? UiState.Success)?.data?.find { it.feedUrl == feedUrl }
            ?: (explorePodcastsState.value as? UiState.Success)?.data?.find { it.feedUrl == feedUrl }
        val target = existing ?: PodcastEntity(
            feedUrl = feedUrl,
            title = fallbackTitle.ifBlank { "Podcast" },
            author = "",
            description = "",
            artworkUrl = fallbackArtwork,
            category = "",
        )
        _isFullPlayerOpen.value = false
        openPodcast(target)
    }

    fun closePodcastDetail() {
        _selectedPodcastFeed.value = null
    }

    fun toggleSubscribe(podcast: PodcastEntity) {
        viewModelScope.launch {
            if (podcast.isSubscribed) {
                repository.unsubscribe(podcast.feedUrl)
                _toastMessage.value = "Unsubscribed from ${podcast.title}"
            } else {
                repository.subscribe(podcast)
                _toastMessage.value = "Subscribed to ${podcast.title}"
            }
        }
    }

    fun addRssFeed(url: String) {
        val cleaned = url.trim()
        if (!cleaned.startsWith("http://") && !cleaned.startsWith("https://")) {
            _toastMessage.value = "Please enter a valid http(s) RSS URL"
            return
        }
        viewModelScope.launch {
            try {
                val parsed = repository.loadAndCacheFeed(cleaned, forceSubscribe = true)
                _toastMessage.value = "Subscribed to ${parsed.podcast.title}"
                _selectedPodcastFeed.value = parsed.podcast
            } catch (e: Exception) {
                _toastMessage.value = "Feed error: ${e.localizedMessage ?: "Invalid RSS"}"
            }
        }
    }

    // Library
    fun selectLibrarySection(section: LibrarySection) {
        _librarySection.value = section
    }

    fun selectLibrarySort(option: EpisodeSortOption) {
        _librarySort.value = option
    }

    fun updateLibraryFilter(query: String) {
        _libraryFilterQuery.value = query
    }

    fun selectSmartEpisodeFilter(filter: SmartEpisodeFilter) {
        _smartEpisodeFilter.value = filter
    }

    // Search
    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        searchJob?.cancel()
        if (query.isBlank()) {
            _remoteSearchState.value = UiState.Success(emptyList())
            return
        }
        searchJob = viewModelScope.launch {
            delay(380L)
            executeSearch(query)
        }
    }

    fun submitSearch(query: String = _searchQuery.value) {
        val trimmed = query.trim()
        _searchQuery.value = trimmed
        if (trimmed.isEmpty()) return
        searchJob?.cancel()
        viewModelScope.launch {
            repository.saveSearchQuery(trimmed)
            executeSearch(trimmed)
        }
    }

    private suspend fun executeSearch(query: String) {
        _remoteSearchState.value = UiState.Loading
        try {
            val results = repository.searchRemotePodcasts(query)
            _remoteSearchState.value = UiState.Success(results)
        } catch (e: Exception) {
            _remoteSearchState.value = UiState.Error(e.localizedMessage ?: "Search unavailable")
        }
    }

    fun clearSearch() {
        _searchQuery.value = ""
        _remoteSearchState.value = UiState.Success(emptyList())
    }

    fun deleteSearchHistoryItem(query: String) {
        viewModelScope.launch { repository.deleteSearchQuery(query) }
    }

    fun clearSearchHistory() {
        viewModelScope.launch { repository.clearSearchHistory() }
    }

    // Playback & Episodes
    fun playEpisode(episode: EpisodeEntity, queueContext: List<EpisodeEntity> = emptyList()) {
        playerController.playEpisode(episode, queueContext.ifEmpty { queueEpisodes.value })
    }

    fun playAll(episodes: List<EpisodeEntity>) {
        val first = episodes.firstOrNull() ?: return
        playerController.playEpisode(first, episodes)
    }

    fun togglePlayPause() = playerController.togglePlayPause()
    fun seekTo(positionMs: Long) = playerController.seekTo(positionMs)
    fun skipBack() = playerController.skipBackward(appearanceSettings.value.skipBackSeconds * 1000L)
    fun skipForward() = playerController.skipForward(appearanceSettings.value.skipForwardSeconds * 1000L)
    fun skipNext() = playerController.skipToNext(queueEpisodes.value)
    fun skipPrevious() = playerController.skipToPrevious(queueEpisodes.value)
    fun setSpeed(speed: Float) {
        val rounded = (kotlin.math.round(speed * 10f) / 10f).coerceIn(0.5f, 3.0f)
        val currentEp = playerState.value.currentEpisode
        val rememberShow = currentShowSettings.value?.customSpeed != null
        playerController.setPlaybackSpeed(rounded, updateDefault = !rememberShow)
        if (rememberShow && currentEp != null) {
            viewModelScope.launch {
                val existing = repository.getPodcastSettings(currentEp.podcastFeedUrl)
                    ?: PodcastSettingsEntity(feedUrl = currentEp.podcastFeedUrl)
                repository.savePodcastSettings(existing.copy(customSpeed = rounded))
            }
        }
    }

    fun setRememberSpeedForCurrentShow(remember: Boolean) {
        val currentEp = playerState.value.currentEpisode ?: return
        val currentSpeed = playerState.value.playbackSpeed
        viewModelScope.launch {
            val existing = repository.getPodcastSettings(currentEp.podcastFeedUrl)
                ?: PodcastSettingsEntity(feedUrl = currentEp.podcastFeedUrl)
            val updated = existing.copy(customSpeed = if (remember) currentSpeed else null)
            repository.savePodcastSettings(updated)
            _toastMessage.value = if (remember) {
                "Speed saved for ${currentEp.podcastTitle}"
            } else {
                "Using default speed for ${currentEp.podcastTitle}"
            }
        }
    }
    fun toggleVoiceBoost() {
        val nextEnabled = !playerState.value.voiceBoostEnabled
        playerController.applyVoiceBoost(nextEnabled)
        viewModelScope.launch {
            prefs.updateLoudnessBoostMb(if (nextEnabled) 650 else 0)
        }
    }
    fun setEqPreset(preset: AudioEqPreset) {
        playerController.applyEqPreset(preset)
        viewModelScope.launch {
            prefs.updateEqPresetName(preset.name)
        }
    }
    fun setLoudnessBoost(gainMb: Int) {
        val clamped = gainMb.coerceIn(0, 900)
        playerController.applyLoudnessBoost(clamped)
        viewModelScope.launch {
            prefs.updateLoudnessBoostMb(clamped)
        }
    }
    fun toggleRepeat() = playerController.toggleRepeat()
    fun toggleShuffle() = playerController.toggleShuffle()
    fun setSleepTimer(option: SleepTimerOption) = playerController.setSleepTimer(option)
    fun extendSleepTimer(minutes: Int = 5) {
        playerController.extendSleepTimer(minutes)
        _toastMessage.value = "Sleep timer extended +${minutes}m"
    }
    fun setVolume(fraction: Float) = audioOutputMonitor.setVolumeFraction(fraction)
    fun refreshAudioDevices() = audioOutputMonitor.refresh()
    fun setVideoModeEnabled(enabled: Boolean) = playerController.setVideoModeEnabled(enabled)

    // Bookmarks
    fun addBookmark(episode: EpisodeEntity, positionMs: Long, note: String = "") {
        viewModelScope.launch {
            repository.addBookmark(episode, positionMs, note)
            _toastMessage.value = when {
                note.isBlank() -> "Bookmark saved"
                note.length > 24 -> "Quote saved to Bookmarks"
                else -> "Note bookmarked"
            }
        }
    }

    fun updateBookmarkNote(bookmarkId: String, note: String) {
        viewModelScope.launch {
            repository.updateBookmarkNote(bookmarkId, note)
            _toastMessage.value = "Bookmark updated"
        }
    }

    fun deleteBookmark(bookmarkId: String) {
        viewModelScope.launch {
            repository.deleteBookmark(bookmarkId)
            _toastMessage.value = "Bookmark removed"
        }
    }

    fun jumpToBookmark(bookmark: BookmarkEntity) {
        viewModelScope.launch {
            val current = playerState.value.currentEpisode
            if (current?.id == bookmark.episodeId) {
                playerController.seekTo(bookmark.positionMs)
                _isFullPlayerOpen.value = true
            } else {
                val cached = subscribedEpisodes.value.find { it.id == bookmark.episodeId }
                    ?: history.value.find { it.id == bookmark.episodeId }
                    ?: recommendedEpisodes.value.find { it.id == bookmark.episodeId }
                    ?: downloads.value.find { it.id == bookmark.episodeId }
                if (cached != null) {
                    playerController.playEpisode(cached.copy(positionMs = bookmark.positionMs), queueEpisodes.value)
                    _isFullPlayerOpen.value = true
                } else {
                    _toastMessage.value = "Open the show to reload this episode"
                }
            }
        }
    }

    // Per-podcast settings
    fun savePodcastSettings(settings: PodcastSettingsEntity) {
        viewModelScope.launch {
            repository.savePodcastSettings(settings)
            playerController.applyShowSettingsIfCurrent(settings)
            _toastMessage.value = "Show playback settings saved"
        }
    }

    fun cleanPlayedDownloads() {
        viewModelScope.launch {
            val removed = repository.cleanPlayedDownloads(downloads.value)
            _toastMessage.value = if (removed > 0) "Cleaned $removed played download(s)" else "No played downloads to clean"
        }
    }

    fun toggleFavourite(episode: EpisodeEntity) {
        viewModelScope.launch {
            repository.ensureEpisodeCached(episode)
            val next = !episode.isFavourite
            repository.setFavourite(episode.id, next)
            playerController.syncCurrentEpisodeMetadata(episode.copy(isFavourite = next))
            _toastMessage.value = if (next) "Added to Favourites" else "Removed from Favourites"
        }
    }

    fun togglePlayed(episode: EpisodeEntity) {
        viewModelScope.launch {
            repository.ensureEpisodeCached(episode)
            repository.setPlayed(episode.id, !episode.isPlayed)
        }
    }

    fun addToQueue(episode: EpisodeEntity, playNext: Boolean = false) {
        viewModelScope.launch {
            repository.addToQueue(episode, playNext)
            _toastMessage.value = if (playNext) "Playing next" else "Added to Queue"
        }
    }

    fun removeFromQueue(episodeId: String) {
        viewModelScope.launch { repository.removeFromQueue(episodeId) }
    }

    fun restoreQueueItemAt(episode: EpisodeEntity, index: Int) {
        viewModelScope.launch { repository.restoreQueueItemAt(episode, index) }
    }

    fun removeMultipleFromQueue(episodeIds: Set<String>) {
        viewModelScope.launch {
            episodeIds.forEach { repository.removeFromQueue(it) }
            if (episodeIds.isNotEmpty()) {
                _toastMessage.value = "Removed ${episodeIds.size} from queue"
            }
        }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        viewModelScope.launch { repository.moveQueueItem(fromIndex, toIndex) }
    }

    fun clearQueue() {
        viewModelScope.launch {
            repository.clearQueue()
            _toastMessage.value = "Queue cleared"
        }
    }

    fun downloadEpisode(episode: EpisodeEntity) {
        if (_downloadProgress.value.containsKey(episode.id)) return
        viewModelScope.launch {
            try {
                repository.ensureEpisodeCached(episode)
                _downloadProgress.update { it + (episode.id to 0.02f) }
                repository.downloadEpisode(episode) { progress ->
                    _downloadProgress.update { it + (episode.id to progress) }
                }
                _downloadProgress.update { it - episode.id }
                _toastMessage.value = "Downloaded ${episode.title}"
            } catch (e: Exception) {
                _downloadProgress.update { it - episode.id }
                _toastMessage.value = "Download failed: ${e.localizedMessage ?: "Error"}"
            }
        }
    }

    fun deleteDownload(episode: EpisodeEntity) {
        viewModelScope.launch {
            repository.deleteDownload(episode)
            _toastMessage.value = "Download removed"
        }
    }

    fun savePlaybackPreset(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val current = playerState.value
        val preset = PlaybackPresetEntity(
            id = "preset_${System.currentTimeMillis()}",
            name = trimmed,
            speed = current.playbackSpeed,
            eqPresetName = current.eqPreset.name,
            loudnessBoostMb = current.loudnessBoostMb,
            skipSilence = current.skipSilenceEnabled,
        )
        viewModelScope.launch {
            repository.savePlaybackPreset(preset)
            _toastMessage.value = "Saved preset \"${preset.name}\""
        }
    }

    fun applyPlaybackPreset(preset: PlaybackPresetEntity) {
        playerController.applyPlaybackPreset(preset)
        viewModelScope.launch {
            prefs.updateEqPresetName(preset.eqPresetName)
            prefs.updateLoudnessBoostMb(preset.loudnessBoostMb)
            prefs.updateSkipSilence(preset.skipSilence)
            _toastMessage.value = "Applied \"${preset.name}\""
        }
    }

    fun deletePlaybackPreset(presetId: String) {
        viewModelScope.launch {
            repository.deletePlaybackPreset(presetId)
            _toastMessage.value = "Preset removed"
        }
    }

    fun saveOnDeviceTranscript(episode: EpisodeEntity, segments: List<TranscriptSegment>) {
        if (segments.isEmpty()) return
        viewModelScope.launch {
            repository.saveTranscriptCache(episode, segments, source = "ON_DEVICE")
            if (playerState.value.currentEpisode?.id == episode.id) {
                _transcriptState.value = UiState.Success(segments)
            }
            if (_selectedEpisodeDetail.value?.id == episode.id) {
                _episodeDetailTranscript.value = segments
            }
        }
    }

    fun jumpToTranscriptHit(hit: TranscriptSearchHit) {
        viewModelScope.launch {
            val current = playerState.value.currentEpisode
            if (current?.id == hit.episodeId) {
                playerController.seekTo(hit.positionMs)
                _isFullPlayerOpen.value = true
            } else {
                val ep = repository.getEpisodeById(hit.episodeId)
                    ?: allLibraryEpisodes.value.find { it.id == hit.episodeId }
                if (ep != null) {
                    playerController.playEpisode(ep.copy(positionMs = hit.positionMs), queueEpisodes.value)
                    _isFullPlayerOpen.value = true
                } else {
                    _toastMessage.value = "Open the show to reload this episode"
                }
            }
        }
    }

    fun batchMarkPlayed(episodes: List<EpisodeEntity>) {
        if (episodes.isEmpty()) return
        viewModelScope.launch {
            val allPlayed = episodes.all { it.isPlayed }
            val nextPlayed = !allPlayed
            repository.setPlayedBatch(episodes.map { it.id }, nextPlayed)
            _toastMessage.value = if (nextPlayed) {
                "Marked ${episodes.size} episode(s) played"
            } else {
                "Marked ${episodes.size} episode(s) unplayed"
            }
        }
    }

    fun batchAddToQueue(episodes: List<EpisodeEntity>) {
        if (episodes.isEmpty()) return
        viewModelScope.launch {
            repository.addBatchToQueue(episodes)
            _toastMessage.value = "Added ${episodes.size} episode(s) to queue"
        }
    }

    fun batchAddToStation(episodes: List<EpisodeEntity>, stationId: String) {
        if (episodes.isEmpty()) return
        viewModelScope.launch {
            val feedUrls = episodes.map { it.podcastFeedUrl }.filter { it.isNotBlank() }.toSet()
            repository.addBatchToStation(stationId, feedUrls)
            _toastMessage.value = "Updated station with ${feedUrls.size} show(s)"
        }
    }

    fun batchDeleteDownloads(episodes: List<EpisodeEntity>) {
        if (episodes.isEmpty()) return
        viewModelScope.launch {
            val removed = repository.deleteDownloadsBatch(episodes)
            _toastMessage.value = if (removed > 0) "Deleted $removed downloaded file(s)" else "No downloaded files selected"
        }
    }

    fun reloadCurrentTranscript() {
        playerState.value.currentEpisode?.let { ep ->
            lastLoadedTranscriptId = null
            loadTranscriptAndChapters(ep)
        }
    }

    private fun loadTranscriptAndChapters(episode: EpisodeEntity) {
        transcriptJob?.cancel()
        transcriptJob = viewModelScope.launch {
            if (!episode.transcriptUrl.isNullOrBlank()) {
                _transcriptState.value = UiState.Loading
            } else {
                _transcriptState.value = UiState.Success(emptyList())
            }
            launch {
                if (episode.chaptersUrl.isNullOrBlank()) {
                    _chaptersState.value = emptyList()
                } else {
                    try {
                        _chaptersState.value = repository.loadChapters(episode)
                    } catch (_: Exception) {
                        _chaptersState.value = emptyList()
                    }
                }
            }
            try {
                var hadSegments = false
                repository.loadTranscriptStream(episode).collect { segments ->
                    if (segments.isNotEmpty() || episode.transcriptUrl.isNullOrBlank()) {
                        hadSegments = true
                        _transcriptState.value = UiState.Success(segments)
                    }
                }
                if (!hadSegments) {
                    _transcriptState.value = UiState.Success(emptyList())
                }
            } catch (e: Exception) {
                if (episode.transcriptUrl.isNullOrBlank()) {
                    _transcriptState.value = UiState.Success(emptyList())
                } else {
                    _transcriptState.value = UiState.Error(e.localizedMessage ?: "Could not load transcript")
                }
            }
        }
    }

    // Modal overlays
    fun openFullPlayer() {
        if (playerState.value.currentEpisode != null) _isFullPlayerOpen.value = true
    }

    fun closeFullPlayer() {
        _isFullPlayerOpen.value = false
    }

    fun openSettings() {
        _isSettingsOpen.value = true
    }

    fun closeSettings() {
        _isSettingsOpen.value = false
        _isAppearanceSettingsOpen.value = false
    }

    fun openAppearanceSettings() {
        _isAppearanceSettingsOpen.value = true
    }

    fun closeAppearanceSettings() {
        _isAppearanceSettingsOpen.value = false
    }

    fun openEpisodeDetail(episode: EpisodeEntity) {
        _selectedEpisodeDetail.value = episode
        if (episode.id == playerState.value.currentEpisode?.id) {
            _episodeDetailChapters.value = _chaptersState.value
            _episodeDetailTranscript.value = (_transcriptState.value as? UiState.Success)?.data.orEmpty()
        } else {
            _episodeDetailChapters.value = emptyList()
            _episodeDetailTranscript.value = emptyList()
            viewModelScope.launch {
                val loadedChapters = if (!episode.chaptersUrl.isNullOrBlank()) {
                    try {
                        repository.loadChapters(episode)
                    } catch (_: Exception) {
                        emptyList()
                    }
                } else {
                    emptyList()
                }
                val loadedTranscript = try {
                    repository.loadTranscript(episode)
                } catch (_: Exception) {
                    emptyList()
                }
                if (_selectedEpisodeDetail.value?.id == episode.id) {
                    _episodeDetailChapters.value = loadedChapters
                    _episodeDetailTranscript.value = loadedTranscript
                }
            }
        }
    }

    fun closeEpisodeDetail() {
        _selectedEpisodeDetail.value = null
    }

    fun seekEpisodeToTimestamp(episode: EpisodeEntity, positionMs: Long) {
        if (playerState.value.currentEpisode?.id == episode.id) {
            playerController.seekTo(positionMs)
            if (!playerState.value.isPlaying) {
                playerController.togglePlayPause()
            }
        } else {
            playerController.playEpisode(episode.copy(positionMs = positionMs), queueEpisodes.value)
        }
    }

    fun openStations() {
        _isStationsOpen.value = true
    }

    fun closeStations() {
        _isStationsOpen.value = false
    }

    fun saveStation(station: StationEntity) {
        viewModelScope.launch {
            repository.saveStation(station)
            _toastMessage.value = "Station \"${station.name}\" saved"
        }
    }

    fun deleteStation(stationId: String) {
        viewModelScope.launch {
            repository.deleteStation(stationId)
            _toastMessage.value = "Station removed"
        }
    }

    fun openStats() {
        _isStatsOpen.value = true
    }

    fun closeStats() {
        _isStatsOpen.value = false
    }

    fun toggleShowNotifications(podcast: PodcastEntity, enabled: Boolean) {
        viewModelScope.launch {
            repository.toggleShowNotifications(podcast.feedUrl, enabled)
            _toastMessage.value = if (enabled) {
                "New episode alerts on for ${podcast.title}"
            } else {
                "New episode alerts muted for ${podcast.title}"
            }
        }
    }

    fun setNewEpisodeNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefs.updateNewEpisodeNotificationsEnabled(enabled)
            _toastMessage.value = if (enabled) {
                "New episode alerts enabled"
            } else {
                "New episode alerts paused"
            }
        }
    }

    fun handleDeepLinkIntent(
        episodeId: String? = null,
        feedUrl: String? = null,
        openPlayer: Boolean = false,
    ) {
        if (openPlayer && playerState.value.currentEpisode != null) {
            _isFullPlayerOpen.value = true
            return
        }
        if (!episodeId.isNullOrBlank()) {
            viewModelScope.launch {
                val ep = repository.getEpisodeById(episodeId)
                if (ep != null) {
                    openEpisodeDetail(ep)
                } else if (!feedUrl.isNullOrBlank()) {
                    openPodcastByFeedUrl(feedUrl)
                }
            }
            return
        }
        if (!feedUrl.isNullOrBlank()) {
            openPodcastByFeedUrl(feedUrl)
        }
    }

    fun consumeToast() {
        _toastMessage.value = null
    }

    fun clearIntroTrimmedBadge() {
        playerController.clearIntroTrimmedBadge()
    }

    // Appearance Preferences mutations
    fun setFullPlayerStyle(style: FullPlayerStyle) = viewModelScope.launch { prefs.updateFullPlayerStyle(style) }
    fun setMiniPlayerStyle(style: MiniPlayerStyle) = viewModelScope.launch { prefs.updateMiniPlayerStyle(style) }
    fun setNavBarStyle(style: NavBarStyle) = viewModelScope.launch { prefs.updateNavBarStyle(style) }
    fun setBlurIntensity(value: Float) = viewModelScope.launch { prefs.updateBlurIntensity(value) }
    fun setRefractionStrength(value: Float) = viewModelScope.launch { prefs.updateRefractionStrength(value) }
    fun setGlassTransparency(value: Float) = viewModelScope.launch { prefs.updateGlassTransparency(value) }
    fun setGlassTint(tint: GlassTintPreset) = viewModelScope.launch { prefs.updateGlassTint(tint) }
    fun setHighlightIntensity(value: Float) = viewModelScope.launch { prefs.updateHighlightIntensity(value) }
    fun setDynamicArtworkColors(enabled: Boolean) = viewModelScope.launch { prefs.updateDynamicArtworkColors(enabled) }
    fun setGradientAnimation(enabled: Boolean) = viewModelScope.launch { prefs.updateGradientAnimation(enabled) }
    fun setGlassQuality(quality: GlassQuality) = viewModelScope.launch { prefs.updateGlassQuality(quality) }
    fun setReduceMotion(enabled: Boolean) = viewModelScope.launch { prefs.updateReduceMotion(enabled) }
    fun setBatterySaver(enabled: Boolean) = viewModelScope.launch { prefs.updateBatterySaver(enabled) }
    fun setSkipSilence(enabled: Boolean) = viewModelScope.launch {
        prefs.updateSkipSilence(enabled)
        playerController.applySkipSilence(enabled)
    }
    fun setSkipBackSeconds(seconds: Int) = viewModelScope.launch {
        prefs.updateSkipBackSeconds(seconds)
        playerController.applySkipIntervals(seconds, appearanceSettings.value.skipForwardSeconds)
    }
    fun setSkipForwardSeconds(seconds: Int) = viewModelScope.launch {
        prefs.updateSkipForwardSeconds(seconds)
        playerController.applySkipIntervals(appearanceSettings.value.skipBackSeconds, seconds)
    }
    fun setAutoRefresh(enabled: Boolean) = viewModelScope.launch { prefs.updateAutoRefresh(enabled) }

    fun setBackgroundSyncEnabled(enabled: Boolean) = viewModelScope.launch {
        prefs.updateBackgroundSyncEnabled(enabled)
        val updated = appearanceSettings.value.copy(backgroundSyncEnabled = enabled)
        SyncScheduler.scheduleOrCancel(getApplication(), updated)
        _toastMessage.value = if (enabled) "Background sync enabled" else "Background sync paused"
    }

    fun setSyncIntervalHours(hours: Int) = viewModelScope.launch {
        prefs.updateSyncIntervalHours(hours)
        val updated = appearanceSettings.value.copy(syncIntervalHours = hours)
        SyncScheduler.scheduleOrCancel(getApplication(), updated)
    }

    fun setAutoDownloadWifiOnly(enabled: Boolean) = viewModelScope.launch {
        prefs.updateAutoDownloadWifiOnly(enabled)
        val updated = appearanceSettings.value.copy(autoDownloadWifiOnly = enabled)
        SyncScheduler.scheduleOrCancel(getApplication(), updated)
        _toastMessage.value = if (enabled) "Auto-download on Wi-Fi enabled" else "Auto-download disabled"
    }

    fun setAutoCleanPlayedDownloads(enabled: Boolean) = viewModelScope.launch {
        prefs.updateAutoCleanPlayedDownloads(enabled)
    }

    fun triggerManualSync() {
        if (_isSyncingNow.value) return
        viewModelScope.launch {
            _isSyncingNow.value = true
            try {
                val settings = appearanceSettings.value
                val unmetered = PodcastSyncWorker.isUnmeteredNetwork(getApplication())
                val result = repository.syncSubscribedFeeds(
                    autoDownloadOnWifi = settings.autoDownloadWifiOnly,
                    autoCleanPlayed = settings.autoCleanPlayedDownloads,
                    isUnmeteredNetwork = unmetered,
                )
                prefs.updateLastSyncTimestamp(System.currentTimeMillis())
                _toastMessage.value = buildString {
                    if (result.feedsChecked == 0) {
                        append("Follow podcasts to sync new episodes")
                    } else {
                        append("Synced ${result.feedsChecked} show(s)")
                        if (result.newEpisodesCount > 0) append(" • ${result.newEpisodesCount} new")
                        if (result.downloadedCount > 0) append(" • ${result.downloadedCount} saved")
                        if (result.cleanedCount > 0) append(" • ${result.cleanedCount} cleaned")
                    }
                }
            } catch (e: Exception) {
                _toastMessage.value = e.localizedMessage ?: "Sync failed"
            } finally {
                _isSyncingNow.value = false
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { prefs.updateThemeMode(mode) }
    fun setAppLanguage(language: AppLanguage) = viewModelScope.launch { prefs.updateAppLanguage(language) }
    fun setSmartRewindEnabled(enabled: Boolean) = viewModelScope.launch {
        prefs.updateSmartRewindEnabled(enabled)
        playerController.setSmartRewindEnabled(enabled)
    }
    fun setAutoPlayNext(enabled: Boolean) = viewModelScope.launch {
        prefs.updateAutoPlayNext(enabled)
        playerController.setAutoPlayNext(enabled)
    }
    fun setAutoRemovePlayedFromQueue(enabled: Boolean) = viewModelScope.launch {
        prefs.updateAutoRemovePlayedFromQueue(enabled)
        playerController.setAutoRemovePlayedFromQueue(enabled)
    }
    fun setOnDeviceTranscriptionEnabled(enabled: Boolean) = viewModelScope.launch {
        prefs.updateOnDeviceTranscriptionEnabled(enabled)
    }
    fun setAudioCrossfadeEnabled(enabled: Boolean) = viewModelScope.launch {
        prefs.updateAudioCrossfadeEnabled(enabled)
    }
    fun setAudioCrossfadeSeconds(seconds: Int) = viewModelScope.launch {
        prefs.updateAudioCrossfadeSeconds(seconds)
    }

    fun importOpmlXml(xml: String) {
        viewModelScope.launch {
            val feeds = PodcastExpansionHelpers.parseOpmlFeeds(xml)
            if (feeds.isEmpty()) {
                _toastMessage.value = "No podcast feeds found in OPML file"
                return@launch
            }
            val imported = repository.importOpmlFeeds(feeds)
            _toastMessage.value = "Imported $imported podcast feed(s)"
        }
    }

    suspend fun buildOpmlXml(): String {
        val shows = repository.getSubscribedPodcastsSnapshot()
        return PodcastExpansionHelpers.buildOpmlXml(shows)
    }

    fun clearListeningStatsAndHistory() {
        viewModelScope.launch {
            repository.clearListeningStatsAndHistory()
            _toastMessage.value = "Listening stats and history cleared"
        }
    }

    fun applyGlassPreset(preset: GlassPreset) = viewModelScope.launch { prefs.applyGlassPreset(preset) }
    fun resetAppearanceDefaults() = viewModelScope.launch { prefs.resetDefaults() }
}
