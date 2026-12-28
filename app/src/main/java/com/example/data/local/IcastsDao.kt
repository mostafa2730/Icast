package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.data.model.BookmarkEntity
import com.example.data.model.CachedTranscriptEntity
import com.example.data.model.DailyListeningStatEntity
import com.example.data.model.EpisodeEntity
import com.example.data.model.PlaybackPresetEntity
import com.example.data.model.PodcastEntity
import com.example.data.model.PodcastSettingsEntity
import com.example.data.model.QueueItemEntity
import com.example.data.model.SearchHistoryEntity
import com.example.data.model.ShowListeningStatEntity
import com.example.data.model.StationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface IcastsDao {

    // Podcasts
    @Query("SELECT * FROM podcasts WHERE isSubscribed = 1 ORDER BY lastUpdatedMs DESC")
    fun observeSubscribedPodcasts(): Flow<List<PodcastEntity>>

    @Query("SELECT * FROM podcasts WHERE isSubscribed = 1 ORDER BY lastUpdatedMs DESC")
    suspend fun getSubscribedPodcasts(): List<PodcastEntity>

    @Query("SELECT * FROM podcasts ORDER BY lastUpdatedMs DESC")
    fun observeAllPodcasts(): Flow<List<PodcastEntity>>

    @Query("SELECT * FROM podcasts WHERE feedUrl = :feedUrl LIMIT 1")
    fun observePodcast(feedUrl: String): Flow<PodcastEntity?>

    @Query("SELECT * FROM podcasts WHERE feedUrl = :feedUrl LIMIT 1")
    suspend fun getPodcast(feedUrl: String): PodcastEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPodcast(podcast: PodcastEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPodcastIfAbsent(podcast: PodcastEntity)

    @Query("UPDATE podcasts SET isSubscribed = :subscribed, lastUpdatedMs = :updatedAt WHERE feedUrl = :feedUrl")
    suspend fun setSubscribed(feedUrl: String, subscribed: Boolean, updatedAt: Long = System.currentTimeMillis())

    // Episodes
    @Query("SELECT * FROM episodes WHERE podcastFeedUrl = :feedUrl ORDER BY publishedAtMs DESC")
    fun observeEpisodesForPodcast(feedUrl: String): Flow<List<EpisodeEntity>>

    @Query(
        """
        SELECT e.* FROM episodes e
        INNER JOIN podcasts p ON e.podcastFeedUrl = p.feedUrl
        WHERE p.isSubscribed = 1
        ORDER BY e.publishedAtMs DESC
        LIMIT :limit
        """
    )
    fun observeSubscribedEpisodes(limit: Int = 100): Flow<List<EpisodeEntity>>

    @Query("SELECT * FROM episodes WHERE lastPlayedAtMs > 0 AND isPlayed = 0 ORDER BY lastPlayedAtMs DESC LIMIT 20")
    fun observeContinueListening(): Flow<List<EpisodeEntity>>

    @Query("SELECT * FROM episodes WHERE lastPlayedAtMs > 0 ORDER BY lastPlayedAtMs DESC LIMIT 100")
    fun observeHistory(): Flow<List<EpisodeEntity>>

    @Query("SELECT * FROM episodes WHERE lastPlayedAtMs > 0 ORDER BY lastPlayedAtMs DESC LIMIT 1")
    suspend fun getLatestPlayedEpisode(): EpisodeEntity?

    @Query("SELECT * FROM episodes WHERE podcastFeedUrl = :feedUrl ORDER BY publishedAtMs DESC LIMIT :limit")
    suspend fun getLatestEpisodesForPodcast(feedUrl: String, limit: Int = 1): List<EpisodeEntity>

    @Query("SELECT * FROM episodes WHERE localFilePath IS NOT NULL ORDER BY publishedAtMs DESC")
    fun observeDownloads(): Flow<List<EpisodeEntity>>

    @Query("SELECT * FROM episodes WHERE localFilePath IS NOT NULL ORDER BY publishedAtMs DESC")
    suspend fun getDownloadedEpisodes(): List<EpisodeEntity>

    @Query("SELECT * FROM episodes WHERE isFavourite = 1 ORDER BY publishedAtMs DESC")
    fun observeFavourites(): Flow<List<EpisodeEntity>>

    @Query(
        """
        SELECT * FROM episodes
        WHERE title LIKE '%' || :query || '%' OR podcastTitle LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%'
        ORDER BY publishedAtMs DESC
        LIMIT 60
        """
    )
    fun searchLocalEpisodes(query: String): Flow<List<EpisodeEntity>>

    @Query("SELECT * FROM episodes WHERE id = :episodeId LIMIT 1")
    suspend fun getEpisode(episodeId: String): EpisodeEntity?

    @Query("SELECT * FROM episodes WHERE id = :episodeId LIMIT 1")
    fun observeEpisode(episodeId: String): Flow<EpisodeEntity?>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEpisodesIgnore(episodes: List<EpisodeEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEpisode(episode: EpisodeEntity)

    @Query("UPDATE episodes SET positionMs = :positionMs, lastPlayedAtMs = :playedAtMs, durationMs = CASE WHEN :durationMs > 0 THEN :durationMs ELSE durationMs END WHERE id = :episodeId")
    suspend fun updateProgress(episodeId: String, positionMs: Long, durationMs: Long, playedAtMs: Long)

    @Query("UPDATE episodes SET isPlayed = :played, positionMs = CASE WHEN :played = 1 THEN 0 ELSE positionMs END WHERE id = :episodeId")
    suspend fun setPlayed(episodeId: String, played: Boolean)

    @Query("UPDATE episodes SET isFavourite = :favourite WHERE id = :episodeId")
    suspend fun setFavourite(episodeId: String, favourite: Boolean)

    @Query("UPDATE episodes SET localFilePath = :path, fileSizeBytes = CASE WHEN :sizeBytes > 0 THEN :sizeBytes ELSE fileSizeBytes END WHERE id = :episodeId")
    suspend fun updateLocalFile(episodeId: String, path: String?, sizeBytes: Long)

    @Query("UPDATE episodes SET isPlayed = :played, positionMs = CASE WHEN :played = 1 THEN 0 ELSE positionMs END WHERE id IN (:episodeIds)")
    suspend fun setPlayedBatch(episodeIds: List<String>, played: Boolean)

    @Query("UPDATE episodes SET localFilePath = NULL, fileSizeBytes = 0 WHERE id IN (:episodeIds)")
    suspend fun clearLocalFilesBatch(episodeIds: List<String>)

    // Queue
    @Query(
        """
        SELECT e.* FROM episodes e
        INNER JOIN queue_items q ON e.id = q.episodeId
        ORDER BY q.position ASC
        """
    )
    fun observeQueueEpisodes(): Flow<List<EpisodeEntity>>

    @Query("SELECT * FROM queue_items ORDER BY position ASC")
    suspend fun getQueueItems(): List<QueueItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQueueItems(items: List<QueueItemEntity>)

    @Query("DELETE FROM queue_items WHERE episodeId = :episodeId")
    suspend fun removeQueueItem(episodeId: String)

    @Query("DELETE FROM queue_items")
    suspend fun clearQueue()

    @Transaction
    suspend fun replaceQueue(episodeIds: List<String>) {
        clearQueue()
        val now = System.currentTimeMillis()
        upsertQueueItems(
            episodeIds.distinct().mapIndexed { index, id ->
                QueueItemEntity(episodeId = id, position = index, addedAtMs = now + index)
            }
        )
    }

    @Transaction
    suspend fun insertQueueItemAt(episodeId: String, index: Int) {
        val current = getQueueItems().map { it.episodeId }.filter { it != episodeId }.toMutableList()
        val safeIdx = index.coerceIn(0, current.size)
        current.add(safeIdx, episodeId)
        replaceQueue(current)
    }

    // Search History
    @Query("SELECT * FROM search_history ORDER BY timestampMs DESC LIMIT 12")
    fun observeSearchHistory(): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSearchQuery(item: SearchHistoryEntity)

    @Query("DELETE FROM search_history WHERE query = :query")
    suspend fun deleteSearchQuery(query: String)

    @Query("DELETE FROM search_history")
    suspend fun clearSearchHistory()

    // Bookmarks
    @Query("SELECT * FROM bookmarks ORDER BY createdAtMs DESC")
    fun observeAllBookmarks(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks WHERE episodeId = :episodeId ORDER BY positionMs ASC")
    fun observeBookmarksForEpisode(episodeId: String): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmark(bookmark: BookmarkEntity)

    @Query("UPDATE bookmarks SET note = :note WHERE id = :bookmarkId")
    suspend fun updateBookmarkNote(bookmarkId: String, note: String)

    @Query("DELETE FROM bookmarks WHERE id = :bookmarkId")
    suspend fun deleteBookmark(bookmarkId: String)

    @Query(
        """
        SELECT * FROM bookmarks
        WHERE note LIKE '%' || :query || '%' OR episodeTitle LIKE '%' || :query || '%' OR podcastTitle LIKE '%' || :query || '%'
        ORDER BY createdAtMs DESC
        LIMIT 30
        """
    )
    fun searchBookmarks(query: String): Flow<List<BookmarkEntity>>

    // Per-podcast settings
    @Query("SELECT * FROM podcast_settings WHERE feedUrl = :feedUrl LIMIT 1")
    fun observePodcastSettings(feedUrl: String): Flow<PodcastSettingsEntity?>

    @Query("SELECT * FROM podcast_settings WHERE feedUrl = :feedUrl LIMIT 1")
    suspend fun getPodcastSettings(feedUrl: String): PodcastSettingsEntity?

    @Query("SELECT * FROM podcast_settings")
    fun observeAllPodcastSettings(): Flow<List<PodcastSettingsEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPodcastSettings(settings: PodcastSettingsEntity)

    // Insights / all played or touched episodes
    @Query("SELECT * FROM episodes WHERE lastPlayedAtMs > 0 OR isPlayed = 1 ORDER BY lastPlayedAtMs DESC")
    fun observePlayedAndHistoryEpisodes(): Flow<List<EpisodeEntity>>

    // Custom Stations
    @Query("SELECT * FROM stations ORDER BY createdAtMs ASC")
    fun observeStations(): Flow<List<StationEntity>>

    @Query("SELECT * FROM stations ORDER BY createdAtMs ASC")
    suspend fun getStations(): List<StationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStation(station: StationEntity)

    @Query("DELETE FROM stations WHERE id = :stationId AND isBuiltIn = 0")
    suspend fun deleteStation(stationId: String)

    // Daily listening telemetry
    @Query("SELECT * FROM daily_listening_stats ORDER BY dateKey DESC LIMIT 90")
    fun observeDailyListeningStats(): Flow<List<DailyListeningStatEntity>>

    @Query("SELECT * FROM daily_listening_stats WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getDailyListeningStat(dateKey: String): DailyListeningStatEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyListeningStat(stat: DailyListeningStatEntity)

    @Transaction
    suspend fun addListeningTime(
        dateKey: String,
        wallSeconds: Long,
        mediaSeconds: Long,
        completedDelta: Int = 0,
    ) {
        val prev = getDailyListeningStat(dateKey)
        upsertDailyListeningStat(
            DailyListeningStatEntity(
                dateKey = dateKey,
                secondsListened = (prev?.secondsListened ?: 0L) + wallSeconds.coerceAtLeast(0L),
                effectiveMediaSeconds = (prev?.effectiveMediaSeconds ?: 0L) + mediaSeconds.coerceAtLeast(0L),
                episodesCompleted = (prev?.episodesCompleted ?: 0) + completedDelta.coerceAtLeast(0),
            )
        )
    }

    // Per-show listening telemetry
    @Query("SELECT * FROM show_listening_stats ORDER BY secondsListened DESC LIMIT 20")
    fun observeShowListeningStats(): Flow<List<ShowListeningStatEntity>>

    @Query("SELECT * FROM show_listening_stats WHERE feedUrl = :feedUrl LIMIT 1")
    suspend fun getShowListeningStat(feedUrl: String): ShowListeningStatEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShowListeningStat(stat: ShowListeningStatEntity)

    @Transaction
    suspend fun addShowListeningTime(
        feedUrl: String,
        title: String,
        artworkUrl: String,
        wallSeconds: Long,
        completedDelta: Int = 0,
        nowMs: Long = System.currentTimeMillis(),
    ) {
        if (feedUrl.isBlank()) return
        val prev = getShowListeningStat(feedUrl)
        upsertShowListeningStat(
            ShowListeningStatEntity(
                feedUrl = feedUrl,
                title = title.ifBlank { prev?.title.orEmpty() },
                artworkUrl = artworkUrl.ifBlank { prev?.artworkUrl.orEmpty() },
                secondsListened = (prev?.secondsListened ?: 0L) + wallSeconds.coerceAtLeast(0L),
                episodesCompleted = (prev?.episodesCompleted ?: 0) + completedDelta.coerceAtLeast(0),
                lastListenedAtMs = nowMs,
            )
        )
    }

    // Cached Transcripts
    @Query("SELECT * FROM cached_transcripts WHERE episodeId = :episodeId LIMIT 1")
    suspend fun getCachedTranscript(episodeId: String): CachedTranscriptEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCachedTranscript(transcript: CachedTranscriptEntity)

    @Query(
        """
        SELECT * FROM cached_transcripts
        WHERE plainText LIKE '%' || :query || '%' OR episodeTitle LIKE '%' || :query || '%'
        ORDER BY updatedAtMs DESC
        LIMIT 25
        """
    )
    fun searchCachedTranscripts(query: String): Flow<List<CachedTranscriptEntity>>

    // Playback Presets
    @Query("SELECT * FROM playback_presets ORDER BY createdAtMs ASC")
    fun observePlaybackPresets(): Flow<List<PlaybackPresetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaybackPreset(preset: PlaybackPresetEntity)

    @Query("DELETE FROM playback_presets WHERE id = :presetId")
    suspend fun deletePlaybackPreset(presetId: String)

    // Privacy & Stats Reset
    @Query("DELETE FROM daily_listening_stats")
    suspend fun deleteAllDailyStats()

    @Query("DELETE FROM show_listening_stats")
    suspend fun deleteAllShowStats()

    @Query("UPDATE episodes SET positionMs = 0, lastPlayedAtMs = 0, isPlayed = 0")
    suspend fun resetEpisodePlaybackHistory()

    @Transaction
    suspend fun clearListeningStatsAndHistory() {
        deleteAllDailyStats()
        deleteAllShowStats()
        resetEpisodePlaybackHistory()
    }
}
