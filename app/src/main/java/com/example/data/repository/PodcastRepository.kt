package com.example.data.repository

import com.example.data.local.IcastsDao
import com.example.data.model.BookmarkEntity
import com.example.data.model.CachedTranscriptEntity
import com.example.data.model.ChapterItem
import com.example.data.model.DailyListeningStatEntity
import com.example.data.model.EpisodeEntity
import com.example.data.model.ExploreCategory
import com.example.data.model.OpmlFeedItem
import com.example.data.model.PlaybackPresetEntity
import com.example.data.model.PodcastEntity
import com.example.data.model.PodcastExpansionHelpers
import com.example.data.model.PodcastSettingsEntity
import com.example.data.model.SearchHistoryEntity
import com.example.data.model.ShowListeningStatEntity
import com.example.data.model.StationEntity
import com.example.data.model.TranscriptSearchHit
import com.example.data.model.TranscriptSegment
import com.example.data.remote.ItunesApiService
import com.example.data.remote.ItunesPodcastDto
import com.example.data.remote.ParsedFeed
import com.example.data.remote.PodcastDownloader
import com.example.data.remote.RssFeedParser
import com.example.data.remote.TranscriptAndChaptersFetcher
import com.example.ui.theme.CategoryArabic
import com.example.ui.theme.CategoryBusiness
import com.example.ui.theme.CategoryComedy
import com.example.ui.theme.CategoryCulture
import com.example.ui.theme.CategoryHealth
import com.example.ui.theme.CategoryHistory
import com.example.ui.theme.CategoryNews
import com.example.ui.theme.CategoryScience
import com.example.ui.theme.CategoryTech
import com.example.ui.theme.CategoryTrueCrime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

data class SyncResult(
    val feedsChecked: Int = 0,
    val newEpisodesCount: Int = 0,
    val notifiableNewCount: Int = 0,
    val downloadedCount: Int = 0,
    val cleanedCount: Int = 0,
    val newestEpisodeId: String? = null,
    val newestFeedUrl: String? = null,
    val newestEpisodeTitle: String? = null,
    val newestPodcastTitle: String? = null,
)

class PodcastRepository(
    private val dao: IcastsDao,
    private val api: ItunesApiService,
    private val rssParser: RssFeedParser,
    private val transcriptFetcher: TranscriptAndChaptersFetcher,
    private val downloader: PodcastDownloader,
) {
    val subscribedPodcasts: Flow<List<PodcastEntity>> = dao.observeSubscribedPodcasts()
    val subscribedEpisodes: Flow<List<EpisodeEntity>> = dao.observeSubscribedEpisodes()
    val continueListening: Flow<List<EpisodeEntity>> = dao.observeContinueListening()
    val history: Flow<List<EpisodeEntity>> = dao.observeHistory()
    val downloads: Flow<List<EpisodeEntity>> = dao.observeDownloads()
    val favourites: Flow<List<EpisodeEntity>> = dao.observeFavourites()
    val queueEpisodes: Flow<List<EpisodeEntity>> = dao.observeQueueEpisodes()
    val searchHistory: Flow<List<SearchHistoryEntity>> = dao.observeSearchHistory()
    val bookmarks: Flow<List<BookmarkEntity>> = dao.observeAllBookmarks()
    val allPodcastSettings: Flow<List<PodcastSettingsEntity>> = dao.observeAllPodcastSettings()
    val playedAndHistoryEpisodes: Flow<List<EpisodeEntity>> = dao.observePlayedAndHistoryEpisodes()
    val stations: Flow<List<StationEntity>> = dao.observeStations()
    val dailyListeningStats: Flow<List<DailyListeningStatEntity>> = dao.observeDailyListeningStats()
    val showListeningStats: Flow<List<ShowListeningStatEntity>> = dao.observeShowListeningStats()
    val playbackPresets: Flow<List<PlaybackPresetEntity>> = dao.observePlaybackPresets()

    fun exploreCategories(): List<ExploreCategory> = listOf(
        ExploreCategory("tech", "Technology", "technology", 1318, CategoryTech, "Tech"),
        ExploreCategory("news", "News", "news", 1489, CategoryNews, "News"),
        ExploreCategory("science", "Science", "science", 1533, CategoryScience, "Science"),
        ExploreCategory("business", "Business", "business", 1321, CategoryBusiness, "Biz"),
        ExploreCategory("culture", "Society & Culture", "culture", 1324, CategoryCulture, "Culture"),
        ExploreCategory("comedy", "Comedy", "comedy", 1303, CategoryComedy, "Comedy"),
        ExploreCategory("history", "History", "history", 1487, CategoryHistory, "History"),
        ExploreCategory("health", "Health & Fitness", "health", 1512, CategoryHealth, "Health"),
        ExploreCategory("crime", "True Crime", "true crime", 1488, CategoryTrueCrime, "Crime"),
        ExploreCategory("arabic", "Arabic", "بودكاست عربي", 1324, CategoryArabic, "AR"),
    )

    fun observePodcast(feedUrl: String): Flow<PodcastEntity?> = dao.observePodcast(feedUrl)
    fun observeEpisodesForPodcast(feedUrl: String): Flow<List<EpisodeEntity>> =
        dao.observeEpisodesForPodcast(feedUrl)
    fun searchLocalEpisodes(query: String): Flow<List<EpisodeEntity>> =
        dao.searchLocalEpisodes(query)

    suspend fun searchRemotePodcasts(query: String): List<PodcastEntity> {
        val response = api.searchPodcasts(term = query.trim(), limit = 25)
        return response.results.mapNotNull { it.toPodcastEntity() }
    }

    suspend fun fetchTopPodcasts(country: String = "us", genreId: Int? = null, limit: Int = 20): List<PodcastEntity> {
        val rssResponse = if (genreId != null) {
            api.topPodcastsByGenre(country = country, limit = limit, genre = genreId)
        } else {
            api.topPodcasts(country = country, limit = limit)
        }
        val ids = rssResponse.feed?.entry
            ?.mapNotNull { it.id?.attributes?.id }
            ?.take(20)
            .orEmpty()
        if (ids.isEmpty()) return emptyList()
        val lookup = api.lookupPodcasts(ids.joinToString(","))
        return lookup.results.mapNotNull { it.toPodcastEntity() }
    }

    suspend fun loadAndCacheFeed(feedUrl: String, forceSubscribe: Boolean? = null): ParsedFeed {
        val parsed = rssParser.fetchAndParse(feedUrl)
        val existing = dao.getPodcast(feedUrl)
        val mergedPodcast = parsed.podcast.copy(
            isSubscribed = forceSubscribe ?: existing?.isSubscribed ?: false,
            artworkUrl = parsed.podcast.artworkUrl.ifBlank { existing?.artworkUrl.orEmpty() },
        )
        dao.upsertPodcast(mergedPodcast)
        dao.insertEpisodesIgnore(parsed.episodes)
        return parsed.copy(podcast = mergedPodcast)
    }

    suspend fun subscribe(podcast: PodcastEntity) {
        val existing = dao.getPodcast(podcast.feedUrl)
        if (existing == null) {
            dao.upsertPodcast(podcast.copy(isSubscribed = true, lastUpdatedMs = System.currentTimeMillis()))
        } else {
            dao.setSubscribed(podcast.feedUrl, true)
        }
        try {
            loadAndCacheFeed(podcast.feedUrl, forceSubscribe = true)
        } catch (_: Exception) {
            // Keep subscription even if feed fetch transiently fails
        }
    }

    suspend fun unsubscribe(feedUrl: String) {
        dao.setSubscribed(feedUrl, false)
    }

    suspend fun saveSearchQuery(query: String) {
        val trimmed = query.trim()
        if (trimmed.isNotEmpty()) {
            dao.upsertSearchQuery(SearchHistoryEntity(query = trimmed, timestampMs = System.currentTimeMillis()))
        }
    }

    suspend fun deleteSearchQuery(query: String) = dao.deleteSearchQuery(query)
    suspend fun clearSearchHistory() = dao.clearSearchHistory()

    suspend fun updatePlaybackProgress(episodeId: String, positionMs: Long, durationMs: Long) {
        dao.updateProgress(episodeId, positionMs, durationMs, System.currentTimeMillis())
    }

    suspend fun setPlayed(episodeId: String, played: Boolean) = dao.setPlayed(episodeId, played)
    suspend fun setFavourite(episodeId: String, favourite: Boolean) = dao.setFavourite(episodeId, favourite)

    suspend fun addToQueue(episode: EpisodeEntity, playNext: Boolean = false) {
        dao.insertPodcastIfAbsent(
            PodcastEntity(
                feedUrl = episode.podcastFeedUrl,
                title = episode.podcastTitle,
                author = "",
                artworkUrl = episode.artworkUrl,
            )
        )
        dao.upsertEpisode(episode)
        val current = dao.getQueueItems().map { it.episodeId }.toMutableList()
        current.remove(episode.id)
        if (playNext && current.isNotEmpty()) {
            current.add(1.coerceAtMost(current.size), episode.id)
        } else {
            current.add(episode.id)
        }
        dao.replaceQueue(current)
    }

    suspend fun setQueue(episodeIds: List<String>) {
        dao.replaceQueue(episodeIds)
    }

    suspend fun removeFromQueue(episodeId: String) {
        dao.removeQueueItem(episodeId)
    }

    suspend fun restoreQueueItemAt(episode: EpisodeEntity, index: Int) {
        ensureEpisodeCached(episode)
        dao.insertQueueItemAt(episode.id, index)
    }

    suspend fun getLastPlaybackCandidate(): EpisodeEntity? {
        val queued = dao.getQueueItems().firstOrNull()?.let { dao.getEpisode(it.episodeId) }
        return queued ?: dao.getLatestPlayedEpisode()
    }

    suspend fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val items = dao.getQueueItems().map { it.episodeId }.toMutableList()
        if (fromIndex !in items.indices || toIndex !in items.indices || fromIndex == toIndex) return
        val moved = items.removeAt(fromIndex)
        items.add(toIndex, moved)
        dao.replaceQueue(items)
    }

    suspend fun clearQueue() = dao.clearQueue()

    suspend fun downloadEpisode(episode: EpisodeEntity, onProgress: (Float) -> Unit) {
        val result = downloader.downloadEpisode(episode.id, episode.audioUrl, onProgress)
        dao.updateLocalFile(episode.id, result.localPath, result.byteCount)
    }

    suspend fun deleteDownload(episode: EpisodeEntity) {
        downloader.deleteFile(episode.localFilePath)
        dao.updateLocalFile(episode.id, null, 0L)
    }

    suspend fun cleanPlayedDownloads(downloadedEpisodes: List<EpisodeEntity>): Int {
        var removed = 0
        downloadedEpisodes.filter { it.isPlayed && it.localFilePath != null }.forEach { episode ->
            downloader.deleteFile(episode.localFilePath)
            dao.updateLocalFile(episode.id, null, 0L)
            removed++
        }
        return removed
    }

    suspend fun syncSubscribedFeeds(
        autoDownloadOnWifi: Boolean,
        autoCleanPlayed: Boolean,
        isUnmeteredNetwork: Boolean,
    ): SyncResult {
        val subscribed = dao.getSubscribedPodcasts()
        var newEpisodesCount = 0
        var notifiableNewCount = 0
        var downloadedCount = 0
        var newestEpisodeId: String? = null
        var newestFeedUrl: String? = null
        var newestEpisodeTitle: String? = null
        var newestPodcastTitle: String? = null

        subscribed.forEach { podcast ->
            val previousLatestIds = dao.getLatestEpisodesForPodcast(podcast.feedUrl, limit = 5)
                .map { it.id }
                .toSet()
            val showNotifyEnabled = dao.getPodcastSettings(podcast.feedUrl)?.notifyNewEpisodes ?: true
            try {
                val parsed = loadAndCacheFeed(podcast.feedUrl, forceSubscribe = true)
                val freshEpisodes = parsed.episodes.filter { it.id !in previousLatestIds }
                if (freshEpisodes.isNotEmpty()) {
                    newEpisodesCount += freshEpisodes.size
                    if (showNotifyEnabled) {
                        notifiableNewCount += freshEpisodes.size
                        if (newestEpisodeTitle == null) {
                            val newest = freshEpisodes.maxByOrNull { it.publishedAtMs } ?: freshEpisodes.first()
                            newestEpisodeId = newest.id
                            newestFeedUrl = newest.podcastFeedUrl
                            newestEpisodeTitle = newest.title
                            newestPodcastTitle = newest.podcastTitle
                        }
                    }
                }
                if (autoDownloadOnWifi && isUnmeteredNetwork) {
                    val latest = dao.getLatestEpisodesForPodcast(podcast.feedUrl, limit = 1).firstOrNull()
                    if (latest != null && !latest.isPlayed && latest.localFilePath == null && latest.audioUrl.isNotBlank()) {
                        try {
                            downloadEpisode(latest) {}
                            downloadedCount++
                        } catch (_: Exception) {
                            // Keep sync resilient when one download fails
                        }
                    }
                }
            } catch (_: Exception) {
                // Skip transiently failing RSS feeds
            }
        }

        val cleanedCount = if (autoCleanPlayed) {
            cleanPlayedDownloads(dao.getDownloadedEpisodes())
        } else {
            0
        }

        return SyncResult(
            feedsChecked = subscribed.size,
            newEpisodesCount = newEpisodesCount,
            notifiableNewCount = notifiableNewCount,
            downloadedCount = downloadedCount,
            cleanedCount = cleanedCount,
            newestEpisodeId = newestEpisodeId,
            newestFeedUrl = newestFeedUrl,
            newestEpisodeTitle = newestEpisodeTitle,
            newestPodcastTitle = newestPodcastTitle,
        )
    }

    // Bookmarks
    fun observeBookmarksForEpisode(episodeId: String): Flow<List<BookmarkEntity>> =
        dao.observeBookmarksForEpisode(episodeId)

    suspend fun addBookmark(episode: EpisodeEntity, positionMs: Long, note: String = ""): BookmarkEntity {
        ensureEpisodeCached(episode)
        val item = BookmarkEntity(
            id = "${episode.id}_${System.currentTimeMillis()}",
            episodeId = episode.id,
            podcastFeedUrl = episode.podcastFeedUrl,
            podcastTitle = episode.podcastTitle,
            episodeTitle = episode.title,
            artworkUrl = episode.artworkUrl,
            positionMs = positionMs.coerceAtLeast(0L),
            note = note.trim(),
            createdAtMs = System.currentTimeMillis(),
        )
        dao.upsertBookmark(item)
        return item
    }

    suspend fun updateBookmarkNote(bookmarkId: String, note: String) {
        dao.updateBookmarkNote(bookmarkId, note.trim())
    }

    suspend fun deleteBookmark(bookmarkId: String) {
        dao.deleteBookmark(bookmarkId)
    }

    // Per-podcast settings
    fun observePodcastSettings(feedUrl: String): Flow<PodcastSettingsEntity?> =
        dao.observePodcastSettings(feedUrl)

    suspend fun getPodcastSettings(feedUrl: String): PodcastSettingsEntity? =
        dao.getPodcastSettings(feedUrl)

    suspend fun savePodcastSettings(settings: PodcastSettingsEntity) {
        dao.upsertPodcastSettings(settings)
    }

    suspend fun toggleShowNotifications(feedUrl: String, enabled: Boolean) {
        val existing = dao.getPodcastSettings(feedUrl) ?: PodcastSettingsEntity(feedUrl = feedUrl)
        dao.upsertPodcastSettings(existing.copy(notifyNewEpisodes = enabled))
    }

    // Custom Stations
    suspend fun saveStation(station: StationEntity) {
        dao.upsertStation(station)
    }

    suspend fun deleteStation(stationId: String) {
        dao.deleteStation(stationId)
    }

    // Real runtime listening telemetry
    suspend fun recordListeningProgress(
        episode: EpisodeEntity,
        wallSeconds: Long,
        mediaSeconds: Long,
        completedDelta: Int = 0,
    ) {
        if (wallSeconds <= 0L && mediaSeconds <= 0L && completedDelta <= 0) return
        val now = System.currentTimeMillis()
        val key = PodcastExpansionHelpers.formatDateKey(now)
        dao.addListeningTime(
            dateKey = key,
            wallSeconds = wallSeconds.coerceAtLeast(0L),
            mediaSeconds = mediaSeconds.coerceAtLeast(0L),
            completedDelta = completedDelta.coerceAtLeast(0),
        )
        dao.addShowListeningTime(
            feedUrl = episode.podcastFeedUrl,
            title = episode.podcastTitle,
            artworkUrl = episode.artworkUrl,
            wallSeconds = wallSeconds.coerceAtLeast(0L),
            completedDelta = completedDelta.coerceAtLeast(0),
            nowMs = now,
        )
    }

    suspend fun getEpisodeById(episodeId: String): EpisodeEntity? = dao.getEpisode(episodeId)

    suspend fun loadTranscript(episode: EpisodeEntity): List<TranscriptSegment> {
        val cached = dao.getCachedTranscript(episode.id)
        if (cached != null) {
            val decoded = PodcastExpansionHelpers.decodeTranscriptSegments(cached.segmentsJson)
            if (decoded.isNotEmpty()) return decoded
        }
        val url = episode.transcriptUrl ?: return emptyList()
        val fetched = transcriptFetcher.fetchTranscript(url, episode.transcriptMimeType)
        if (fetched.isNotEmpty()) {
            saveTranscriptCache(episode, fetched, source = "RSS")
        }
        return fetched
    }

    fun loadTranscriptStream(episode: EpisodeEntity): Flow<List<TranscriptSegment>> = flow {
        val cached = dao.getCachedTranscript(episode.id)
        if (cached != null) {
            val decoded = PodcastExpansionHelpers.decodeTranscriptSegments(cached.segmentsJson)
            if (decoded.isNotEmpty()) {
                emit(decoded)
                return@flow
            }
        }
        val url = episode.transcriptUrl
        if (url.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        var latest: List<TranscriptSegment> = emptyList()
        transcriptFetcher.fetchTranscriptStream(url, episode.transcriptMimeType).collect { partial ->
            latest = partial
            emit(partial)
        }
        if (latest.isNotEmpty()) {
            saveTranscriptCache(episode, latest, source = "RSS")
        }
    }

    suspend fun saveTranscriptCache(
        episode: EpisodeEntity,
        segments: List<TranscriptSegment>,
        source: String = "RSS",
    ) {
        if (segments.isEmpty()) return
        dao.upsertCachedTranscript(
            CachedTranscriptEntity(
                episodeId = episode.id,
                podcastFeedUrl = episode.podcastFeedUrl,
                episodeTitle = episode.title,
                podcastTitle = episode.podcastTitle,
                source = source,
                plainText = segments.joinToString("\n") { it.text },
                segmentsJson = PodcastExpansionHelpers.encodeTranscriptSegments(segments),
                updatedAtMs = System.currentTimeMillis(),
            )
        )
    }

    fun searchTranscriptHits(query: String): Flow<List<TranscriptSearchHit>> {
        val trimmed = query.trim()
        return dao.searchCachedTranscripts(trimmed).map { list ->
            list.mapNotNull { entity ->
                val segments = PodcastExpansionHelpers.decodeTranscriptSegments(entity.segmentsJson)
                val matched = segments.firstOrNull { it.text.contains(trimmed, ignoreCase = true) }
                    ?: segments.firstOrNull()
                if (matched == null && !entity.episodeTitle.contains(trimmed, ignoreCase = true)) {
                    null
                } else {
                    TranscriptSearchHit(
                        episodeId = entity.episodeId,
                        episodeTitle = entity.episodeTitle,
                        podcastTitle = entity.podcastTitle,
                        podcastFeedUrl = entity.podcastFeedUrl,
                        snippet = matched?.text ?: entity.plainText.take(140),
                        positionMs = matched?.startMs ?: 0L,
                        source = entity.source,
                    )
                }
            }
        }
    }

    fun searchBookmarks(query: String): Flow<List<BookmarkEntity>> = dao.searchBookmarks(query.trim())

    suspend fun savePlaybackPreset(preset: PlaybackPresetEntity) {
        dao.upsertPlaybackPreset(preset)
    }

    suspend fun deletePlaybackPreset(presetId: String) {
        dao.deletePlaybackPreset(presetId)
    }

    suspend fun setPlayedBatch(episodeIds: List<String>, played: Boolean) {
        if (episodeIds.isEmpty()) return
        dao.setPlayedBatch(episodeIds, played)
    }

    suspend fun addBatchToQueue(episodes: List<EpisodeEntity>) {
        if (episodes.isEmpty()) return
        val existing = dao.getQueueItems().map { it.episodeId }.toMutableList()
        episodes.forEach { ep ->
            ensureEpisodeCached(ep)
            if (ep.id !in existing) existing.add(ep.id)
        }
        dao.replaceQueue(existing)
    }

    suspend fun addBatchToStation(stationId: String, feedUrls: Set<String>) {
        if (feedUrls.isEmpty()) return
        val stations = dao.getStations()
        val station = stations.find { it.id == stationId } ?: return
        val mergedFeeds = (station.includedFeedUrls + feedUrls).joinToString(",")
        dao.upsertStation(station.copy(includedFeedUrlsCsv = mergedFeeds))
    }

    suspend fun deleteDownloadsBatch(episodes: List<EpisodeEntity>): Int {
        if (episodes.isEmpty()) return 0
        val ids = mutableListOf<String>()
        episodes.forEach { ep ->
            if (!ep.localFilePath.isNullOrBlank()) {
                downloader.deleteFile(ep.localFilePath)
                ids.add(ep.id)
            }
        }
        if (ids.isNotEmpty()) dao.clearLocalFilesBatch(ids)
        return ids.size
    }

    suspend fun getSubscribedPodcastsSnapshot(): List<PodcastEntity> = dao.getSubscribedPodcasts()

    suspend fun importOpmlFeeds(items: List<OpmlFeedItem>): Int {
        var imported = 0
        items.forEach { item ->
            val feedUrl = item.feedUrl.trim()
            if (feedUrl.startsWith("http://", true) || feedUrl.startsWith("https://", true)) {
                val existing = dao.getPodcast(feedUrl)
                if (existing == null) {
                    dao.upsertPodcast(
                        PodcastEntity(
                            feedUrl = feedUrl,
                            title = item.title.ifBlank { feedUrl },
                            author = "",
                            websiteUrl = item.websiteUrl,
                            isSubscribed = true,
                            lastUpdatedMs = System.currentTimeMillis(),
                        )
                    )
                } else {
                    dao.setSubscribed(feedUrl, true)
                }
                try {
                    loadAndCacheFeed(feedUrl, forceSubscribe = true)
                } catch (_: Exception) {
                }
                imported++
            }
        }
        return imported
    }

    suspend fun clearListeningStatsAndHistory() {
        dao.clearListeningStatsAndHistory()
    }

    suspend fun loadChapters(episode: EpisodeEntity): List<ChapterItem> {
        val url = episode.chaptersUrl ?: return emptyList()
        return transcriptFetcher.fetchChapters(url)
    }

    suspend fun ensureEpisodeCached(episode: EpisodeEntity) {
        dao.insertPodcastIfAbsent(
            PodcastEntity(
                feedUrl = episode.podcastFeedUrl,
                title = episode.podcastTitle,
                author = "",
                artworkUrl = episode.artworkUrl,
            )
        )
        if (dao.getEpisode(episode.id) == null) {
            dao.upsertEpisode(episode)
        }
    }

    private fun ItunesPodcastDto.toPodcastEntity(): PodcastEntity? {
        val rss = feedUrl?.takeIf { it.isNotBlank() } ?: return null
        val name = collectionName ?: trackName ?: return null
        return PodcastEntity(
            feedUrl = rss,
            title = name,
            author = artistName.orEmpty(),
            artworkUrl = artworkUrl600 ?: artworkUrl100.orEmpty(),
            category = primaryGenreName.orEmpty(),
            episodeCount = trackCount ?: 0,
            explicit = collectionExplicitness.equals("explicit", ignoreCase = true),
            websiteUrl = trackViewUrl.orEmpty(),
        )
    }
}
