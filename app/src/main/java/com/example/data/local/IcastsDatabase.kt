package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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

@Database(
    entities = [
        PodcastEntity::class,
        EpisodeEntity::class,
        QueueItemEntity::class,
        SearchHistoryEntity::class,
        BookmarkEntity::class,
        PodcastSettingsEntity::class,
        StationEntity::class,
        DailyListeningStatEntity::class,
        ShowListeningStatEntity::class,
        CachedTranscriptEntity::class,
        PlaybackPresetEntity::class,
    ],
    version = 5,
    exportSchema = false,
)
abstract class IcastsDatabase : RoomDatabase() {
    abstract fun dao(): IcastsDao

    companion object {
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `bookmarks` (
                        `id` TEXT NOT NULL,
                        `episodeId` TEXT NOT NULL,
                        `podcastFeedUrl` TEXT NOT NULL,
                        `podcastTitle` TEXT NOT NULL,
                        `episodeTitle` TEXT NOT NULL,
                        `artworkUrl` TEXT NOT NULL,
                        `positionMs` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_bookmarks_episodeId` ON `bookmarks` (`episodeId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_bookmarks_createdAtMs` ON `bookmarks` (`createdAtMs`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `podcast_settings` (
                        `feedUrl` TEXT NOT NULL,
                        `customSpeed` REAL,
                        `skipIntroSec` INTEGER NOT NULL,
                        `skipOutroSec` INTEGER NOT NULL,
                        `voiceBoostEnabled` INTEGER NOT NULL,
                        PRIMARY KEY(`feedUrl`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `episodes` ADD COLUMN `videoUrl` TEXT DEFAULT NULL")
            }
        }

        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `podcast_settings` ADD COLUMN `notifyNewEpisodes` INTEGER NOT NULL DEFAULT 1")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `stations` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `iconKey` TEXT NOT NULL,
                        `isBuiltIn` INTEGER NOT NULL,
                        `includedFeedUrlsCsv` TEXT NOT NULL,
                        `maxDurationSeconds` INTEGER NOT NULL,
                        `unplayedOnly` INTEGER NOT NULL,
                        `downloadedOnly` INTEGER NOT NULL,
                        `sortOrder` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `daily_listening_stats` (
                        `dateKey` TEXT NOT NULL,
                        `secondsListened` INTEGER NOT NULL,
                        `effectiveMediaSeconds` INTEGER NOT NULL,
                        `episodesCompleted` INTEGER NOT NULL,
                        PRIMARY KEY(`dateKey`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `show_listening_stats` (
                        `feedUrl` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `artworkUrl` TEXT NOT NULL,
                        `secondsListened` INTEGER NOT NULL,
                        `episodesCompleted` INTEGER NOT NULL,
                        `lastListenedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`feedUrl`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_4_5: Migration = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `cached_transcripts` (
                        `episodeId` TEXT NOT NULL,
                        `podcastFeedUrl` TEXT NOT NULL,
                        `episodeTitle` TEXT NOT NULL,
                        `podcastTitle` TEXT NOT NULL,
                        `source` TEXT NOT NULL,
                        `plainText` TEXT NOT NULL,
                        `segmentsJson` TEXT NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`episodeId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `playback_presets` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `speed` REAL NOT NULL,
                        `eqPresetName` TEXT NOT NULL,
                        `loudnessBoostMb` INTEGER NOT NULL,
                        `skipSilence` INTEGER NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var instance: IcastsDatabase? = null

        fun getInstance(context: Context): IcastsDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    IcastsDatabase::class.java,
                    "icasts.db",
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5).build().also { instance = it }
            }
        }
    }
}
