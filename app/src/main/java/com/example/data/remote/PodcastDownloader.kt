package com.example.data.remote

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

data class DownloadResult(
    val localPath: String,
    val byteCount: Long,
)

class PodcastDownloader(
    private val context: Context,
    private val okHttpClient: OkHttpClient,
) {
    private val downloadsDir: File by lazy {
        File(context.filesDir, "episodes").apply { if (!exists()) mkdirs() }
    }

    suspend fun downloadEpisode(
        episodeId: String,
        audioUrl: String,
        onProgress: (Float) -> Unit,
    ): DownloadResult = withContext(Dispatchers.IO) {
        val ext = when {
            audioUrl.contains(".m4a", true) -> "m4a"
            audioUrl.contains(".ogg", true) -> "ogg"
            audioUrl.contains(".opus", true) -> "opus"
            else -> "mp3"
        }
        val target = File(downloadsDir, "$episodeId.$ext")
        val temp = File(downloadsDir, "$episodeId.$ext.part")

        val request = Request.Builder()
            .url(audioUrl)
            .header("User-Agent", "icasts/1.0")
            .build()

        okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("Download failed (HTTP ${response.code})")
            val body = response.body ?: error("Empty audio response")
            val total = body.contentLength()
            var copied = 0L
            body.byteStream().use { input ->
                FileOutputStream(temp).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var read: Int
                    var lastEmitted = -1f
                    while (input.read(buffer).also { read = it } != -1) {
                        output.write(buffer, 0, read)
                        copied += read
                        if (total > 0L) {
                            val progress = (copied.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                            if (progress - lastEmitted >= 0.02f || progress >= 1f) {
                                lastEmitted = progress
                                onProgress(progress)
                            }
                        }
                    }
                    output.flush()
                }
            }
            if (target.exists()) target.delete()
            temp.renameTo(target)
            onProgress(1f)
            DownloadResult(localPath = target.absolutePath, byteCount = target.length())
        }
    }

    fun deleteFile(path: String?) {
        if (path.isNullOrBlank()) return
        try {
            File(path).takeIf { it.exists() }?.delete()
        } catch (_: Exception) {
        }
    }
}
