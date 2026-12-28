package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.ThemeMode
import com.example.ui.IcastsApp
import com.example.ui.theme.IcastsTheme
import com.example.ui.viewmodel.IcastsViewModel
import com.example.widget.WidgetPlaybackBridge
import com.example.worker.PodcastSyncWorker

class MainActivity : ComponentActivity() {

    private val viewModel: IcastsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        val container = (application as IcastsApplication).container
        runCatching { container.playerController.connect() }
        runCatching { container.audioOutputMonitor.start() }

        handleLaunchIntent(intent)

        setContent {
            val settings by viewModel.appearanceSettings.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val useLight = when (settings.themeMode) {
                ThemeMode.LIGHT -> true
                ThemeMode.DARK -> false
                ThemeMode.SYSTEM -> !systemDark
            }

            LaunchedEffect(useLight) {
                if (useLight) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
                    )
                }
            }

            val permissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { /* playback works regardless; notification shows if granted */ }

            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val granted = ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        Manifest.permission.POST_NOTIFICATIONS,
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!granted) {
                        runCatching { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                    }
                }
            }

            IcastsTheme(themeMode = settings.themeMode) {
                IcastsApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent)
    }

    private fun handleLaunchIntent(intent: Intent?) {
        intent ?: return
        val episodeId = intent.getStringExtra(PodcastSyncWorker.EXTRA_EPISODE_ID)
        val feedUrl = intent.getStringExtra(PodcastSyncWorker.EXTRA_FEED_URL)
        val openPlayer = intent.getBooleanExtra(WidgetPlaybackBridge.EXTRA_OPEN_PLAYER, false)
        if (!episodeId.isNullOrBlank() || !feedUrl.isNullOrBlank() || openPlayer) {
            viewModel.handleDeepLinkIntent(
                episodeId = episodeId,
                feedUrl = feedUrl,
                openPlayer = openPlayer,
            )
            intent.removeExtra(PodcastSyncWorker.EXTRA_EPISODE_ID)
            intent.removeExtra(PodcastSyncWorker.EXTRA_FEED_URL)
            intent.removeExtra(WidgetPlaybackBridge.EXTRA_OPEN_PLAYER)
        }
    }

    override fun onDestroy() {
        val container = (application as IcastsApplication).container
        runCatching { container.audioOutputMonitor.stop() }
        if (isFinishing) {
            runCatching { container.playerController.release() }
        }
        super.onDestroy()
    }
}
