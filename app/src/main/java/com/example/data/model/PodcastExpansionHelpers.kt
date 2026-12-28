package com.example.data.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.max

/**
 * Pure Kotlin helpers for clickable show-notes timestamps, smart stations filtering,
 * and Room-backed listening statistics (weekly chart, streak, and time saved).
 */
object PodcastExpansionHelpers {

    private val TIMESTAMP_REGEX = Regex("""(?<![\w/:.])(?:(\d{1,2}):)?([0-5]?\d):([0-5]\d)(?![\w/:]|\.\d)""")
    private val URL_REGEX = Regex("""https?://\S+|www\.\S+""", RegexOption.IGNORE_CASE)

    fun parseTimestamps(
        text: String,
        maxDurationMs: Long = Long.MAX_VALUE,
    ): List<TimestampSpan> {
        if (text.isBlank()) return emptyList()
        val urlRanges = URL_REGEX.findAll(text).map { it.range }.toList()
        val spans = mutableListOf<TimestampSpan>()
        TIMESTAMP_REGEX.findAll(text).forEach { match ->
            val range = match.range
            if (urlRanges.any { urlRange -> range.first in urlRange || range.last in urlRange }) {
                return@forEach
            }
            val hours = match.groupValues[1].toLongOrNull() ?: 0L
            val minutes = match.groupValues[2].toLongOrNull() ?: return@forEach
            val seconds = match.groupValues[3].toLongOrNull() ?: return@forEach
            if (match.groupValues[1].isNotEmpty() && minutes >= 60L) return@forEach
            if (seconds >= 60L) return@forEach
            val posMs = ((hours * 3600L) + (minutes * 60L) + seconds) * 1000L
            if (maxDurationMs > 0L && maxDurationMs != Long.MAX_VALUE && posMs > maxDurationMs) {
                return@forEach
            }
            spans.add(
                TimestampSpan(
                    startChar = range.first,
                    endChar = range.last + 1,
                    positionMs = posMs,
                    displayText = match.value,
                )
            )
        }
        return spans
    }

    fun cleanShowNotesText(raw: String): String {
        if (raw.isBlank()) return ""
        return raw
            .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("</p\\s*>", RegexOption.IGNORE_CASE), "\n\n")
            .replace(Regex("<li[^>]*>", RegexOption.IGNORE_CASE), "• ")
            .replace(Regex("</li\\s*>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("<[^>]+>"), "")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace(Regex("[ \\t]+"), " ")
            .replace(Regex("\\n{3,}"), "\n\n")
            .trim()
    }

    fun builtInStations(): List<StationEntity> = listOf(
        StationEntity(
            id = "builtin_commute",
            name = "Morning Commute",
            iconKey = "commute",
            isBuiltIn = true,
            maxDurationSeconds = 30 * 60,
            unplayedOnly = true,
            sortOrder = "NEWEST",
            createdAtMs = 1L,
        ),
        StationEntity(
            id = "builtin_short",
            name = "Short Episodes",
            iconKey = "timer",
            isBuiltIn = true,
            maxDurationSeconds = 20 * 60,
            unplayedOnly = false,
            sortOrder = "SHORTEST",
            createdAtMs = 2L,
        ),
        StationEntity(
            id = "builtin_unplayed",
            name = "Unplayed",
            iconKey = "inbox",
            isBuiltIn = true,
            unplayedOnly = true,
            sortOrder = "NEWEST",
            createdAtMs = 3L,
        ),
        StationEntity(
            id = "builtin_downloaded",
            name = "Downloaded",
            iconKey = "download",
            isBuiltIn = true,
            downloadedOnly = true,
            sortOrder = "NEWEST",
            createdAtMs = 4L,
        ),
    )

    fun filterEpisodesForStation(
        station: StationEntity,
        episodes: List<EpisodeEntity>,
    ): List<EpisodeEntity> {
        val allowedFeeds = station.includedFeedUrls
        val maxDurMs = if (station.maxDurationSeconds > 0) station.maxDurationSeconds * 1000L else 0L
        val filtered = episodes.filter { ep ->
            if (allowedFeeds.isNotEmpty() && ep.podcastFeedUrl !in allowedFeeds) return@filter false
            if (station.unplayedOnly && ep.isPlayed) return@filter false
            if (station.downloadedOnly && ep.localFilePath.isNullOrBlank()) return@filter false
            if (maxDurMs > 0L && (ep.durationMs <= 0L || ep.durationMs > maxDurMs)) return@filter false
            true
        }
        return when (station.sortOrder) {
            "OLDEST" -> filtered.sortedBy { it.publishedAtMs }
            "SHORTEST" -> filtered.sortedBy { if (it.durationMs > 0L) it.durationMs else Long.MAX_VALUE }
            else -> filtered.sortedByDescending { it.publishedAtMs }
        }
    }

    fun formatDateKey(
        timeMs: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        fmt.timeZone = timeZone
        return fmt.format(Date(timeMs))
    }

    fun buildWeeklyChartPoints(
        dailyStats: List<DailyListeningStatEntity>,
        nowMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): List<DailyStatPoint> {
        val byKey = dailyStats.associateBy { it.dateKey }
        val dayLabelFmt = SimpleDateFormat("EEE", Locale.US).apply { this.timeZone = timeZone }
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayKey = formatDateKey(cal.timeInMillis, timeZone)
        val result = mutableListOf<DailyStatPoint>()
        cal.add(Calendar.DAY_OF_YEAR, -6)
        repeat(7) {
            val key = formatDateKey(cal.timeInMillis, timeZone)
            val stat = byKey[key]
            val mins = ((stat?.secondsListened ?: 0L) / 60L).toInt().coerceAtLeast(0)
            result.add(
                DailyStatPoint(
                    dateKey = key,
                    dayLabel = dayLabelFmt.format(cal.time),
                    minutesListened = mins,
                    episodesCompleted = stat?.episodesCompleted ?: 0,
                    isToday = key == todayKey,
                )
            )
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return result
    }

    fun computeListeningStreak(
        dailyStats: List<DailyListeningStatEntity>,
        nowMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): Int {
        val activeDays = dailyStats.filter { it.secondsListened >= 60L || it.episodesCompleted > 0 }
            .map { it.dateKey }
            .toSet()
        if (activeDays.isEmpty()) return 0

        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayKey = formatDateKey(cal.timeInMillis, timeZone)
        // If user hasn't listened today yet, allow streak anchored on yesterday.
        if (todayKey !in activeDays) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        var streak = 0
        while (formatDateKey(cal.timeInMillis, timeZone) in activeDays) {
            streak++
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        return streak
    }

    fun computeTimeSavedMinutes(dailyStats: List<DailyListeningStatEntity>): Long {
        val totalSavedSec = dailyStats.sumOf {
            max(0L, it.effectiveMediaSeconds - it.secondsListened)
        }
        return totalSavedSec / 60L
    }

    fun formatDurationHoursMinutes(minutes: Long): String {
        val safe = minutes.coerceAtLeast(0L)
        return if (safe >= 60L) {
            val h = safe / 60L
            val m = safe % 60L
            if (m == 0L) "${h}h" else "${h}h ${m}m"
        } else {
            "${safe}m"
        }
    }

    fun computeSmartRewindMs(pausedDurationMs: Long, enabled: Boolean): Long {
        if (!enabled || pausedDurationMs < 90_000L) return 0L
        return when {
            pausedDurationMs < 5 * 60_000L -> 5_000L
            pausedDurationMs < 30 * 60_000L -> 10_000L
            else -> 15_000L
        }
    }

    fun computeQueueRemainingMs(
        episodes: List<EpisodeEntity>,
        currentEpisodeId: String?,
        currentPositionMs: Long,
    ): Long {
        return episodes.sumOf { ep ->
            val dur = ep.durationMs.coerceAtLeast(0L)
            if (dur <= 0L) {
                0L
            } else {
                val pos = if (ep.id == currentEpisodeId) currentPositionMs.coerceAtLeast(0L) else ep.positionMs.coerceAtLeast(0L)
                (dur - pos).coerceAtLeast(0L)
            }
        }
    }

    fun computeCrossfadeVolume(
        positionMs: Long,
        durationMs: Long,
        crossfadeMs: Long,
        enabled: Boolean,
        hasNextItem: Boolean,
        isSleepTimerFading: Boolean,
    ): Float {
        if (!enabled || !hasNextItem || isSleepTimerFading || crossfadeMs <= 0L || durationMs <= crossfadeMs * 2L) {
            return 1.0f
        }
        val remaining = (durationMs - positionMs).coerceAtLeast(0L)
        return if (remaining <= crossfadeMs) {
            val ratio = (remaining.toFloat() / crossfadeMs.toFloat()).coerceIn(0f, 1f)
            0.08f + (0.92f * ratio)
        } else {
            1.0f
        }
    }

    fun computeMonthlyMinutes(
        dailyStats: List<DailyListeningStatEntity>,
        nowMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): Int {
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, -29)
        }
        val minKey = formatDateKey(cal.timeInMillis, timeZone)
        val totalSec = dailyStats
            .filter { it.dateKey >= minKey }
            .sumOf { it.secondsListened }
        return (totalSec / 60L).toInt().coerceAtLeast(0)
    }

    fun encodeTranscriptSegments(segments: List<TranscriptSegment>): String {
        val array = org.json.JSONArray()
        segments.forEach { seg ->
            val obj = org.json.JSONObject().apply {
                put("startMs", seg.startMs)
                put("endMs", seg.endMs)
                put("text", seg.text)
                if (!seg.speaker.isNullOrBlank()) put("speaker", seg.speaker)
                if (seg.words.isNotEmpty()) {
                    val wordsArr = org.json.JSONArray()
                    seg.words.forEach { w ->
                        wordsArr.put(
                            org.json.JSONObject().apply {
                                put("s", w.startMs)
                                put("e", w.endMs)
                                put("t", w.text)
                            }
                        )
                    }
                    put("words", wordsArr)
                }
            }
            array.put(obj)
        }
        return array.toString()
    }

    fun decodeTranscriptSegments(json: String): List<TranscriptSegment> {
        if (json.isBlank()) return emptyList()
        return try {
            val array = org.json.JSONArray(json)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val text = obj.optString("text", "")
                    if (text.isBlank()) continue
                    val wordsArr = obj.optJSONArray("words")
                    val words = if (wordsArr != null && wordsArr.length() > 0) {
                        buildList(wordsArr.length()) {
                            for (wIdx in 0 until wordsArr.length()) {
                                val wObj = wordsArr.optJSONObject(wIdx) ?: continue
                                val wText = wObj.optString("t", "")
                                if (wText.isNotEmpty()) {
                                    add(
                                        TranscriptWord(
                                            startMs = wObj.optLong("s", 0L),
                                            endMs = wObj.optLong("e", 0L),
                                            text = wText,
                                        )
                                    )
                                }
                            }
                        }
                    } else {
                        emptyList()
                    }
                    add(
                        TranscriptSegment(
                            startMs = obj.optLong("startMs", 0L),
                            endMs = obj.optLong("endMs", 0L),
                            text = text,
                            speaker = obj.optString("speaker").takeIf { it.isNotBlank() && it != "null" },
                            words = words,
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun formatTimestampClock(ms: Long): String {
        val totalSec = (ms.coerceAtLeast(0L) / 1000L).toInt()
        val h = totalSec / 3600
        val m = (totalSec % 3600) / 60
        val s = totalSec % 60
        return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        else String.format(Locale.US, "%d:%02d", m, s)
    }

    private fun formatSubtitleTimestamp(ms: Long, decimalSeparator: Char): String {
        val safe = ms.coerceAtLeast(0L)
        val hours = safe / 3_600_000L
        val minutes = (safe % 3_600_000L) / 60_000L
        val seconds = (safe % 60_000L) / 1000L
        val millis = safe % 1000L
        return String.format(Locale.US, "%02d:%02d:%02d%c%03d", hours, minutes, seconds, decimalSeparator, millis)
    }

    fun exportTranscriptTxt(
        episodeTitle: String,
        podcastTitle: String,
        segments: List<TranscriptSegment>,
    ): String {
        if (segments.isEmpty()) return ""
        return buildString {
            if (episodeTitle.isNotBlank()) appendLine(episodeTitle)
            if (podcastTitle.isNotBlank()) appendLine(podcastTitle)
            if (episodeTitle.isNotBlank() || podcastTitle.isNotBlank()) appendLine()
            segments.forEach { seg ->
                val ts = formatTimestampClock(seg.startMs)
                val speaker = seg.speaker?.takeIf { it.isNotBlank() }?.let { "$it: " }.orEmpty()
                appendLine("[$ts] $speaker${seg.text}")
            }
        }.trimEnd()
    }

    fun exportTranscriptSrt(segments: List<TranscriptSegment>): String {
        if (segments.isEmpty()) return ""
        return buildString {
            segments.forEachIndexed { idx, seg ->
                val start = seg.startMs.coerceAtLeast(0L)
                val nextStart = segments.getOrNull(idx + 1)?.startMs
                val end = when {
                    seg.endMs > start -> seg.endMs
                    nextStart != null && nextStart > start -> nextStart
                    else -> start + 4_000L
                }
                appendLine(idx + 1)
                appendLine("${formatSubtitleTimestamp(start, ',')} --> ${formatSubtitleTimestamp(end, ',')}")
                val speaker = seg.speaker?.takeIf { it.isNotBlank() }?.let { "$it: " }.orEmpty()
                appendLine("$speaker${seg.text}")
                appendLine()
            }
        }.trimEnd()
    }

    fun exportTranscriptVtt(
        episodeTitle: String,
        segments: List<TranscriptSegment>,
    ): String {
        if (segments.isEmpty()) return "WEBVTT"
        return buildString {
            if (episodeTitle.isNotBlank()) appendLine("WEBVTT - $episodeTitle") else appendLine("WEBVTT")
            appendLine()
            segments.forEachIndexed { idx, seg ->
                val start = seg.startMs.coerceAtLeast(0L)
                val nextStart = segments.getOrNull(idx + 1)?.startMs
                val end = when {
                    seg.endMs > start -> seg.endMs
                    nextStart != null && nextStart > start -> nextStart
                    else -> start + 4_000L
                }
                appendLine("${formatSubtitleTimestamp(start, '.')} --> ${formatSubtitleTimestamp(end, '.')}")
                val speaker = seg.speaker?.takeIf { it.isNotBlank() }?.let { "<v $it>" }.orEmpty()
                appendLine("$speaker${seg.text}")
                appendLine()
            }
        }.trimEnd()
    }

    fun parseOpmlFeeds(xml: String): List<OpmlFeedItem> {
        if (xml.isBlank()) return emptyList()
        val results = linkedMapOf<String, OpmlFeedItem>()
        try {
            val factory = org.xmlpull.v1.XmlPullParserFactory.newInstance().apply {
                isNamespaceAware = false
            }
            val parser = factory.newPullParser()
            parser.setInput(java.io.StringReader(xml))
            var event = parser.eventType
            while (event != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
                if (event == org.xmlpull.v1.XmlPullParser.START_TAG &&
                    parser.name.equals("outline", ignoreCase = true)
                ) {
                    var feedUrl = ""
                    var title = ""
                    var websiteUrl = ""
                    for (i in 0 until parser.attributeCount) {
                        val attrName = parser.getAttributeName(i)
                        val attrVal = parser.getAttributeValue(i)?.trim().orEmpty()
                        when {
                            attrName.equals("xmlUrl", ignoreCase = true) -> feedUrl = attrVal
                            attrName.equals("title", ignoreCase = true) && title.isBlank() -> title = attrVal
                            attrName.equals("text", ignoreCase = true) && title.isBlank() -> title = attrVal
                            attrName.equals("htmlUrl", ignoreCase = true) -> websiteUrl = attrVal
                        }
                    }
                    if (feedUrl.startsWith("http://", ignoreCase = true) ||
                        feedUrl.startsWith("https://", ignoreCase = true)
                    ) {
                        results.putIfAbsent(
                            feedUrl,
                            OpmlFeedItem(
                                title = title.ifBlank { feedUrl },
                                feedUrl = feedUrl,
                                websiteUrl = websiteUrl,
                            ),
                        )
                    }
                }
                event = parser.next()
            }
        } catch (_: Exception) {
            // Fall back to lightweight attribute regex if malformed XML header exists
            val outlineRegex = Regex("<outline\\b([^>]+)>", RegexOption.IGNORE_CASE)
            val xmlUrlRegex = Regex("""xmlUrl\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
            val titleRegex = Regex("""(?:title|text)\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
            val htmlUrlRegex = Regex("""htmlUrl\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
            outlineRegex.findAll(xml).forEach { match ->
                val attrs = match.groupValues[1]
                val url = xmlUrlRegex.find(attrs)?.groupValues?.get(1)?.trim().orEmpty()
                if (url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)) {
                    val title = titleRegex.find(attrs)?.groupValues?.get(1)?.trim().orEmpty()
                    val html = htmlUrlRegex.find(attrs)?.groupValues?.get(1)?.trim().orEmpty()
                    results.putIfAbsent(url, OpmlFeedItem(title = title.ifBlank { url }, feedUrl = url, websiteUrl = html))
                }
            }
        }
        return results.values.toList()
    }

    fun buildOpmlXml(podcasts: List<PodcastEntity>): String {
        fun esc(s: String): String = s
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")

        return buildString {
            appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
            appendLine("""<opml version="2.0">""")
            appendLine("  <head>")
            appendLine("    <title>icasts Subscriptions</title>")
            appendLine("  </head>")
            appendLine("  <body>")
            podcasts.filter { it.feedUrl.isNotBlank() }.forEach { show ->
                val titleAttr = esc(show.title.ifBlank { show.feedUrl })
                val xmlAttr = esc(show.feedUrl)
                val htmlAttr = esc(show.websiteUrl)
                if (htmlAttr.isNotBlank()) {
                    appendLine("""    <outline type="rss" text="$titleAttr" title="$titleAttr" xmlUrl="$xmlAttr" htmlUrl="$htmlAttr" />""")
                } else {
                    appendLine("""    <outline type="rss" text="$titleAttr" title="$titleAttr" xmlUrl="$xmlAttr" />""")
                }
            }
            appendLine("  </body>")
            appendLine("</opml>")
        }.trimEnd()
    }
}
