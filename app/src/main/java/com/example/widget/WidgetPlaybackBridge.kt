package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.widget.RemoteViews
import androidx.core.graphics.drawable.toBitmap
import coil.Coil
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

data class WidgetPlaybackSnapshot(
    val title: String = "icasts",
    val subtitle: String = "Tap to open podcasts",
    val artworkUrl: String = "",
    val isPlaying: Boolean = false,
    val progressPermille: Int = 0,
    val skipBackSeconds: Int = 10,
    val skipForwardSeconds: Int = 10,
)

object WidgetPlaybackBridge {

    private const val PREFS_NAME = "icasts_widget_state"
    private const val KEY_TITLE = "title"
    private const val KEY_SUBTITLE = "subtitle"
    private const val KEY_ARTWORK_URL = "artwork_url"
    private const val KEY_IS_PLAYING = "is_playing"
    private const val KEY_PROGRESS = "progress_permille"
    private const val KEY_SKIP_BACK = "skip_back_sec"
    private const val KEY_SKIP_FORWARD = "skip_forward_sec"

    private val bridgeScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var cachedArtworkUrl: String = ""

    @Volatile
    private var cachedArtworkBitmap: Bitmap? = null

    fun saveAndRefresh(
        context: Context,
        title: String,
        subtitle: String,
        artworkUrl: String,
        isPlaying: Boolean,
        positionMs: Long = -1L,
        durationMs: Long = -1L,
        skipBackSeconds: Int? = null,
        skipForwardSeconds: Int? = null,
    ) {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val computedProgress = if (positionMs >= 0L && durationMs > 0L) {
            ((positionMs.toFloat() / durationMs.toFloat()) * 1000f).toInt().coerceIn(0, 1000)
        } else {
            prefs.getInt(KEY_PROGRESS, 0)
        }
        val backSec = (skipBackSeconds ?: prefs.getInt(KEY_SKIP_BACK, 10)).coerceIn(5, 120)
        val fwdSec = (skipForwardSeconds ?: prefs.getInt(KEY_SKIP_FORWARD, 10)).coerceIn(5, 120)

        val snapshot = WidgetPlaybackSnapshot(
            title = title.ifBlank { "icasts" },
            subtitle = subtitle.ifBlank { "Ready to play" },
            artworkUrl = artworkUrl,
            isPlaying = isPlaying,
            progressPermille = computedProgress,
            skipBackSeconds = backSec,
            skipForwardSeconds = fwdSec,
        )
        prefs.edit()
            .putString(KEY_TITLE, snapshot.title)
            .putString(KEY_SUBTITLE, snapshot.subtitle)
            .putString(KEY_ARTWORK_URL, snapshot.artworkUrl)
            .putBoolean(KEY_IS_PLAYING, snapshot.isPlaying)
            .putInt(KEY_PROGRESS, snapshot.progressPermille)
            .putInt(KEY_SKIP_BACK, snapshot.skipBackSeconds)
            .putInt(KEY_SKIP_FORWARD, snapshot.skipForwardSeconds)
            .apply()

        pushToAllWidgets(appContext, snapshot, cachedArtworkBitmap.takeIf { cachedArtworkUrl == artworkUrl })

        if (artworkUrl.isNotBlank() && artworkUrl != cachedArtworkUrl) {
            bridgeScope.launch {
                val rounded = loadRoundedArtwork(appContext, artworkUrl)
                if (rounded != null) {
                    cachedArtworkUrl = artworkUrl
                    cachedArtworkBitmap = rounded
                    pushToAllWidgets(appContext, loadSnapshot(appContext), rounded)
                }
            }
        }
    }

    fun updateSkipIntervalsAndRefresh(
        context: Context,
        skipBackSeconds: Int,
        skipForwardSeconds: Int,
    ) {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putInt(KEY_SKIP_BACK, skipBackSeconds.coerceIn(5, 120))
            .putInt(KEY_SKIP_FORWARD, skipForwardSeconds.coerceIn(5, 120))
            .apply()
        refreshAllWidgets(appContext)
    }

    fun loadSnapshot(context: Context): WidgetPlaybackSnapshot {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return WidgetPlaybackSnapshot(
            title = prefs.getString(KEY_TITLE, "icasts") ?: "icasts",
            subtitle = prefs.getString(KEY_SUBTITLE, "Tap to open podcasts") ?: "Tap to open podcasts",
            artworkUrl = prefs.getString(KEY_ARTWORK_URL, "") ?: "",
            isPlaying = prefs.getBoolean(KEY_IS_PLAYING, false),
            progressPermille = prefs.getInt(KEY_PROGRESS, 0).coerceIn(0, 1000),
            skipBackSeconds = prefs.getInt(KEY_SKIP_BACK, 10).coerceIn(5, 120),
            skipForwardSeconds = prefs.getInt(KEY_SKIP_FORWARD, 10).coerceIn(5, 120),
        )
    }

    fun refreshAllWidgets(context: Context) {
        val appContext = context.applicationContext
        val snapshot = loadSnapshot(appContext)
        pushToAllWidgets(
            appContext,
            snapshot,
            cachedArtworkBitmap.takeIf { cachedArtworkUrl == snapshot.artworkUrl && snapshot.artworkUrl.isNotBlank() },
        )
        if (snapshot.artworkUrl.isNotBlank() && cachedArtworkUrl != snapshot.artworkUrl) {
            bridgeScope.launch {
                val rounded = loadRoundedArtwork(appContext, snapshot.artworkUrl)
                if (rounded != null) {
                    cachedArtworkUrl = snapshot.artworkUrl
                    cachedArtworkBitmap = rounded
                    pushToAllWidgets(appContext, loadSnapshot(appContext), rounded)
                }
            }
        }
    }

    private fun pushToAllWidgets(
        context: Context,
        snapshot: WidgetPlaybackSnapshot,
        artworkBitmap: Bitmap?,
    ) {
        val manager = AppWidgetManager.getInstance(context) ?: return
        val component = ComponentName(context, IcastsWidgetProvider::class.java)
        val ids = manager.getAppWidgetIds(component)
        if (ids.isEmpty()) return

        val views = RemoteViews(context.packageName, R.layout.widget_now_playing).apply {
            setTextViewText(R.id.widget_title, snapshot.title)
            setTextViewText(R.id.widget_subtitle, snapshot.subtitle)
            setTextColor(R.id.widget_subtitle, Color.parseColor("#CCAEAEB2"))
            setTextViewText(R.id.widget_btn_prev, "-${snapshot.skipBackSeconds}")
            setTextViewText(R.id.widget_btn_next, "+${snapshot.skipForwardSeconds}")
            setProgressBar(R.id.widget_progress, 1000, snapshot.progressPermille, false)
            setImageViewResource(
                R.id.widget_btn_play_pause,
                if (snapshot.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
            )

            if (artworkBitmap != null) {
                setImageViewBitmap(R.id.widget_artwork, artworkBitmap)
            } else {
                setImageViewResource(R.id.widget_artwork, R.mipmap.ic_launcher)
            }

            val piFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN_PLAYER, true)
            }
            setOnClickPendingIntent(
                R.id.widget_glass_container,
                PendingIntent.getActivity(context, 2001, openAppIntent, piFlags),
            )

            setOnClickPendingIntent(
                R.id.widget_btn_prev,
                buildActionBroadcast(context, IcastsWidgetProvider.ACTION_PREV, 2002, piFlags),
            )
            setOnClickPendingIntent(
                R.id.widget_btn_play_pause,
                buildActionBroadcast(context, IcastsWidgetProvider.ACTION_PLAY_PAUSE, 2003, piFlags),
            )
            setOnClickPendingIntent(
                R.id.widget_btn_next,
                buildActionBroadcast(context, IcastsWidgetProvider.ACTION_NEXT, 2004, piFlags),
            )
        }

        ids.forEach { appWidgetId ->
            manager.updateAppWidget(appWidgetId, views)
        }
    }

    private fun buildActionBroadcast(
        context: Context,
        action: String,
        requestCode: Int,
        flags: Int,
    ): PendingIntent {
        val intent = Intent(context, IcastsWidgetProvider::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(context, requestCode, intent, flags)
    }

    private suspend fun loadRoundedArtwork(context: Context, url: String): Bitmap? {
        return try {
            val loader = Coil.imageLoader(context)
            val request = ImageRequest.Builder(context)
                .data(url)
                .size(192, 192)
                .allowHardware(false)
                .build()
            val result = loader.execute(request) as? SuccessResult ?: return null
            val raw = result.drawable.toBitmap(192, 192, Bitmap.Config.ARGB_8888)
            roundBitmapCorners(raw, 28f)
        } catch (_: Exception) {
            null
        }
    }

    private fun roundBitmapCorners(source: Bitmap, radiusPx: Float): Bitmap {
        val output = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = BitmapShader(source, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        val rect = RectF(0f, 0f, source.width.toFloat(), source.height.toFloat())
        canvas.drawRoundRect(rect, radiusPx, radiusPx, paint)
        return output
    }

    const val EXTRA_OPEN_PLAYER = "icasts_open_player"
}
