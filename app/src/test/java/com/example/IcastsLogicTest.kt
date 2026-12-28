package com.example

import com.example.data.local.AppLanguage
import com.example.data.local.AppearanceSettings
import com.example.data.local.FullPlayerStyle
import com.example.data.local.GlassPreset
import com.example.data.local.GlassQuality
import com.example.data.local.MiniPlayerStyle
import com.example.data.local.ThemeMode
import com.example.data.model.DailyListeningStatEntity
import com.example.data.model.EpisodeEntity
import com.example.data.model.PodcastEntity
import com.example.data.model.PodcastExpansionHelpers
import com.example.data.model.StationEntity
import com.example.data.model.TranscriptSegment
import com.example.data.remote.RssFeedParser
import com.example.data.remote.TranscriptAndChaptersFetcher
import com.example.player.AudioEqPreset
import com.example.player.LoudnessBoostLevel
import com.example.player.SleepTimerOption
import com.example.player.mapPresetBandLevels
import com.example.ui.components.EpisodeSwipeAction
import com.example.ui.components.containsArabic
import com.example.ui.components.formatDurationShort
import com.example.ui.components.formatEpisodeDateLabel
import com.example.ui.components.formatSpeedLabel
import com.example.ui.components.formatTimeMs
import com.example.ui.components.resolveSwipeAction
import com.example.ui.glass.resolveGlassSpec
import com.example.ui.player.buildQuoteCardFileName
import com.example.ui.player.findTranscriptMatchIndices
import com.example.ui.player.normalizeQuoteText
import com.example.ui.theme.clampCollapseFraction
import com.example.ui.theme.readableOnAccent
import com.example.ui.theme.settleCollapseTarget
import androidx.compose.ui.graphics.Color
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class IcastsLogicTest {

    @Test
    fun rssParser_parsesPodcastEpisodesAndPodcasting2Tags() {
        val sampleRss = """
            <?xml version="1.0" encoding="UTF-8"?>
            <rss version="2.0" xmlns:itunes="http://www.itunes.com/dtds/podcast-1.0.dtd"
                 xmlns:podcast="https://podcastindex.org/namespace/1.0">
              <channel>
                <title>Test Glass Show</title>
                <itunes:author>icasts Host</itunes:author>
                <description>Deep dives into design and audio.</description>
                <itunes:image href="https://example.com/cover.jpg" />
                <itunes:category text="Technology" />
                <item>
                  <title>Episode One</title>
                  <guid>ep-1</guid>
                  <enclosure url="https://example.com/ep1.mp3" length="1234567" type="audio/mpeg" />
                  <itunes:duration>01:05:30</itunes:duration>
                  <podcast:transcript url="https://example.com/ep1.vtt" type="text/vtt" />
                  <podcast:chapters url="https://example.com/ep1-chapters.json" type="application/json+chapters" />
                </item>
              </channel>
            </rss>
        """.trimIndent()

        val parser = RssFeedParser(OkHttpClient())
        val parsed = parser.parseXml("https://example.com/feed.xml", sampleRss)

        assertEquals("Test Glass Show", parsed.podcast.title)
        assertEquals("icasts Host", parsed.podcast.author)
        assertEquals(1, parsed.episodes.size)
        val ep = parsed.episodes.first()
        assertEquals("Episode One", ep.title)
        assertEquals("https://example.com/ep1.mp3", ep.audioUrl)
        assertEquals((3600 + 5 * 60 + 30) * 1000L, ep.durationMs)
        assertEquals("https://example.com/ep1.vtt", ep.transcriptUrl)
        assertEquals("https://example.com/ep1-chapters.json", ep.chaptersUrl)
    }

    @Test
    fun formattersAndRtlDetection_workProperly() {
        assertEquals("0:45", formatTimeMs(45_000L))
        assertEquals("1:02:05", formatTimeMs(3_725_000L))
        assertEquals("45m", formatDurationShort(45 * 60_000L))
        assertEquals("1h 15m", formatDurationShort(75 * 60_000L))
        assertTrue(containsArabic("مرحباً بكم في بودكاست آيكاست"))
        assertFalse(containsArabic("Welcome to icasts"))
    }

    @Test
    fun glassPresets_keepStrongBlurForFloatingNavigation() {
        val balanced = AppearanceSettings(glassQuality = GlassQuality.BALANCED, blurIntensity = 0.85f)
        val floatingSpec = resolveGlassSpec(GlassPreset.FLOATING, balanced)
        val clearSpec = resolveGlassSpec(GlassPreset.CLEAR, balanced)
        assertTrue("Floating nav blur should be strong", floatingSpec.blurRadius.value >= 28f)
        assertTrue(floatingSpec.blurRadius.value > clearSpec.blurRadius.value)

        // Ensure independent style defaults match the minimal reference redesign
        assertEquals(FullPlayerStyle.ALBUM_GRADIENT, balanced.fullPlayerStyle)
        assertEquals(MiniPlayerStyle.DEFAULT_BLUR, balanced.miniPlayerStyle)
        assertEquals(com.example.data.local.NavBarStyle.FLOATING_CAPSULE, balanced.navBarStyle)
        val modified = balanced.copy(fullPlayerStyle = FullPlayerStyle.LIVE_MESH_GRADIENT)
        assertNotEquals(modified.fullPlayerStyle.name, modified.miniPlayerStyle.name)
    }

    @Test
    fun transcriptParser_parsesWebVttAndJsonSegments() {
        val fetcher = TranscriptAndChaptersFetcher(OkHttpClient())
        val vtt = """
            WEBVTT

            00:00:01.000 --> 00:00:04.500
            Welcome to icasts

            00:00:05.000 --> 00:00:09.000
            أهلاً بكم في الحلقة الأولى
        """.trimIndent()
        val vttSegments = fetcher.parseVttOrSrt(vtt)
        assertEquals(2, vttSegments.size)
        assertEquals(1_000L, vttSegments[0].startMs)
        assertEquals(4_500L, vttSegments[0].endMs)
        assertEquals("Welcome to icasts", vttSegments[0].text)
        assertTrue(containsArabic(vttSegments[1].text))

        val json = """
            {"segments":[{"startTime":12.5,"endTime":18.0,"speaker":"Host","body":"Real transcript line"}]}
        """.trimIndent()
        val jsonSegments = fetcher.parsePodcastJsonTranscript(json)
        assertEquals(1, jsonSegments.size)
        assertEquals(12_500L, jsonSegments[0].startMs)
        assertEquals("Host", jsonSegments[0].speaker)
        assertEquals("Real transcript line", jsonSegments[0].text)
    }

    @Test
    fun transcriptSearch_andSyncDefaults_workProperly() {
        val segments = listOf(
            TranscriptSegment(startMs = 0L, endMs = 3_000L, text = "Welcome to icasts", speaker = "Host"),
            TranscriptSegment(startMs = 3_000L, endMs = 6_000L, text = "Today we discuss Liquid Glass design", speaker = "Guest"),
            TranscriptSegment(startMs = 6_000L, endMs = 9_000L, text = "Audio clarity matters most", speaker = "Host"),
        )
        assertEquals(emptyList<Int>(), findTranscriptMatchIndices(segments, ""))
        assertEquals(listOf(0, 2), findTranscriptMatchIndices(segments, "host"))
        assertEquals(listOf(1), findTranscriptMatchIndices(segments, "liquid glass"))
        assertEquals(emptyList<Int>(), findTranscriptMatchIndices(segments, "nonexistent"))

        val defaults = AppearanceSettings()
        assertTrue(defaults.backgroundSyncEnabled)
        assertEquals(6, defaults.syncIntervalHours)
        assertFalse(defaults.autoDownloadWifiOnly)
        assertFalse(defaults.autoCleanPlayedDownloads)
        assertEquals(0L, defaults.lastSyncTimestampMs)
    }

    @Test
    fun rssParser_extractsRealPodcastVideoUrls() {
        val sampleRss = """
            <?xml version="1.0" encoding="UTF-8"?>
            <rss version="2.0"
                 xmlns:itunes="http://www.itunes.com/dtds/podcast-1.0.dtd"
                 xmlns:media="http://search.yahoo.com/mrss/"
                 xmlns:podcast="https://podcastindex.org/namespace/1.0">
              <channel>
                <title>Video Podcast Test</title>
                <item>
                  <title>Audio Only Episode</title>
                  <guid>audio-only</guid>
                  <enclosure url="https://example.com/ep-audio.mp3" type="audio/mpeg" />
                </item>
                <item>
                  <title>Video Enclosure Episode</title>
                  <guid>vid-enc</guid>
                  <enclosure url="https://example.com/ep-video.mp4" type="video/mp4" />
                </item>
                <item>
                  <title>Alternate Enclosure Video</title>
                  <guid>vid-alt</guid>
                  <enclosure url="https://example.com/ep2.mp3" type="audio/mpeg" />
                  <podcast:alternateEnclosure type="video/mp4" default="true">
                    <podcast:source uri="https://example.com/ep2-video.m3u8" contentType="application/x-mpegURL" />
                  </podcast:alternateEnclosure>
                </item>
                <item>
                  <title>Media Content Video</title>
                  <guid>vid-media</guid>
                  <enclosure url="https://example.com/ep3.mp3" type="audio/mpeg" />
                  <media:content url="https://example.com/ep3.mp4" medium="video" type="video/mp4" />
                </item>
              </channel>
            </rss>
        """.trimIndent()

        val parser = RssFeedParser(OkHttpClient())
        val parsed = parser.parseXml("https://example.com/video-feed.xml", sampleRss)
        assertEquals(4, parsed.episodes.size)
        assertEquals(null, parsed.episodes[0].videoUrl)
        assertEquals("https://example.com/ep-video.mp4", parsed.episodes[1].videoUrl)
        assertEquals("https://example.com/ep2-video.m3u8", parsed.episodes[2].videoUrl)
        assertEquals("https://example.com/ep3.mp4", parsed.episodes[3].videoUrl)
    }

    @Test
    fun motionAndContrastHelpers_behavePredictably() {
        // Scroll down (negative dy) increases collapse fraction from 0 toward 1
        assertEquals(0.5f, clampCollapseFraction(0f, -90f, 180f), 0.001f)
        assertEquals(1f, clampCollapseFraction(0.8f, -90f, 180f), 0.001f)
        // Scroll up (positive dy) decreases collapse fraction back toward 0
        assertEquals(0f, clampCollapseFraction(0.2f, 90f, 180f), 0.001f)
        assertEquals(0.25f, clampCollapseFraction(0.5f, 45f, 180f), 0.001f)

        // Fling settlement favors velocity intent, otherwise midpoint
        assertEquals(1f, settleCollapseTarget(0.15f, -600f), 0.001f)
        assertEquals(0f, settleCollapseTarget(0.85f, 600f), 0.001f)
        assertEquals(1f, settleCollapseTarget(0.46f, 0f), 0.001f)
        assertEquals(0f, settleCollapseTarget(0.30f, 0f), 0.001f)

        // Contrast ink switches cleanly between dark ink on bright fills and white on dark fills
        assertEquals(Color(0xFF0A0C0F), readableOnAccent(Color.White))
        assertEquals(Color.White, readableOnAccent(Color(0xFF1A1C22)))
    }

    @Test
    fun eqPresetMapping_mapsAndClampsSafelyAcrossBandCounts() {
        val flat = mapPresetBandLevels(AudioEqPreset.FLAT, bandCount = 5, minLevelMb = -1500, maxLevelMb = 1500)
        assertEquals(listOf<Short>(0, 0, 0, 0, 0), flat)

        val voice5 = mapPresetBandLevels(AudioEqPreset.VOICE_CLARITY, bandCount = 5, minLevelMb = -1500, maxLevelMb = 1500)
        assertEquals(5, voice5.size)
        assertTrue("Low band should be cut for voice clarity", voice5[0] < 0)
        assertTrue("Mid speech band should be boosted", voice5[2] > voice5[0])
        voice5.forEach { level ->
            assertTrue(level in -800..800)
        }

        val voice10 = mapPresetBandLevels(AudioEqPreset.BASS_BOOST, bandCount = 10, minLevelMb = -500, maxLevelMb = 500)
        assertEquals(10, voice10.size)
        assertTrue(voice10.first() > voice10.last())
        voice10.forEach { level ->
            assertTrue(level in -500..500)
        }

        assertEquals(emptyList<Short>(), mapPresetBandLevels(AudioEqPreset.FLAT, bandCount = 0, minLevelMb = -1500, maxLevelMb = 1500))
        assertEquals(LoudnessBoostLevel.STRONG, LoudnessBoostLevel.fromGainMb(640))
        assertEquals(LoudnessBoostLevel.OFF, LoudnessBoostLevel.fromGainMb(0))
    }

    @Test
    fun quoteCardHelpers_normalizeAndNameDeterministically() {
        assertEquals("Hello world", normalizeQuoteText("  Hello   \n world  ", maxChars = 100))
        val longText = "One two three four five six seven eight nine ten eleven twelve"
        val trimmed = normalizeQuoteText(longText, maxChars = 28)
        assertTrue(trimmed.endsWith("..."))
        assertTrue(trimmed.length <= 31)
        assertEquals("icasts_quote_12345.png", buildQuoteCardFileName(12345L))
    }

    @Test
    fun swipeActionResolver_respectsThresholdAndDirection() {
        assertEquals(EpisodeSwipeAction.NONE, resolveSwipeAction(0f, 82f))
        assertEquals(EpisodeSwipeAction.NONE, resolveSwipeAction(60f, 82f))
        assertEquals(EpisodeSwipeAction.NONE, resolveSwipeAction(-60f, 82f))
        assertEquals(EpisodeSwipeAction.PLAY_NEXT, resolveSwipeAction(82f, 82f))
        assertEquals(EpisodeSwipeAction.PLAY_NEXT, resolveSwipeAction(140f, 82f))
        assertEquals(EpisodeSwipeAction.TOGGLE_PLAYED, resolveSwipeAction(-82f, 82f))
        assertEquals(EpisodeSwipeAction.TOGGLE_PLAYED, resolveSwipeAction(-120f, 82f))
    }

    @Test
    fun applePodcastsRedesignHelpers_behavePredictably() {
        val defaults = AppearanceSettings()
        assertEquals(10, defaults.skipBackSeconds)
        assertEquals(10, defaults.skipForwardSeconds)
        assertEquals(listOf(10, 15, 30, 45, 60), AppearanceSettings.ALLOWED_SKIP_INTERVALS)
        assertTrue(defaults.audioCrossfadeEnabled)
        assertEquals(4, defaults.audioCrossfadeSeconds)
        assertEquals(listOf(2, 4, 6, 8), AppearanceSettings.ALLOWED_CROSSFADE_SECONDS)

        val sleepLabels = SleepTimerOption.entries.map { it.label }
        assertTrue(sleepLabels.contains("When Current Episode Ends"))
        assertTrue(sleepLabels.contains("5m"))
        assertTrue(sleepLabels.contains("10m"))
        assertTrue(sleepLabels.contains("15m"))
        assertTrue(sleepLabels.contains("30m"))
        assertTrue(sleepLabels.contains("45m"))
        assertTrue(sleepLabels.contains("1 hour"))

        assertEquals("1×", formatSpeedLabel(1.0f))
        assertEquals("1.2×", formatSpeedLabel(1.2f))
        assertEquals("1.25×", formatSpeedLabel(1.25f))
        assertEquals("2×", formatSpeedLabel(2.0f))

        assertEquals("", formatEpisodeDateLabel(0L))
        val justNow = System.currentTimeMillis() - 5 * 60_000L
        assertEquals("Just now", formatEpisodeDateLabel(justNow))
    }

    @Test
    fun timestampParser_andShowNotesCleaner_handleFormatsAndUrls() {
        val raw = "<p>Intro at 02:15 and deep dive at 1:05:30.</p><p>Link: https://example.com/12:34/ep</p><br/>Past end 99:00"
        val cleaned = PodcastExpansionHelpers.cleanShowNotesText(raw)
        assertFalse(cleaned.contains("<p>"))
        assertTrue(cleaned.contains("02:15"))

        val spans = PodcastExpansionHelpers.parseTimestamps(cleaned, maxDurationMs = 2 * 3600_000L)
        assertEquals(2, spans.size)
        assertEquals("02:15", spans[0].displayText)
        assertEquals(135_000L, spans[0].positionMs)
        assertEquals("1:05:30", spans[1].displayText)
        assertEquals((3600 + 5 * 60 + 30) * 1000L, spans[1].positionMs)
    }

    @Test
    fun stationFilter_filtersByDurationPlayedDownloadedAndFeeds() {
        val episodes = listOf(
            EpisodeEntity(
                id = "e1",
                podcastFeedUrl = "https://feed.a",
                podcastTitle = "Show A",
                title = "Short Unplayed",
                audioUrl = "https://a/1.mp3",
                durationMs = 15 * 60_000L,
                publishedAtMs = 300L,
                isPlayed = false,
                localFilePath = "/tmp/e1.mp3",
            ),
            EpisodeEntity(
                id = "e2",
                podcastFeedUrl = "https://feed.a",
                podcastTitle = "Show A",
                title = "Long Unplayed",
                audioUrl = "https://a/2.mp3",
                durationMs = 45 * 60_000L,
                publishedAtMs = 400L,
                isPlayed = false,
            ),
            EpisodeEntity(
                id = "e3",
                podcastFeedUrl = "https://feed.b",
                podcastTitle = "Show B",
                title = "Short Played",
                audioUrl = "https://b/3.mp3",
                durationMs = 10 * 60_000L,
                publishedAtMs = 500L,
                isPlayed = true,
            ),
        )
        val commute = PodcastExpansionHelpers.builtInStations().first { it.id == "builtin_commute" }
        assertEquals(listOf("e1"), PodcastExpansionHelpers.filterEpisodesForStation(commute, episodes).map { it.id })

        val downloaded = PodcastExpansionHelpers.builtInStations().first { it.id == "builtin_downloaded" }
        assertEquals(listOf("e1"), PodcastExpansionHelpers.filterEpisodesForStation(downloaded, episodes).map { it.id })

        val feedBOnly = StationEntity(
            id = "custom_b",
            name = "Only B",
            includedFeedUrlsCsv = "https://feed.b",
            sortOrder = "OLDEST",
        )
        assertEquals(listOf("e3"), PodcastExpansionHelpers.filterEpisodesForStation(feedBOnly, episodes).map { it.id })
    }

    @Test
    fun listeningStatsHelpers_computeWeeklyPointsStreakAndTimeSaved() {
        val now = 1_700_000_000_000L
        val tz = java.util.TimeZone.getTimeZone("UTC")
        val today = PodcastExpansionHelpers.formatDateKey(now, tz)
        val yesterday = PodcastExpansionHelpers.formatDateKey(now - 86_400_000L, tz)
        val twoDaysAgo = PodcastExpansionHelpers.formatDateKey(now - 2 * 86_400_000L, tz)
        val stats = listOf(
            DailyListeningStatEntity(dateKey = today, secondsListened = 1200L, effectiveMediaSeconds = 1800L, episodesCompleted = 1),
            DailyListeningStatEntity(dateKey = yesterday, secondsListened = 600L, effectiveMediaSeconds = 900L, episodesCompleted = 0),
            DailyListeningStatEntity(dateKey = twoDaysAgo, secondsListened = 30L, effectiveMediaSeconds = 30L, episodesCompleted = 0),
        )
        val points = PodcastExpansionHelpers.buildWeeklyChartPoints(stats, nowMs = now, timeZone = tz)
        assertEquals(7, points.size)
        assertEquals(20, points.last().minutesListened)
        assertTrue(points.last().isToday)
        assertEquals(2, PodcastExpansionHelpers.computeListeningStreak(stats, nowMs = now, timeZone = tz))
        assertEquals(15L, PodcastExpansionHelpers.computeTimeSavedMinutes(stats))
        assertEquals("1h 15m", PodcastExpansionHelpers.formatDurationHoursMinutes(75L))
    }

    @Test
    fun transcriptExportsAndEncoding_preserveTimestampsSpeakersAndArabic() {
        val segments = listOf(
            TranscriptSegment(startMs = 1_500L, endMs = 4_000L, text = "Hello world", speaker = "Host"),
            TranscriptSegment(startMs = 65_250L, endMs = 70_000L, text = "مرحباً بكم في الحلقة"),
        )
        val txt = PodcastExpansionHelpers.exportTranscriptTxt("Episode 1", "icasts Show", segments)
        assertTrue(txt.contains("Episode 1"))
        assertTrue(txt.contains("[0:01] Host: Hello world"))
        assertTrue(txt.contains("[1:05] مرحباً بكم في الحلقة"))

        val srt = PodcastExpansionHelpers.exportTranscriptSrt(segments)
        assertTrue(srt.contains("00:00:01,500 --> 00:00:04,000"))
        assertTrue(srt.contains("00:01:05,250 --> 00:01:10,000"))

        val vtt = PodcastExpansionHelpers.exportTranscriptVtt("Episode 1", segments)
        assertTrue(vtt.startsWith("WEBVTT - Episode 1"))
        assertTrue(vtt.contains("00:00:01.500 --> 00:00:04.000"))
        assertTrue(vtt.contains("<v Host>Hello world"))

        val encoded = PodcastExpansionHelpers.encodeTranscriptSegments(segments)
        val decoded = PodcastExpansionHelpers.decodeTranscriptSegments(encoded)
        assertEquals(segments, decoded)
    }

    @Test
    fun opmlExportAndParse_roundTripsPodcastFeeds() {
        val shows = listOf(
            PodcastEntity(
                feedUrl = "https://example.com/feed1.xml",
                title = "Tech & Design",
                author = "Host A",
                websiteUrl = "https://example.com",
                isSubscribed = true,
            ),
            PodcastEntity(
                feedUrl = "https://example.com/feed2.xml",
                title = "بودكاست تقني",
                author = "Host B",
                isSubscribed = true,
            ),
        )
        val xml = PodcastExpansionHelpers.buildOpmlXml(shows)
        assertTrue(xml.contains("Tech &amp; Design"))
        val parsed = PodcastExpansionHelpers.parseOpmlFeeds(xml)
        assertEquals(2, parsed.size)
        assertEquals("https://example.com/feed1.xml", parsed[0].feedUrl)
        assertEquals("Tech & Design", parsed[0].title)
        assertEquals("https://example.com", parsed[0].websiteUrl)
        assertEquals("بودكاست تقني", parsed[1].title)
    }

    @Test
    fun playbackIntelligenceQueueMonthlyAndThemeDefaults_workProperly() {
        assertEquals(0L, PodcastExpansionHelpers.computeSmartRewindMs(30_000L, enabled = true))
        assertEquals(5_000L, PodcastExpansionHelpers.computeSmartRewindMs(120_000L, enabled = true))
        assertEquals(10_000L, PodcastExpansionHelpers.computeSmartRewindMs(10 * 60_000L, enabled = true))
        assertEquals(15_000L, PodcastExpansionHelpers.computeSmartRewindMs(45 * 60_000L, enabled = true))
        assertEquals(0L, PodcastExpansionHelpers.computeSmartRewindMs(45 * 60_000L, enabled = false))

        val queue = listOf(
            EpisodeEntity(
                id = "q1",
                podcastFeedUrl = "https://f",
                podcastTitle = "Show",
                title = "Ep 1",
                audioUrl = "https://a/1.mp3",
                durationMs = 600_000L,
                positionMs = 100_000L,
            ),
            EpisodeEntity(
                id = "q2",
                podcastFeedUrl = "https://f",
                podcastTitle = "Show",
                title = "Ep 2",
                audioUrl = "https://a/2.mp3",
                durationMs = 300_000L,
                positionMs = 0L,
            ),
        )
        val remaining = PodcastExpansionHelpers.computeQueueRemainingMs(
            episodes = queue,
            currentEpisodeId = "q1",
            currentPositionMs = 200_000L,
        )
        assertEquals(700_000L, remaining)

        val now = 1_700_000_000_000L
        val tz = java.util.TimeZone.getTimeZone("UTC")
        val withinMonth = PodcastExpansionHelpers.formatDateKey(now - 10 * 86_400_000L, tz)
        val outsideMonth = PodcastExpansionHelpers.formatDateKey(now - 35 * 86_400_000L, tz)
        val monthly = PodcastExpansionHelpers.computeMonthlyMinutes(
            listOf(
                DailyListeningStatEntity(dateKey = withinMonth, secondsListened = 1800L),
                DailyListeningStatEntity(dateKey = outsideMonth, secondsListened = 3600L),
            ),
            nowMs = now,
            timeZone = tz,
        )
        assertEquals(30, monthly)

        val defaults = AppearanceSettings()
        assertEquals(ThemeMode.DARK, defaults.themeMode)
        assertEquals(AppLanguage.SYSTEM, defaults.appLanguage)
        assertTrue(defaults.smartRewindEnabled)
        assertTrue(defaults.autoPlayNext)
        assertTrue(defaults.autoRemovePlayedFromQueue)
        assertFalse(defaults.onDeviceTranscriptionEnabled)
    }

    @Test
    fun crossfadeVolumeAndWordTranscripts_computeAndParseAccurately() {
        // Crossfade stays 1.0 outside fade window, or when disabled/no next item/sleep timer active
        assertEquals(
            1.0f,
            PodcastExpansionHelpers.computeCrossfadeVolume(
                positionMs = 10_000L,
                durationMs = 60_000L,
                crossfadeMs = 4_000L,
                enabled = true,
                hasNextItem = true,
                isSleepTimerFading = false,
            ),
            0.001f,
        )
        assertEquals(
            1.0f,
            PodcastExpansionHelpers.computeCrossfadeVolume(
                positionMs = 58_000L,
                durationMs = 60_000L,
                crossfadeMs = 4_000L,
                enabled = true,
                hasNextItem = false,
                isSleepTimerFading = false,
            ),
            0.001f,
        )
        val halfwayFade = PodcastExpansionHelpers.computeCrossfadeVolume(
            positionMs = 58_000L,
            durationMs = 60_000L,
            crossfadeMs = 4_000L,
            enabled = true,
            hasNextItem = true,
            isSleepTimerFading = false,
        )
        assertTrue("Crossfade volume halfway through window should taper cleanly", halfwayFade in 0.45f..0.60f)

        // Word-level VTT inline timestamps & JSON roundtrip
        val rawVtt = """
            WEBVTT

            00:00:01.000 --> 00:00:04.000
            <v Host><00:00:01.000>Hello <00:00:02.000>icasts <00:00:03.000>listeners
        """.trimIndent()
        val fetcher = com.example.data.remote.TranscriptAndChaptersFetcher(OkHttpClient())
        val parsed = fetcher.parseVttOrSrt(rawVtt)
        assertEquals(1, parsed.size)
        assertEquals("Host", parsed[0].speaker)
        assertEquals("Hello icasts listeners", parsed[0].text)
        assertEquals(3, parsed[0].words.size)
        assertEquals(1_000L, parsed[0].words[0].startMs)
        assertEquals("icasts", parsed[0].words[1].text)
        assertEquals(2_000L, parsed[0].words[1].startMs)

        val encoded = PodcastExpansionHelpers.encodeTranscriptSegments(parsed)
        val decoded = PodcastExpansionHelpers.decodeTranscriptSegments(encoded)
        assertEquals(parsed, decoded)
    }

    @Test
    fun widgetAndPhase2PlayerDefaults_areConsistent() {
        val snapshot = com.example.widget.WidgetPlaybackSnapshot()
        assertEquals(10, snapshot.skipBackSeconds)
        assertEquals(10, snapshot.skipForwardSeconds)

        val playerUi = com.example.player.PlayerUiState()
        assertEquals(10, playerUi.skipBackSeconds)
        assertEquals(10, playerUi.skipForwardSeconds)
        assertEquals(0, playerUi.lastIntroTrimmedSec)

        assertTrue(com.example.ui.theme.LightIcastsColors.isLight)
        assertFalse(com.example.ui.theme.DarkIcastsColors.isLight)
    }
}
