package com.example.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.IcastsApplication
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppearanceSettings
import com.example.data.repository.SyncResult
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class PodcastSyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? IcastsApplication ?: return Result.failure()
        val settings = app.container.appearancePreferences.settingsFlow.first()
        val unmetered = isUnmeteredNetwork(applicationContext)

        return try {
            val result = app.container.repository.syncSubscribedFeeds(
                autoDownloadOnWifi = settings.autoDownloadWifiOnly,
                autoCleanPlayed = settings.autoCleanPlayedDownloads,
                isUnmeteredNetwork = unmetered,
            )
            app.container.appearancePreferences.updateLastSyncTimestamp(System.currentTimeMillis())
            if (settings.newEpisodeNotificationsEnabled && result.notifiableNewCount > 0) {
                postNewEpisodesNotification(applicationContext, result)
            }
            Result.success()
        } catch (_: Exception) {
            if (runAttemptCount < 2) Result.retry() else Result.failure()
        }
    }

    private fun postNewEpisodesNotification(context: Context, result: SyncResult) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_NEW_EPISODES,
                "New Episodes",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Alerts when followed podcasts publish new episodes."
            }
            manager.createNotificationChannel(channel)
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            result.newestEpisodeId?.let { putExtra(EXTRA_EPISODE_ID, it) }
            result.newestFeedUrl?.let { putExtra(EXTRA_FEED_URL, it) }
        }
        val piFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val pendingIntent = PendingIntent.getActivity(context, 1001, launchIntent, piFlags)

        val title = if (result.notifiableNewCount == 1) {
            result.newestPodcastTitle?.ifBlank { "New episode available" } ?: "New episode available"
        } else {
            "${result.notifiableNewCount} new episodes available"
        }
        val body = buildString {
            if (!result.newestEpisodeTitle.isNullOrBlank()) {
                append(result.newestEpisodeTitle)
            } else {
                append("Fresh updates from your followed shows")
            }
            if (result.downloadedCount > 0) {
                append(" • ${result.downloadedCount} saved for offline")
            }
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_NEW_EPISODES)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setGroup(GROUP_KEY_EPISODES)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_SYNC, notification)
        } catch (_: SecurityException) {
            // Permission revoked concurrently
        }
    }

    companion object {
        const val UNIQUE_PERIODIC_WORK = "icasts_periodic_feed_sync"
        const val UNIQUE_ONETIME_WORK = "icasts_onetime_feed_sync"
        const val EXTRA_EPISODE_ID = "icasts_extra_episode_id"
        const val EXTRA_FEED_URL = "icasts_extra_feed_url"
        private const val CHANNEL_NEW_EPISODES = "icasts_new_episodes"
        private const val GROUP_KEY_EPISODES = "icasts_episodes_group"
        private const val NOTIFICATION_ID_SYNC = 4102

        fun isUnmeteredNetwork(context: Context): Boolean {
            val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
        }
    }
}

object SyncScheduler {

    fun scheduleOrCancel(context: Context, settings: AppearanceSettings) {
        val workManager = WorkManager.getInstance(context)
        if (!settings.backgroundSyncEnabled) {
            workManager.cancelUniqueWork(PodcastSyncWorker.UNIQUE_PERIODIC_WORK)
            return
        }

        val intervalHours = settings.syncIntervalHours.coerceIn(3, 12).toLong()
        val networkType = if (settings.autoDownloadWifiOnly) {
            NetworkType.UNMETERED
        } else {
            NetworkType.CONNECTED
        }

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(networkType)
            .setRequiresBatteryNotLow(true)
            .build()

        val periodicRequest = PeriodicWorkRequestBuilder<PodcastSyncWorker>(
            repeatInterval = intervalHours,
            repeatIntervalTimeUnit = TimeUnit.HOURS,
        )
            .setConstraints(constraints)
            .build()

        workManager.enqueueUniquePeriodicWork(
            PodcastSyncWorker.UNIQUE_PERIODIC_WORK,
            ExistingPeriodicWorkPolicy.UPDATE,
            periodicRequest,
        )
    }

    fun enqueueImmediateSync(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<PodcastSyncWorker>()
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            PodcastSyncWorker.UNIQUE_ONETIME_WORK,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }
}
