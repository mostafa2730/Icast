package com.example.ui.player

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import androidx.core.graphics.drawable.toBitmap
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.ui.components.containsArabic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

enum class QuoteCardTheme(val label: String) {
    COVER_GLOW("Cover Glow"),
    OBSIDIAN_GLASS("Obsidian Glass"),
}

@Immutable
data class QuoteCardData(
    val quoteText: String,
    val speaker: String? = null,
    val timestampLabel: String? = null,
    val episodeTitle: String,
    val podcastTitle: String,
    val artworkUrl: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val accentColor: Color,
)

/**
 * Pure helper to clamp quote length cleanly and produce a safe deterministic cache filename.
 */
fun normalizeQuoteText(raw: String, maxChars: Int = 340): String {
    val cleaned = raw.trim().replace(Regex("\\s+"), " ")
    if (cleaned.length <= maxChars) return cleaned
    val cut = cleaned.take(maxChars)
    val lastSpace = cut.lastIndexOf(' ')
    val base = if (lastSpace > maxChars * 0.65) cut.take(lastSpace) else cut
    return "${base.trimEnd(',', '.', ';', ':')}..."
}

fun buildQuoteCardFileName(seed: Long = System.currentTimeMillis()): String =
    "icasts_quote_${seed}.png"

/**
 * Off-screen 1080×1350 PNG renderer for shareable glass quote cards.
 * Uses Android StaticLayout so Arabic RTL quotes shape and wrap cleanly.
 */
object QuoteCardRenderer {
    private const val WIDTH = 1080
    private const val HEIGHT = 1350
    private const val CACHE_DIR_NAME = "shared_quotes"

    suspend fun renderAndShare(
        context: Context,
        data: QuoteCardData,
        theme: QuoteCardTheme,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val artworkBitmap = fetchArtworkBitmap(context, data.artworkUrl)
            val cardBitmap = renderBitmap(data, theme, artworkBitmap)
            val uri = saveToCacheAndGetUri(context, cardBitmap)
            cardBitmap.recycle()

            withContext(Dispatchers.Main) {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(
                        Intent.EXTRA_TEXT,
                        "“${normalizeQuoteText(data.quoteText, 240)}” — ${data.podcastTitle}",
                    )
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(shareIntent, "Share quote card").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chooser)
            }
        }
    }

    private suspend fun fetchArtworkBitmap(context: Context, url: String): Bitmap? {
        if (url.isBlank()) return null
        return try {
            val loader = ImageLoader(context)
            val req = ImageRequest.Builder(context)
                .data(url)
                .size(512, 512)
                .allowHardware(false)
                .build()
            val result = loader.execute(req)
            if (result is SuccessResult) {
                result.drawable.toBitmap(width = 360, height = 360, config = Bitmap.Config.ARGB_8888)
            } else null
        } catch (_: Exception) {
            null
        }
    }

    private fun renderBitmap(
        data: QuoteCardData,
        theme: QuoteCardTheme,
        artwork: Bitmap?,
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // 1. Background gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val bgColors = when (theme) {
            QuoteCardTheme.COVER_GLOW -> intArrayOf(
                darkenArgb(data.primaryColor.toArgb(), 0.72f),
                darkenArgb(data.secondaryColor.toArgb(), 0.42f),
                0xFF06070A.toInt(),
            )
            QuoteCardTheme.OBSIDIAN_GLASS -> intArrayOf(
                0xFF0D0F14.toInt(),
                0xFF040507.toInt(),
                0xFF000000.toInt(),
            )
        }
        bgPaint.shader = LinearGradient(
            0f, 0f, WIDTH.toFloat() * 0.45f, HEIGHT.toFloat(),
            bgColors, floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), bgPaint)

        // Ambient glow halo behind the glass card
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(
                if (theme == QuoteCardTheme.COVER_GLOW) 92 else 58,
                android.graphics.Color.red(data.accentColor.toArgb()),
                android.graphics.Color.green(data.accentColor.toArgb()),
                android.graphics.Color.blue(data.accentColor.toArgb()),
            )
        }
        canvas.drawCircle(WIDTH * 0.82f, HEIGHT * 0.22f, 340f, glowPaint)

        // 2. Frosted Liquid Glass card container
        val cardRect = RectF(72f, 92f, WIDTH - 72f, HEIGHT - 92f)
        val cardRadius = 64f
        val glassFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (theme == QuoteCardTheme.COVER_GLOW) {
                android.graphics.Color.argb(46, 255, 255, 255)
            } else {
                android.graphics.Color.argb(235, 20, 22, 24)
            }
        }
        canvas.drawRoundRect(cardRect, cardRadius, cardRadius, glassFill)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            shader = LinearGradient(
                cardRect.left, cardRect.top, cardRect.right, cardRect.bottom,
                intArrayOf(
                    android.graphics.Color.argb(120, 255, 255, 255),
                    android.graphics.Color.argb(38, 255, 255, 255),
                    android.graphics.Color.argb(
                        90,
                        android.graphics.Color.red(data.accentColor.toArgb()),
                        android.graphics.Color.green(data.accentColor.toArgb()),
                        android.graphics.Color.blue(data.accentColor.toArgb()),
                    ),
                ),
                null,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRoundRect(cardRect, cardRadius, cardRadius, borderPaint)

        // 3. Header row: artwork thumbnail + podcast title + episode title
        val innerLeft = cardRect.left + 68f
        val innerRight = cardRect.right - 68f
        val artSize = 148f
        val artTop = cardRect.top + 68f
        val artRect = RectF(innerLeft, artTop, innerLeft + artSize, artTop + artSize)
        if (artwork != null) {
            val scaled = Bitmap.createScaledBitmap(artwork, artSize.toInt(), artSize.toInt(), true)
            val artPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            }
            canvas.save()
            canvas.translate(artRect.left, artRect.top)
            canvas.drawRoundRect(RectF(0f, 0f, artSize, artSize), 34f, 34f, artPaint)
            canvas.restore()
            if (scaled != artwork) scaled.recycle()
        } else {
            val fallbackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = data.accentColor.toArgb()
            }
            canvas.drawRoundRect(artRect, 34f, 34f, fallbackPaint)
        }

        val headerTextLeft = artRect.right + 34f
        val headerWidth = (innerRight - headerTextLeft).toInt().coerceAtLeast(100)
        val showPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val epPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(190, 255, 255, 255)
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val showLayout = buildStaticLayout(data.podcastTitle, showPaint, headerWidth, maxLines = 1, rtl = containsArabic(data.podcastTitle))
        val epLayout = buildStaticLayout(data.episodeTitle, epPaint, headerWidth, maxLines = 2, rtl = containsArabic(data.episodeTitle))

        canvas.save()
        canvas.translate(headerTextLeft, artTop + 20f)
        showLayout.draw(canvas)
        canvas.translate(0f, showLayout.height + 10f)
        epLayout.draw(canvas)
        canvas.restore()

        // 4. Oversized quote glyph + body text (RTL-aware)
        val normalizedQuote = normalizeQuoteText(data.quoteText, 320)
        val isRtl = containsArabic(normalizedQuote)
        val quoteMarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = data.accentColor.toArgb()
            textSize = 148f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        canvas.drawText("“", innerLeft - 6f, artTop + artSize + 150f, quoteMarkPaint)

        val quoteSize = when {
            normalizedQuote.length > 220 -> 46f
            normalizedQuote.length > 130 -> 54f
            else -> 64f
        }
        val quotePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = quoteSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val quoteWidth = (innerRight - innerLeft).toInt().coerceAtLeast(200)
        val quoteLayout = buildStaticLayout(normalizedQuote, quotePaint, quoteWidth, maxLines = 9, rtl = isRtl)
        val quoteZoneTop = artTop + artSize + 190f
        val quoteZoneBottom = cardRect.bottom - 180f
        val centeredY = quoteZoneTop + ((quoteZoneBottom - quoteZoneTop - quoteLayout.height) * 0.42f).coerceAtLeast(0f)

        canvas.save()
        canvas.translate(innerLeft, centeredY)
        quoteLayout.draw(canvas)
        canvas.restore()

        // 5. Footer metadata: speaker + timestamp badge + icasts brand mark
        val footerY = cardRect.bottom - 108f
        val metaParts = listOfNotNull(
            data.speaker?.takeIf { it.isNotBlank() },
            data.timestampLabel?.takeIf { it.isNotBlank() },
        ).joinToString(" • ")

        if (metaParts.isNotBlank()) {
            val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.argb(40, 255, 255, 255)
            }
            val metaTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = data.accentColor.toArgb()
                textSize = 28f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val textW = metaTextPaint.measureText(metaParts).coerceAtMost(560f)
            val pillRect = RectF(innerLeft, footerY - 38f, innerLeft + textW + 52f, footerY + 26f)
            canvas.drawRoundRect(pillRect, 36f, 36f, pillPaint)
            canvas.drawText(metaParts, innerLeft + 26f, footerY + 4f, metaTextPaint)
        }

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(215, 255, 255, 255)
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("icasts", innerRight, footerY + 6f, brandPaint)

        return bitmap
    }

    private fun buildStaticLayout(
        text: String,
        paint: TextPaint,
        width: Int,
        maxLines: Int,
        rtl: Boolean,
    ): StaticLayout {
        val alignment = if (rtl) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setAlignment(alignment)
            .setTextDirection(if (rtl) TextDirectionHeuristics.RTL else TextDirectionHeuristics.LTR)
            .setLineSpacing(10f, 1.15f)
            .setMaxLines(maxLines)
            .setIncludePad(false)
            .build()
    }

    private fun saveToCacheAndGetUri(context: Context, bitmap: Bitmap): Uri {
        val dir = File(context.cacheDir, CACHE_DIR_NAME).apply { mkdirs() }
        // Keep cache tidy (max 8 previous images)
        dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(8)?.forEach { it.delete() }
        val outFile = File(dir, buildQuoteCardFileName())
        FileOutputStream(outFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 96, stream)
        }
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile,
        )
    }

    private fun darkenArgb(argb: Int, factor: Float): Int {
        val r = (android.graphics.Color.red(argb) * factor).toInt().coerceIn(0, 255)
        val g = (android.graphics.Color.green(argb) * factor).toInt().coerceIn(0, 255)
        val b = (android.graphics.Color.blue(argb) * factor).toInt().coerceIn(0, 255)
        return android.graphics.Color.rgb(r, g, b)
    }
}
