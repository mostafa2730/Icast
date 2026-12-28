package com.example.data.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "podcasts")
@Immutable
data class PodcastEntity(
    @PrimaryKey val feedUrl: String,
    val title: String,
    val author: String,
    val description: String = "",
    val artworkUrl: String = "",
    val category: String = "",
    val language: String = "",
    val websiteUrl: String = "",
    val isSubscribed: Boolean = false,
    val lastUpdatedMs: Long = System.currentTimeMillis(),
    val episodeCount: Int = 0,
    val explicit: Boolean = false,
)

@Entity(
    tableName = "episodes",
    foreignKeys = [
        ForeignKey(
            entity = PodcastEntity::class,
            parentColumns = ["feedUrl"],
            childColumns = ["podcastFeedUrl"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("podcastFeedUrl"), Index("publishedAtMs")],
)
@Immutable
data class EpisodeEntity(
    @PrimaryKey val id: String,
    val podcastFeedUrl: String,
    val podcastTitle: String,
    val title: String,
    val description: String = "",
    val audioUrl: String,
    val artworkUrl: String = "",
    val publishedAtMs: Long = 0L,
    val durationMs: Long = 0L,
    val fileSizeBytes: Long = 0L,
    val positionMs: Long = 0L,
    val isPlayed: Boolean = false,
    val isFavourite: Boolean = false,
    val localFilePath: String? = null,
    val transcriptUrl: String? = null,
    val transcriptMimeType: String? = null,
    val chaptersUrl: String? = null,
    val explicit: Boolean = false,
    val lastPlayedAtMs: Long = 0L,
    val episodeNumber: Int? = null,
    val seasonNumber: Int? = null,
    val videoUrl: String? = null,
)

@Entity(
    tableName = "queue_items",
    indices = [Index("position")],
)
@Immutable
data class QueueItemEntity(
    @PrimaryKey val episodeId: String,
    val position: Int,
    val addedAtMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "search_history")
@Immutable
data class SearchHistoryEntity(
    @PrimaryKey val query: String,
    val timestampMs: Long = System.currentTimeMillis(),
)

@Immutable
data class TranscriptWord(
    val startMs: Long,
    val endMs: Long,
    val text: String,
)

@Immutable
data class TranscriptSegment(
    val startMs: Long,
    val endMs: Long,
    val text: String,
    val speaker: String? = null,
    val words: List<TranscriptWord> = emptyList(),
)

@Immutable
data class ChapterItem(
    val startMs: Long,
    val title: String,
    val imageUrl: String? = null,
    val url: String? = null,
)

@Immutable
data class AudioOutputDeviceInfo(
    val id: Int,
    val name: String,
    val subtitle: String,
    val type: AudioOutputType,
    val isActive: Boolean,
)

enum class AudioOutputType {
    SPEAKER,
    WIRED_HEADSET,
    BLUETOOTH,
    USB,
    OTHER,
}

@Immutable
data class ExploreCategory(
    val id: String,
    val label: String,
    val searchTerm: String,
    val genreId: Int,
    val accentColor: Color,
    val artworkHint: String,
)

@Entity(
    tableName = "bookmarks",
    indices = [Index("episodeId"), Index("createdAtMs")],
)
@Immutable
data class BookmarkEntity(
    @PrimaryKey val id: String,
    val episodeId: String,
    val podcastFeedUrl: String,
    val podcastTitle: String,
    val episodeTitle: String,
    val artworkUrl: String = "",
    val positionMs: Long,
    val note: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "podcast_settings")
@Immutable
data class PodcastSettingsEntity(
    @PrimaryKey val feedUrl: String,
    val customSpeed: Float? = null,
    val skipIntroSec: Int = 0,
    val skipOutroSec: Int = 0,
    val voiceBoostEnabled: Boolean = false,
    val notifyNewEpisodes: Boolean = true,
)

@Entity(tableName = "stations")
@Immutable
data class StationEntity(
    @PrimaryKey val id: String,
    val name: String,
    val iconKey: String = "podcasts",
    val isBuiltIn: Boolean = false,
    val includedFeedUrlsCsv: String = "",
    val maxDurationSeconds: Int = 0,
    val unplayedOnly: Boolean = false,
    val downloadedOnly: Boolean = false,
    val sortOrder: String = "NEWEST",
    val createdAtMs: Long = System.currentTimeMillis(),
) {
    val includedFeedUrls: Set<String>
        get() = includedFeedUrlsCsv
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
}

@Entity(tableName = "daily_listening_stats")
@Immutable
data class DailyListeningStatEntity(
    @PrimaryKey val dateKey: String,
    val secondsListened: Long = 0L,
    val effectiveMediaSeconds: Long = 0L,
    val episodesCompleted: Int = 0,
)

@Entity(tableName = "show_listening_stats")
@Immutable
data class ShowListeningStatEntity(
    @PrimaryKey val feedUrl: String,
    val title: String,
    val artworkUrl: String = "",
    val secondsListened: Long = 0L,
    val episodesCompleted: Int = 0,
    val lastListenedAtMs: Long = 0L,
)

@Immutable
data class TimestampSpan(
    val startChar: Int,
    val endChar: Int,
    val positionMs: Long,
    val displayText: String,
)

@Immutable
data class DailyStatPoint(
    val dateKey: String,
    val dayLabel: String,
    val minutesListened: Int,
    val episodesCompleted: Int,
    val isToday: Boolean,
)

@Immutable
data class PodcastShowStat(
    val feedUrl: String,
    val title: String,
    val artworkUrl: String,
    val minutesListened: Long,
    val episodesTouched: Int,
)

@Immutable
data class ListeningInsights(
    val totalMinutesListened: Long = 0L,
    val completedEpisodes: Int = 0,
    val inProgressEpisodes: Int = 0,
    val bookmarksCount: Int = 0,
    val topShows: List<PodcastShowStat> = emptyList(),
)

@Immutable
data class StatsDashboardState(
    val totalMinutesListened: Long = 0L,
    val weeklyMinutes: Int = 0,
    val monthlyMinutes: Int = 0,
    val currentStreakDays: Int = 0,
    val completedEpisodes: Int = 0,
    val inProgressEpisodes: Int = 0,
    val completionRatePercent: Int = 0,
    val bookmarksCount: Int = 0,
    val timeSavedMinutes: Long = 0L,
    val weeklyPoints: List<DailyStatPoint> = emptyList(),
    val topShows: List<PodcastShowStat> = emptyList(),
)

@Entity(tableName = "cached_transcripts")
@Immutable
data class CachedTranscriptEntity(
    @PrimaryKey val episodeId: String,
    val podcastFeedUrl: String,
    val episodeTitle: String,
    val podcastTitle: String,
    val source: String = "RSS",
    val plainText: String = "",
    val segmentsJson: String = "[]",
    val updatedAtMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "playback_presets")
@Immutable
data class PlaybackPresetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val speed: Float = 1.0f,
    val eqPresetName: String = "FLAT",
    val loudnessBoostMb: Int = 0,
    val skipSilence: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis(),
)

@Immutable
data class TranscriptSearchHit(
    val episodeId: String,
    val episodeTitle: String,
    val podcastTitle: String,
    val podcastFeedUrl: String,
    val snippet: String,
    val positionMs: Long,
    val source: String = "RSS",
)

@Immutable
data class OpmlFeedItem(
    val title: String,
    val feedUrl: String,
    val websiteUrl: String = "",
)

@Immutable
data class StorageSummary(
    val totalBytes: Long = 0L,
    val downloadedCount: Int = 0,
    val playedDownloadedBytes: Long = 0L,
    val playedDownloadedCount: Int = 0,
)

enum class AppTab(val label: String) {
    HOME("Home"),
    EXPLORE("Explore"),
    LIBRARY("Library"),
    SEARCH("Search"),
}

enum class LibrarySection(val label: String) {
    SUBSCRIPTIONS("Subscriptions"),
    EPISODES("Episodes"),
    STATIONS("Stations"),
    BOOKMARKS("Bookmarks"),
    DOWNLOADS("Downloads"),
    HISTORY("History"),
    FAVOURITES("Favourites"),
}

enum class SmartEpisodeFilter(val label: String) {
    ALL("All"),
    UNPLAYED("Unplayed"),
    IN_PROGRESS("In Progress"),
    SHORT("Short < 20m"),
}

enum class EpisodeSortOption(val label: String) {
    NEWEST("Newest"),
    OLDEST("Oldest"),
    SHORTEST("Shortest"),
    LONGEST("Longest"),
    TITLE("Title"),
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
