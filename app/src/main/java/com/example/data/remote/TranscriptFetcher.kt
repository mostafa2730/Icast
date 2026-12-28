package com.example.data.remote

import com.example.data.model.ChapterItem
import com.example.data.model.TranscriptSegment
import com.example.data.model.TranscriptWord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

class TranscriptAndChaptersFetcher(private val okHttpClient: OkHttpClient) {

    suspend fun fetchTranscript(url: String, mimeType: String?): List<TranscriptSegment> =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "icasts/1.0")
                .build()
            val body = okHttpClient.newCall(request).execute().use { res ->
                if (!res.isSuccessful) error("Transcript HTTP ${res.code}")
                res.body?.string().orEmpty()
            }
            if (body.isBlank()) return@withContext emptyList()
            parseTranscriptString(body, url, mimeType)
        }

    fun fetchTranscriptStream(url: String, mimeType: String?): Flow<List<TranscriptSegment>> = flow {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "icasts/1.0")
            .build()
        okHttpClient.newCall(request).execute().use { res ->
            if (!res.isSuccessful) error("Transcript HTTP ${res.code}")
            val bodyStream = res.body?.byteStream() ?: run {
                emit(emptyList())
                return@use
            }
            val reader = bodyStream.bufferedReader()
            val lowerMime = mimeType.orEmpty().lowercase()
            val lowerUrl = url.lowercase()
            val firstLine = reader.readLine()
            if (firstLine == null) {
                emit(emptyList())
                return@use
            }
            val isJson = lowerMime.contains("json") || lowerUrl.endsWith(".json") || firstLine.trimStart().startsWith("{")
            if (isJson) {
                val full = buildString {
                    appendLine(firstLine)
                    append(reader.readText())
                }
                val parsed = parsePodcastJsonTranscript(full)
                if (parsed.size > 24) {
                    var emittedCount = 0
                    while (emittedCount < parsed.size) {
                        emittedCount = (emittedCount + 16).coerceAtMost(parsed.size)
                        emit(parsed.subList(0, emittedCount).toList())
                    }
                } else {
                    emit(parsed)
                }
                return@use
            }

            val isVttOrSrt = lowerMime.contains("vtt") ||
                lowerMime.contains("srt") ||
                lowerUrl.endsWith(".vtt") ||
                lowerUrl.endsWith(".srt") ||
                firstLine.trimStart().startsWith("WEBVTT", ignoreCase = true)

            if (isVttOrSrt) {
                val segments = mutableListOf<TranscriptSegment>()
                var pendingRange: Pair<Long, Long>? = null
                val rawCueLines = mutableListOf<String>()
                var lastEmittedSize = 0

                fun flushCue() {
                    val range = pendingRange ?: return
                    val seg = buildVttOrSrtSegment(range.first, range.second, rawCueLines)
                    if (seg != null) segments.add(seg)
                    pendingRange = null
                    rawCueLines.clear()
                }

                var currentLine: String? = firstLine
                while (currentLine != null) {
                    val trimmed = currentLine.trim()
                    val matchedRange = parseCueTimeRange(trimmed)
                    if (matchedRange != null) {
                        flushCue()
                        pendingRange = matchedRange
                    } else if (trimmed.isEmpty()) {
                        flushCue()
                        if (segments.size - lastEmittedSize >= 10) {
                            lastEmittedSize = segments.size
                            emit(segments.toList())
                        }
                    } else if (pendingRange != null) {
                        rawCueLines.add(currentLine)
                    }
                    currentLine = reader.readLine()
                }
                flushCue()
                emit(segments.toList())
            } else {
                val segments = mutableListOf<TranscriptSegment>()
                var idx = 0
                var currentLine: String? = firstLine
                var lastEmittedSize = 0
                while (currentLine != null) {
                    val clean = currentLine.replace(Regex("<[^>]+>"), "").trim()
                    if (clean.isNotEmpty()) {
                        segments.add(
                            TranscriptSegment(
                                startMs = idx * 5000L,
                                endMs = (idx + 1) * 5000L,
                                text = clean,
                            )
                        )
                        idx++
                        if (segments.size - lastEmittedSize >= 12) {
                            lastEmittedSize = segments.size
                            emit(segments.toList())
                        }
                    }
                    currentLine = reader.readLine()
                }
                emit(segments.toList())
            }
        }
    }.flowOn(Dispatchers.IO)

    internal fun parseTranscriptString(body: String, url: String, mimeType: String?): List<TranscriptSegment> {
        val lowerMime = mimeType.orEmpty().lowercase()
        val lowerUrl = url.lowercase()
        return when {
            lowerMime.contains("json") || lowerUrl.endsWith(".json") || body.trimStart().startsWith("{") ->
                parsePodcastJsonTranscript(body)
            lowerMime.contains("vtt") || lowerUrl.endsWith(".vtt") || body.trimStart().startsWith("WEBVTT", ignoreCase = true) ->
                parseVttOrSrt(body)
            lowerMime.contains("srt") || lowerUrl.endsWith(".srt") ->
                parseVttOrSrt(body)
            else -> parsePlainText(body)
        }
    }

    suspend fun fetchChapters(url: String): List<ChapterItem> = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "icasts/1.0")
            .build()
        val body = okHttpClient.newCall(request).execute().use { res ->
            if (!res.isSuccessful) return@withContext emptyList()
            res.body?.string().orEmpty()
        }
        try {
            val root = JSONObject(body)
            val arr = root.optJSONArray("chapters") ?: return@withContext emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val startSec = obj.optDouble("startTime", 0.0)
                    val title = obj.optString("title").ifBlank { "Chapter ${i + 1}" }
                    add(
                        ChapterItem(
                            startMs = (startSec * 1000.0).toLong(),
                            title = title,
                            imageUrl = obj.optString("img").takeIf { it.isNotBlank() },
                            url = obj.optString("url").takeIf { it.isNotBlank() },
                        )
                    )
                }
            }.sortedBy { it.startMs }
        } catch (_: Exception) {
            emptyList()
        }
    }

    internal fun parsePodcastJsonTranscript(raw: String): List<TranscriptSegment> {
        return try {
            val root = JSONObject(raw)
            val segments = root.optJSONArray("segments") ?: return emptyList()
            buildList {
                for (i in 0 until segments.length()) {
                    val obj = segments.optJSONObject(i) ?: continue
                    val body = obj.optString("body").trim()
                    if (body.isEmpty()) continue
                    val segStartMs = (obj.optDouble("startTime", 0.0) * 1000.0).toLong()
                    val segEndMs = (obj.optDouble("endTime", obj.optDouble("startTime", 0.0) + 4.0) * 1000.0).toLong()
                    val wordsArr = obj.optJSONArray("words")
                    val words = if (wordsArr != null && wordsArr.length() > 0) {
                        buildList(wordsArr.length()) {
                            for (w in 0 until wordsArr.length()) {
                                val wObj = wordsArr.optJSONObject(w) ?: continue
                                val wText = (wObj.optString("word").ifBlank { wObj.optString("body") }).trim()
                                if (wText.isNotEmpty()) {
                                    val ws = (wObj.optDouble("startTime", segStartMs / 1000.0) * 1000.0).toLong()
                                    val we = (wObj.optDouble("endTime", (ws + 400L) / 1000.0) * 1000.0).toLong()
                                    add(TranscriptWord(startMs = ws, endMs = we.coerceAtLeast(ws), text = wText))
                                }
                            }
                        }
                    } else {
                        emptyList()
                    }
                    add(
                        TranscriptSegment(
                            startMs = segStartMs,
                            endMs = segEndMs,
                            text = body,
                            speaker = obj.optString("speaker").takeIf { it.isNotBlank() },
                            words = words,
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    internal fun parseVttOrSrt(raw: String): List<TranscriptSegment> {
        val lines = raw.lines()
        val result = mutableListOf<TranscriptSegment>()
        var i = 0
        while (i < lines.size) {
            val line = lines[i].trim()
            val range = parseCueTimeRange(line)
            if (range != null) {
                val cueLines = mutableListOf<String>()
                i++
                while (i < lines.size && lines[i].isNotBlank()) {
                    cueLines.add(lines[i])
                    i++
                }
                buildVttOrSrtSegment(range.first, range.second, cueLines)?.let(result::add)
            }
            i++
        }
        return result
    }

    private fun parseCueTimeRange(line: String): Pair<Long, Long>? {
        val timeRegex = Regex("""(\d{1,2}:)?\d{2}:\d{2}[.,]\d{3}\s*-->\s*(\d{1,2}:)?\d{2}:\d{2}[.,]\d{3}""")
        val match = timeRegex.find(line)?.value ?: return null
        val parts = match.split("-->").map { it.trim() }
        if (parts.size < 2) return null
        return parseTimestampMs(parts[0]) to parseTimestampMs(parts[1])
    }

    private fun buildVttOrSrtSegment(
        startMs: Long,
        endMs: Long,
        rawLines: List<String>,
    ): TranscriptSegment? {
        if (rawLines.isEmpty()) return null
        val joinedRaw = rawLines.joinToString(" ").trim()
        var speaker: String? = null
        val voiceMatch = Regex("""<v\s+([^>]+)>""").find(joinedRaw)
        if (voiceMatch != null) {
            speaker = voiceMatch.groupValues[1].trim().takeIf { it.isNotEmpty() }
        }
        val inlineTsRegex = Regex("""<(\d{1,2}:)?\d{2}:\d{2}[.,]\d{3}>""")
        val words = if (inlineTsRegex.containsMatchIn(joinedRaw)) {
            extractVttInlineWords(joinedRaw, startMs, endMs)
        } else {
            emptyList()
        }
        val cleanText = joinedRaw
            .replace(Regex("<[^>]+>"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (cleanText.isEmpty()) return null
        return TranscriptSegment(
            startMs = startMs,
            endMs = endMs.coerceAtLeast(startMs),
            text = cleanText,
            speaker = speaker,
            words = words,
        )
    }

    private fun extractVttInlineWords(
        rawCue: String,
        cueStartMs: Long,
        cueEndMs: Long,
    ): List<TranscriptWord> {
        val tsRegex = Regex("""<((\d{1,2}:)?\d{2}:\d{2}[.,]\d{3})>""")
        val strippedVoiceAndTags = rawCue.replace(Regex("""<(?!(\d{1,2}:)?\d{2}:\d{2}[.,]\d{3}>)[^>]+>"""), "")
        val matches = tsRegex.findAll(strippedVoiceAndTags).toList()
        if (matches.isEmpty()) return emptyList()

        val collected = mutableListOf<TranscriptWord>()
        val leading = strippedVoiceAndTags.substring(0, matches.first().range.first)
            .replace(Regex("\\s+"), " ")
            .trim()
        val firstTs = parseTimestampMs(matches.first().groupValues[1])
        if (leading.isNotEmpty()) {
            leading.split(' ').filter { it.isNotBlank() }.forEach { token ->
                collected.add(TranscriptWord(startMs = cueStartMs, endMs = firstTs.coerceAtLeast(cueStartMs), text = token))
            }
        }
        matches.forEachIndexed { idx, match ->
            val tsStart = parseTimestampMs(match.groupValues[1])
            val nextSliceStart = match.range.last + 1
            val nextSliceEnd = matches.getOrNull(idx + 1)?.range?.first ?: strippedVoiceAndTags.length
            val nextTs = matches.getOrNull(idx + 1)?.let { parseTimestampMs(it.groupValues[1]) } ?: cueEndMs.coerceAtLeast(tsStart)
            val chunk = strippedVoiceAndTags.substring(nextSliceStart, nextSliceEnd)
                .replace(Regex("\\s+"), " ")
                .trim()
            if (chunk.isNotEmpty()) {
                chunk.split(' ').filter { it.isNotBlank() }.forEach { token ->
                    collected.add(TranscriptWord(startMs = tsStart, endMs = nextTs.coerceAtLeast(tsStart), text = token))
                }
            }
        }
        return collected
    }

    private fun parsePlainText(raw: String): List<TranscriptSegment> {
        return raw.lineSequence()
            .map { it.replace(Regex("<[^>]+>"), "").trim() }
            .filter { it.isNotEmpty() }
            .mapIndexed { idx, line ->
                TranscriptSegment(startMs = idx * 5000L, endMs = (idx + 1) * 5000L, text = line)
            }
            .toList()
    }

    private fun parseTimestampMs(raw: String): Long {
        val normalized = raw.replace(',', '.')
        val secAndMs = normalized.split(".")
        val ms = secAndMs.getOrNull(1)?.take(3)?.padEnd(3, '0')?.toLongOrNull() ?: 0L
        val hms = secAndMs[0].split(":").mapNotNull { it.toLongOrNull() }
        val totalSeconds = when (hms.size) {
            3 -> hms[0] * 3600 + hms[1] * 60 + hms[2]
            2 -> hms[0] * 60 + hms[1]
            else -> hms.firstOrNull() ?: 0L
        }
        return totalSeconds * 1000L + ms
    }
}
