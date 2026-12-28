package com.example.data.remote

import android.util.Xml
import com.example.data.model.EpisodeEntity
import com.example.data.model.PodcastEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Locale

data class ParsedFeed(
    val podcast: PodcastEntity,
    val episodes: List<EpisodeEntity>,
)

class RssFeedParser(private val okHttpClient: OkHttpClient) {

    suspend fun fetchAndParse(feedUrl: String): ParsedFeed = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(feedUrl)
            .header("User-Agent", "icasts/1.0 (Android; AntennaPod-compatible)")
            .build()
        val xml = okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("Feed returned HTTP ${response.code}")
            }
            response.body?.string() ?: error("Empty feed body")
        }
        parseXml(feedUrl, xml)
    }

    fun parseXml(feedUrl: String, xml: String): ParsedFeed {
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(StringReader(xml))

        var inItem = false
        var channelTitle = ""
        var channelAuthor = ""
        var channelDesc = ""
        var channelImage = ""
        var channelCategory = ""
        var channelLanguage = ""
        var channelLink = ""
        var channelExplicit = false

        val episodes = mutableListOf<EpisodeEntity>()

        var itemTitle = ""
        var itemDesc = ""
        var itemGuid = ""
        var itemAudioUrl = ""
        var itemFileSize = 0L
        var itemPubDate = 0L
        var itemDuration = 0L
        var itemImage = ""
        var itemTranscriptUrl: String? = null
        var itemTranscriptMime: String? = null
        var itemChaptersUrl: String? = null
        var itemExplicit = false
        var itemEpisodeNum: Int? = null
        var itemSeasonNum: Int? = null
        var itemVideoUrl: String? = null
        var inAlternateVideoEnclosure = false

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    val tag = parser.name.lowercase(Locale.US)
                    if (tag == "item" || tag == "entry") {
                        inItem = true
                        itemTitle = ""
                        itemDesc = ""
                        itemGuid = ""
                        itemAudioUrl = ""
                        itemFileSize = 0L
                        itemPubDate = 0L
                        itemDuration = 0L
                        itemImage = ""
                        itemTranscriptUrl = null
                        itemTranscriptMime = null
                        itemChaptersUrl = null
                        itemExplicit = false
                        itemEpisodeNum = null
                        itemSeasonNum = null
                        itemVideoUrl = null
                        inAlternateVideoEnclosure = false
                    } else if (!inItem) {
                        when (tag) {
                            "title" -> if (channelTitle.isBlank()) channelTitle = cleanText(safeNextText(parser))
                            "itunes:author", "author", "managingeditor" ->
                                if (channelAuthor.isBlank()) channelAuthor = cleanText(safeNextText(parser))
                            "description", "itunes:summary" ->
                                if (channelDesc.isBlank()) channelDesc = cleanText(safeNextText(parser))
                            "language" -> if (channelLanguage.isBlank()) channelLanguage = safeNextText(parser).trim()
                            "link" -> if (channelLink.isBlank()) {
                                val href = parser.getAttributeValue(null, "href")
                                channelLink = href ?: safeNextText(parser).trim()
                            }
                            "itunes:explicit" -> channelExplicit = parseExplicit(safeNextText(parser))
                            "itunes:image" -> {
                                val href = parser.getAttributeValue(null, "href")
                                if (!href.isNullOrBlank() && channelImage.isBlank()) channelImage = href
                            }
                            "itunes:category" -> {
                                val text = parser.getAttributeValue(null, "text")
                                if (!text.isNullOrBlank() && channelCategory.isBlank()) channelCategory = text
                            }
                            "url" -> {
                                val text = safeNextText(parser).trim()
                                if (channelImage.isBlank() && (text.startsWith("http://") || text.startsWith("https://"))) {
                                    channelImage = text
                                }
                            }
                        }
                    } else {
                        when (tag) {
                            "title" -> if (itemTitle.isBlank()) itemTitle = cleanText(safeNextText(parser))
                            "guid", "id" -> if (itemGuid.isBlank()) itemGuid = safeNextText(parser).trim()
                            "description", "content:encoded", "itunes:summary", "summary" -> {
                                val text = cleanText(safeNextText(parser))
                                if (text.length > itemDesc.length) itemDesc = text
                            }
                            "pubdate", "published", "updated" -> itemPubDate = parseDate(safeNextText(parser))
                            "itunes:duration" -> itemDuration = parseDurationMs(safeNextText(parser))
                            "itunes:explicit" -> itemExplicit = parseExplicit(safeNextText(parser))
                            "itunes:episode" -> itemEpisodeNum = safeNextText(parser).trim().toIntOrNull()
                            "itunes:season" -> itemSeasonNum = safeNextText(parser).trim().toIntOrNull()
                            "itunes:image" -> {
                                val href = parser.getAttributeValue(null, "href")
                                if (!href.isNullOrBlank()) itemImage = href
                            }
                            "enclosure" -> {
                                val url = parser.getAttributeValue(null, "url").orEmpty()
                                val type = parser.getAttributeValue(null, "type").orEmpty().lowercase(Locale.US)
                                val isVideo = type.startsWith("video/") || isDirectVideoUrl(url)
                                if (url.isNotBlank() && isVideo) {
                                    if (itemVideoUrl.isNullOrBlank()) itemVideoUrl = url
                                    if (itemAudioUrl.isBlank()) {
                                        itemAudioUrl = url
                                        itemFileSize = parser.getAttributeValue(null, "length")?.toLongOrNull() ?: 0L
                                    }
                                } else if (url.isNotBlank() && (type.isBlank() || type.startsWith("audio/") || url.contains(".mp3") || url.contains(".m4a"))) {
                                    itemAudioUrl = url
                                    itemFileSize = parser.getAttributeValue(null, "length")?.toLongOrNull() ?: 0L
                                }
                            }
                            "media:content" -> {
                                val url = parser.getAttributeValue(null, "url").orEmpty()
                                val type = parser.getAttributeValue(null, "type").orEmpty().lowercase(Locale.US)
                                val medium = parser.getAttributeValue(null, "medium").orEmpty().lowercase(Locale.US)
                                if (url.isNotBlank() && (medium == "video" || type.startsWith("video/") || isDirectVideoUrl(url))) {
                                    if (itemVideoUrl.isNullOrBlank()) itemVideoUrl = url
                                }
                            }
                            "podcast:alternateenclosure" -> {
                                val type = parser.getAttributeValue(null, "type").orEmpty().lowercase(Locale.US)
                                inAlternateVideoEnclosure = type.startsWith("video/") || type.contains("mpegurl")
                            }
                            "podcast:source" -> {
                                if (inAlternateVideoEnclosure) {
                                    val uri = parser.getAttributeValue(null, "uri").orEmpty()
                                    if (uri.isNotBlank() && itemVideoUrl.isNullOrBlank()) {
                                        itemVideoUrl = uri
                                    }
                                }
                            }
                            "podcast:transcript" -> {
                                val url = parser.getAttributeValue(null, "url")
                                val type = parser.getAttributeValue(null, "type").orEmpty()
                                if (!url.isNullOrBlank() && shouldPreferTranscript(itemTranscriptMime, type)) {
                                    itemTranscriptUrl = url
                                    itemTranscriptMime = type
                                }
                            }
                            "podcast:chapters" -> {
                                val url = parser.getAttributeValue(null, "url")
                                if (!url.isNullOrBlank()) itemChaptersUrl = url
                            }
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    val tag = parser.name.lowercase(Locale.US)
                    if (tag == "podcast:alternateenclosure") {
                        inAlternateVideoEnclosure = false
                    } else if ((tag == "item" || tag == "entry") && inItem) {
                        inItem = false
                        val resolvedVideo = itemVideoUrl?.takeIf { it.isNotBlank() }
                            ?: if (isDirectVideoUrl(itemAudioUrl)) itemAudioUrl else null
                            ?: extractEmbeddedDirectVideoUrl(itemDesc)
                        val resolvedAudio = itemAudioUrl.ifBlank { resolvedVideo.orEmpty() }
                        if (resolvedAudio.isNotBlank() && itemTitle.isNotBlank()) {
                            val episodeId = sha256("${feedUrl}|${itemGuid.ifBlank { resolvedAudio }}")
                            episodes.add(
                                EpisodeEntity(
                                    id = episodeId,
                                    podcastFeedUrl = feedUrl,
                                    podcastTitle = channelTitle.ifBlank { "Podcast" },
                                    title = itemTitle,
                                    description = itemDesc,
                                    audioUrl = resolvedAudio,
                                    artworkUrl = itemImage.ifBlank { channelImage },
                                    publishedAtMs = itemPubDate,
                                    durationMs = itemDuration,
                                    fileSizeBytes = itemFileSize,
                                    transcriptUrl = itemTranscriptUrl,
                                    transcriptMimeType = itemTranscriptMime,
                                    chaptersUrl = itemChaptersUrl,
                                    explicit = itemExplicit,
                                    episodeNumber = itemEpisodeNum,
                                    seasonNumber = itemSeasonNum,
                                    videoUrl = resolvedVideo,
                                )
                            )
                        }
                    }
                }
            }
            eventType = parser.next()
        }

        val podcast = PodcastEntity(
            feedUrl = feedUrl,
            title = channelTitle.ifBlank { "Untitled Podcast" },
            author = channelAuthor.ifBlank { "Unknown Creator" },
            description = channelDesc,
            artworkUrl = channelImage,
            category = channelCategory,
            language = channelLanguage,
            websiteUrl = channelLink,
            lastUpdatedMs = System.currentTimeMillis(),
            episodeCount = episodes.size,
            explicit = channelExplicit,
        )
        return ParsedFeed(podcast = podcast, episodes = episodes.sortedByDescending { it.publishedAtMs })
    }

    private fun safeNextText(parser: XmlPullParser): String {
        return try {
            parser.nextText()
        } catch (_: Exception) {
            ""
        }
    }

    private fun shouldPreferTranscript(currentMime: String?, newMime: String): Boolean {
        if (currentMime == null) return true
        if (newMime.contains("json", true) && !currentMime.contains("json", true)) return true
        if (newMime.contains("vtt", true) && currentMime.contains("plain", true)) return true
        if (newMime.contains("srt", true) && currentMime.contains("plain", true)) return true
        return false
    }

    private fun parseExplicit(value: String): Boolean {
        val v = value.trim().lowercase(Locale.US)
        return v == "yes" || v == "true" || v == "explicit"
    }

    private fun cleanText(raw: String): String {
        return raw
            .replace(Regex("<[^>]+>"), " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun parseDurationMs(raw: String): Long {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return 0L
        cleaned.toLongOrNull()?.let { return it * 1000L }
        val parts = cleaned.split(":").mapNotNull { it.toLongOrNull() }
        return when (parts.size) {
            3 -> ((parts[0] * 3600) + (parts[1] * 60) + parts[2]) * 1000L
            2 -> ((parts[0] * 60) + parts[1]) * 1000L
            1 -> parts[0] * 1000L
            else -> 0L
        }
    }

    private fun parseDate(raw: String): Long {
        val cleaned = raw.trim()
        val formats = listOf(
            "EEE, dd MMM yyyy HH:mm:ss Z",
            "EEE, d MMM yyyy HH:mm:ss Z",
            "EEE, dd MMM yyyy HH:mm:ss zzz",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "dd MMM yyyy HH:mm:ss Z",
        )
        for (pattern in formats) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US)
                sdf.parse(cleaned)?.time?.let { return it }
            } catch (_: Exception) {
            }
        }
        return 0L
    }

    private fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }.take(24)
    }
}

fun isDirectVideoUrl(url: String?): Boolean {
    if (url.isNullOrBlank()) return false
    val clean = url.substringBefore('?').substringBefore('#').lowercase(Locale.US)
    return clean.endsWith(".mp4") || clean.endsWith(".m4v") || clean.endsWith(".mov") ||
        clean.endsWith(".webm") || clean.endsWith(".m3u8")
}

private val DIRECT_VIDEO_REGEX = Regex(
    """https?://[^\s"'<>]+\.(?:mp4|m4v|mov|webm|m3u8)(?:\?[^\s"'<>]*)?""",
    RegexOption.IGNORE_CASE,
)

fun extractEmbeddedDirectVideoUrl(text: String): String? {
    return DIRECT_VIDEO_REGEX.find(text)?.value
}

