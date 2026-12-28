package com.example

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.data.local.AppearancePreferences
import com.example.data.local.IcastsDatabase
import com.example.data.remote.ItunesApiService
import com.example.data.remote.PodcastDownloader
import com.example.data.remote.RssFeedParser
import com.example.data.remote.TranscriptAndChaptersFetcher
import com.example.data.repository.PodcastRepository
import com.example.player.AudioOutputMonitor
import com.example.player.PlayerController
import com.example.worker.SyncScheduler
import com.squareup.moshi.Moshi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

class AppContainer(app: Application) {
    val sharedOkHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .addInterceptor(
            HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC }
        )
        .build()

    private val moshi: Moshi = Moshi.Builder().build()

    private val itunesApi: ItunesApiService = Retrofit.Builder()
        .baseUrl("https://itunes.apple.com/")
        .client(sharedOkHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(ItunesApiService::class.java)

    val database: IcastsDatabase = IcastsDatabase.getInstance(app)
    val appearancePreferences = AppearancePreferences(app)

    val repository = PodcastRepository(
        dao = database.dao(),
        api = itunesApi,
        rssParser = RssFeedParser(sharedOkHttpClient),
        transcriptFetcher = TranscriptAndChaptersFetcher(sharedOkHttpClient),
        downloader = PodcastDownloader(app, sharedOkHttpClient),
    )

    val playerController = PlayerController(app, repository)
    val audioOutputMonitor = AudioOutputMonitor(app)
}

class IcastsApplication : Application(), ImageLoaderFactory {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        appScope.launch {
            try {
                val settings = container.appearancePreferences.settingsFlow.first()
                SyncScheduler.scheduleOrCancel(this@IcastsApplication, settings)
            } catch (_: Exception) {
                // Non-fatal if WorkManager initialization fails in unit tests
            }
        }
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .okHttpClient { container.sharedOkHttpClient }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("icasts_image_cache"))
                    .maxSizeBytes(120L * 1024L * 1024L)
                    .build()
            }
            .respectCacheHeaders(false)
            .crossfade(180)
            .build()
    }
}
