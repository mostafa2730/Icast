package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MotionPhotosOff
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlaylistRemove
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Replay10
import androidx.compose.material.icons.outlined.RssFeed
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.local.AppLanguage
import com.example.data.local.AppearanceSettings
import com.example.data.local.NavBarStyle
import com.example.data.local.ThemeMode
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.graphics.Brush
import com.example.ui.glass.EmptyGlassState
import com.example.ui.glass.GlassIconButton
import com.example.ui.glass.GlassSwitch
import com.example.ui.glass.StickyGlassTopBar
import com.example.ui.glass.icastsSurfaceGlass
import com.example.ui.theme.IcastsRose
import com.example.ui.theme.LocalIcastsColors
import com.example.ui.theme.readableOnAccent
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    settings: AppearanceSettings,
    bottomContentPadding: Dp,
    onBack: () -> Unit,
    onOpenAppearance: () -> Unit,
    onSelectNavBarStyle: (NavBarStyle) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit = {},
    onSelectAppLanguage: (AppLanguage) -> Unit = {},
    onToggleReduceMotion: (Boolean) -> Unit,
    onToggleBatterySaver: (Boolean) -> Unit,
    onToggleSkipSilence: (Boolean) -> Unit,
    onToggleSmartRewind: (Boolean) -> Unit = {},
    onToggleAutoPlayNext: (Boolean) -> Unit = {},
    onToggleAutoRemovePlayedFromQueue: (Boolean) -> Unit = {},
    onToggleOnDeviceTranscription: (Boolean) -> Unit = {},
    onToggleAudioCrossfade: (Boolean) -> Unit = {},
    onSelectAudioCrossfadeSeconds: (Int) -> Unit = {},
    onSelectSkipBackSeconds: (Int) -> Unit = {},
    onSelectSkipForwardSeconds: (Int) -> Unit = {},
    onToggleAutoRefresh: (Boolean) -> Unit,
    onToggleBackgroundSync: (Boolean) -> Unit = {},
    onSelectSyncIntervalHours: (Int) -> Unit = {},
    onToggleAutoDownloadWifiOnly: (Boolean) -> Unit = {},
    onToggleAutoCleanPlayed: (Boolean) -> Unit = {},
    onToggleNewEpisodeNotifications: (Boolean) -> Unit = {},
    onOpenStats: () -> Unit = {},
    onClearStatsAndHistory: () -> Unit = {},
    onImportOpmlXml: (String) -> Unit = {},
    onBuildOpmlXml: suspend () -> String = { "" },
    onSyncNow: () -> Unit = {},
    isSyncingNow: Boolean = false,
    dynamicAccent: Color = Color.White,
    onAddRssClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val palette = LocalIcastsColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showClearStatsConfirm by remember { mutableStateOf(false) }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onToggleNewEpisodeNotifications(true)
    }

    val opmlImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val xml = runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                }.getOrDefault("")
                if (xml.isNotBlank()) onImportOpmlXml(xml)
            }
        }
    }

    val opmlExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/x-opml")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val xml = onBuildOpmlXml()
                if (xml.isNotBlank()) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(xml.toByteArray(Charsets.UTF_8))
                        }
                    }
                }
            }
        }
    }

    if (showClearStatsConfirm) {
        AlertDialog(
            onDismissRequest = { showClearStatsConfirm = false },
            containerColor = palette.surfaceElevated,
            title = { Text(stringResource(R.string.clear_stats_dialog_title), color = palette.textPrimary) },
            text = { Text(stringResource(R.string.clear_stats_dialog_body), color = palette.textSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearStatsConfirm = false
                        onClearStatsAndHistory()
                    }
                ) {
                    Text(stringResource(R.string.action_confirm_clear), color = IcastsRose, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearStatsConfirm = false }) {
                    Text(stringResource(R.string.action_cancel), color = palette.textPrimary)
                }
            },
        )
    }

    var search by remember { mutableStateOf("") }
    val q = search.trim().lowercase()

    fun matches(vararg terms: String): Boolean {
        if (q.isEmpty()) return true
        return terms.any { it.lowercase().contains(q) }
    }

    val showThemeAndLanguage = matches("theme", "dark", "light", "system", "language", "arabic", "english", "rtl", "مظهر", "لغة", "عربي")
    val showPlayerAppearance = matches("player appearance", "full player", "mini player", "style", "theme", "background")
    val showNavBarStyle = matches("navigation", "nav bar", "bottom bar", "floating", "docked", "capsule", "classic")
    val showLiquidGlass = matches("liquid glass", "blur", "refraction", "quality", "engine", "tint", "transparency")
    val showSkipSilence = matches("skip silence", "silence", "playback", "audio", "exoplayer")
    val showPlaybackIntelligence = matches("smart rewind", "auto play", "auto-play", "queue", "remove", "resume", "playback", "intelligence", "crossfade", "fade", "ترجيع", "تلاشي")
    val showSkipIntervals = matches("skip", "interval", "seconds", "forward", "back", "rewind", "10s", "15s", "30s", "45s", "60s", "playback")
    val showPlaybackEngine = matches("playback engine", "exoplayer", "media3", "background session")
    val showReduceMotion = matches("reduce motion", "animation", "accessibility", "motion")
    val showBatterySaver = matches("battery saver", "battery", "optimisation", "performance", "fallback")
    val showTranscription = matches("transcript", "speech", "stt", "on-device", "mic", "تفريغ")
    val showBackgroundSync = matches("background sync", "automation", "periodic", "refresh", "interval", "workmanager", "sync")
    val showAutoDownload = matches("auto download", "wifi", "offline", "download", "unmetered")
    val showAutoClean = matches("auto clean", "clean played", "storage", "delete")
    val showPrivacyStats = matches("stats", "history", "clear", "privacy", "reset", "إحصائيات", "مسح")
    val showAddRss = matches("rss", "feed", "url", "subscribe", "source")
    val showOpml = matches("opml", "import", "export", "backup", "restore", "subscriptions", "استيراد", "تصدير")
    val showAutoRefresh = matches("auto refresh", "refresh", "launch", "feeds", "update", "sync")
    val showAbout = matches("about", "icasts", "version", "kyant")

    val hasAnyResult = showThemeAndLanguage || showPlayerAppearance || showNavBarStyle || showLiquidGlass ||
        showSkipSilence || showPlaybackIntelligence || showSkipIntervals || showPlaybackEngine ||
        showReduceMotion || showBatterySaver || showTranscription || showBackgroundSync ||
        showAutoDownload || showAutoClean || showPrivacyStats || showAddRss || showOpml ||
        showAutoRefresh || showAbout

    val listState = rememberLazyListState()
    val showStickyHeader by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 140
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.void),
    ) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("settings_back_button")
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .icastsSurfaceGlass(shape = CircleShape, elevation = 2.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = palette.textPrimary,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.8).sp,
                    ),
                    color = palette.textPrimary,
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .icastsSurfaceGlass(shape = RoundedCornerShape(16.dp))
                        .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_sf_magnifyingglass),
                        contentDescription = null,
                        tint = palette.textSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                    BasicTextField(
                        value = search,
                        onValueChange = { search = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.textPrimary),
                        cursorBrush = SolidColor(dynamicAccent),
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 10.dp),
                        decorationBox = { inner ->
                            if (search.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.settings_search_hint),
                                    color = palette.textSecondary,
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                            }
                            inner()
                        },
                    )
                    if (search.isNotEmpty()) {
                        IconButton(onClick = { search = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_clear_search),
                                tint = palette.textSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }

        if (!hasAnyResult) {
            item {
                EmptyGlassState(
                    icon = Icons.Outlined.Search,
                    title = "No matching settings",
                    subtitle = "Try searching for theme, language, OPML, rewind, or RSS.",
                )
            }
        }

        // Theme & Language Card
        if (showThemeAndLanguage) {
            item {
                SettingsGroupCard(title = stringResource(R.string.settings_appearance)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Outlined.Palette, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(20.dp))
                            Text(
                                text = stringResource(R.string.settings_theme_mode),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.textPrimary,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                val selected = settings.themeMode == mode
                                val modeLabel = when (mode) {
                                    ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
                                    ThemeMode.DARK -> stringResource(R.string.theme_dark)
                                    ThemeMode.LIGHT -> stringResource(R.string.theme_light)
                                }
                                SettingsSegmentPill(
                                    label = modeLabel,
                                    selected = selected,
                                    accent = dynamicAccent,
                                    onClick = { onSelectThemeMode(mode) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("theme_mode_${mode.name.lowercase()}"),
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(start = 54.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Outlined.Language, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(20.dp))
                            Text(
                                text = stringResource(R.string.settings_language),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.textPrimary,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AppLanguage.entries.forEach { lang ->
                                val selected = settings.appLanguage == lang
                                val langLabel = when (lang) {
                                    AppLanguage.SYSTEM -> stringResource(R.string.lang_system)
                                    AppLanguage.ENGLISH -> stringResource(R.string.lang_english)
                                    AppLanguage.ARABIC -> stringResource(R.string.lang_arabic)
                                }
                                SettingsSegmentPill(
                                    label = langLabel,
                                    selected = selected,
                                    accent = dynamicAccent,
                                    onClick = { onSelectAppLanguage(lang) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("app_language_${lang.name.lowercase()}"),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Player Appearance & Liquid Glass card
        if (showPlayerAppearance || showNavBarStyle || showLiquidGlass) {
            item {
                SettingsGroupCard(title = null) {
                    if (showPlayerAppearance) {
                        SettingsNavRow(
                            icon = Icons.Outlined.Palette,
                            title = "Player Appearance",
                            subtitle = "Full: ${settings.fullPlayerStyle.label} • Mini: ${settings.miniPlayerStyle.label}",
                            onClick = onOpenAppearance,
                            modifier = Modifier.testTag("settings_player_appearance"),
                        )
                    }
                    if (showPlayerAppearance && showNavBarStyle) {
                        HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(start = 54.dp))
                    }
                    if (showNavBarStyle) {
                        val isFloating = settings.navBarStyle == NavBarStyle.FLOATING_CAPSULE
                        SettingsToggleRow(
                            icon = Icons.Outlined.ViewAgenda,
                            title = "Floating Navigation Bar",
                            subtitle = if (isFloating) {
                                "Liquid Glass capsule with drag lens refraction"
                            } else {
                                "Docked edge-to-edge Liquid Glass bar"
                            },
                            checked = isFloating,
                            onCheckedChange = { floatIt ->
                                onSelectNavBarStyle(
                                    if (floatIt) NavBarStyle.FLOATING_CAPSULE else NavBarStyle.DOCKED_GLASS
                                )
                            },
                        )
                    }
                    if ((showPlayerAppearance || showNavBarStyle) && showLiquidGlass) {
                        HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(start = 54.dp))
                    }
                    if (showLiquidGlass) {
                        SettingsNavRow(
                            icon = Icons.Outlined.AutoAwesome,
                            title = "Liquid Glass Engine",
                            subtitle = "Blur, lens & surface highlights",
                            badge = settings.glassQuality.label.uppercase(),
                            trailingValue = "${(settings.blurIntensity * 100).toInt()}%",
                            onClick = onOpenAppearance,
                        )
                    }
                }
            }
        }

        // Grouped Playback card
        if (showSkipSilence || showPlaybackIntelligence || showSkipIntervals || showPlaybackEngine) {
            item {
                SettingsGroupCard(title = "AUDIO & PLAYBACK") {
                    if (showPlaybackEngine) {
                        SettingsNavRow(
                            icon = Icons.Outlined.Speed,
                            title = "Playback Engine",
                            subtitle = "AndroidX Media3 ExoPlayer • Audio & Video",
                            badge = "ACTIVE",
                            onClick = onOpenAppearance,
                        )
                    }
                    if (showSkipSilence && showPlaybackEngine) {
                        HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(start = 54.dp))
                    }
                    if (showSkipSilence) {
                        SettingsToggleRow(
                            icon = Icons.Outlined.GraphicEq,
                            title = "Skip Silence",
                            subtitle = "Automatically trim quiet pauses during episodes",
                            checked = settings.skipSilence,
                            onCheckedChange = onToggleSkipSilence,
                        )
                    }
                    if (showPlaybackIntelligence) {
                        HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(start = 54.dp))
                        SettingsToggleRow(
                            icon = Icons.Outlined.Replay10,
                            title = stringResource(R.string.settings_smart_rewind),
                            subtitle = stringResource(R.string.settings_smart_rewind_sub),
                            checked = settings.smartRewindEnabled,
                            onCheckedChange = onToggleSmartRewind,
                        )
                        HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(start = 54.dp))
                        SettingsToggleRow(
                            icon = Icons.Outlined.SkipNext,
                            title = stringResource(R.string.settings_auto_play_next),
                            subtitle = stringResource(R.string.settings_auto_play_next_sub),
                            checked = settings.autoPlayNext,
                            onCheckedChange = onToggleAutoPlayNext,
                        )
                        HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(start = 54.dp))
                        SettingsToggleRow(
                            icon = Icons.Outlined.PlaylistRemove,
                            title = stringResource(R.string.settings_auto_remove_queue),
                            subtitle = stringResource(R.string.settings_auto_remove_queue_sub),
                            checked = settings.autoRemovePlayedFromQueue,
                            onCheckedChange = onToggleAutoRemovePlayedFromQueue,
                        )
                        HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(start = 54.dp))
                        SettingsToggleRow(
                            icon = Icons.Outlined.AutoAwesome,
                            title = stringResource(R.string.settings_crossfade),
                            subtitle = stringResource(R.string.settings_crossfade_sub),
                            checked = settings.audioCrossfadeEnabled,
                            onCheckedChange = onToggleAudioCrossfade,
                        )
                        if (settings.audioCrossfadeEnabled) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 54.dp, end = 16.dp, bottom = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_crossfade_duration),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.textSecondary,
                                    modifier = Modifier.padding(end = 2.dp),
                                )
                                AppearanceSettings.ALLOWED_CROSSFADE_SECONDS.forEach { sec ->
                                    val selected = settings.audioCrossfadeSeconds == sec
                                    Row(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (selected) dynamicAccent.copy(alpha = 0.18f)
                                                else palette.chipFill
                                            )
                                            .border(
                                                width = if (selected) 1.dp else 0.6.dp,
                                                color = if (selected) dynamicAccent else palette.hairline,
                                                shape = RoundedCornerShape(10.dp),
                                            )
                                            .testTag("crossfade_${sec}s")
                                            .clickable { onSelectAudioCrossfadeSeconds(sec) }
                                            .padding(horizontal = 11.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "${sec}s",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                fontFeatureSettings = "tnum",
                                            ),
                                            color = if (selected) dynamicAccent else palette.textSecondary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (showSkipIntervals) {
                        HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(start = 54.dp))
                        SkipIntervalSelectorRow(
                            title = "Skip Back",
                            selectedSeconds = settings.skipBackSeconds,
                            accent = dynamicAccent,
                            onSelect = onSelectSkipBackSeconds,
                            testTagPrefix = "skip_back",
                        )
                        HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(start = 54.dp))
                        SkipIntervalSelectorRow(
                            title = "Skip Forward",
                            selectedSeconds = settings.skipForwardSeconds,
                            accent = dynamicAccent,
                            onSelect = onSelectSkipForwardSeconds,
                            testTagPrefix = "skip_forward",
                        )
                    }
                }
            }
        }

        // Grouped Automation & Background Sync card
        if (showBackgroundSync || showAutoDownload || showAutoClean || showPrivacyStats) {
            item {
                SettingsGroupCard(title = "AUTOMATION & SYNC") {
                    if (showBackgroundSync) {
                        SettingsToggleRow(
                            icon = Icons.Outlined.Sync,
                            title = "Background Refresh",
                            subtitle = "Periodically check followed feeds for new episodes",
                            checked = settings.backgroundSyncEnabled,
                            onCheckedChange = onToggleBackgroundSync,
                        )
                        if (settings.backgroundSyncEnabled) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 54.dp, end = 16.dp, bottom = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Schedule,
                                    contentDescription = null,
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(16.dp),
                                )
                                listOf(3, 6, 12).forEach { hours ->
                                    val selected = settings.syncIntervalHours == hours
                                    Row(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (selected) dynamicAccent.copy(alpha = 0.18f)
                                                else palette.chipFill
                                            )
                                            .border(
                                                width = if (selected) 1.dp else 0.6.dp,
                                                color = if (selected) dynamicAccent else palette.hairline,
                                                shape = RoundedCornerShape(10.dp),
                                            )
                                            .clickable { onSelectSyncIntervalHours(hours) }
                                            .padding(horizontal = 11.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "Every ${hours}h",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                fontFeatureSettings = "tnum",
                                            ),
                                            color = if (selected) dynamicAccent else palette.textSecondary,
                                        )
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(start = 54.dp))
                        val lastSyncedLabel = remember(settings.lastSyncTimestampMs) {
                            formatRelativeSyncTime(settings.lastSyncTimestampMs)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isSyncingNow, onClick = onSyncNow)
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("settings_sync_now_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = null,
                                tint = palette.textPrimary,
                                modifier = Modifier.size(22.dp),
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (isSyncingNow) "Syncing followed shows…" else "Sync Now",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.textPrimary,
                                )
                                Text(
                                    text = lastSyncedLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                )
                            }
                            if (isSyncingNow) {
                                CircularProgressIndicator(
                                    color = dynamicAccent,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = palette.textTertiary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                    if (showAutoDownload) {
                        HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(start = 54.dp))
                        SettingsToggleRow(
                            icon = Icons.Outlined.CloudDownload,
                            title = "On Wi-Fi",
                            badge = if (settings.autoDownloadWifiOnly) "IN USE" else null,
                            subtitle = "Auto-download latest unplayed episodes on Wi-Fi",
                            checked = settings.autoDownloadWifiOnly,
                            onCheckedChange = onToggleAutoDownloadWifiOnly,
                        )
                    }
                    if (showAutoClean) {
                        HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(start = 54.dp))
                        SettingsToggleRow(
                            icon = Icons.Outlined.CleaningServices,
                            title = "Auto-Clean Played",
                            subtitle = "Remove finished offline files during each sync",
                            checked = settings.autoCleanPlayedDownloads,
                            onCheckedChange = onToggleAutoCleanPlayed,
                        )
                    }
                    HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(start = 54.dp))
                    SettingsToggleRow(
                        icon = Icons.Outlined.Notifications,
                        title = "New Episode Alerts",
                        subtitle = "Notify when followed shows with alerts enabled drop new episodes",
                        checked = settings.newEpisodeNotificationsEnabled,
                        onCheckedChange = { enable ->
                            if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS,
                                ) == PackageManager.PERMISSION_GRANTED
                                if (!granted) {
                                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    return@SettingsToggleRow
                                }
                            }
                            onToggleNewEpisodeNotifications(enable)
                        },
                    )
                    if (showPrivacyStats) {
                        HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(start = 54.dp))
                        SettingsNavRow(
                            icon = Icons.Outlined.BarChart,
                            title = stringResource(R.string.home_listening_stats),
                            subtitle = stringResource(R.string.home_stats_subtitle),
                            onClick = onOpenStats,
                        )
                        HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(start = 54.dp))
                        SettingsNavRow(
                            icon = Icons.Outlined.DeleteOutline,
                            title = stringResource(R.string.settings_clear_stats),
                            subtitle = stringResource(R.string.settings_clear_stats_sub),
                            iconTint = IcastsRose,
                            onClick = { showClearStatsConfirm = true },
                            modifier = Modifier.testTag("settings_clear_stats"),
                        )
                    }
                }
            }
        }

        // Grouped Performance, Accessibility & Transcription card
        if (showReduceMotion || showBatterySaver || showTranscription) {
            item {
                SettingsGroupCard(title = "PERFORMANCE & ACCESSIBILITY") {
                    if (showTranscription) {
                        SettingsToggleRow(
                            icon = Icons.Outlined.Mic,
                            title = stringResource(R.string.settings_on_device_stt),
                            subtitle = stringResource(R.string.settings_on_device_stt_sub),
                            checked = settings.onDeviceTranscriptionEnabled,
                            onCheckedChange = onToggleOnDeviceTranscription,
                        )
                    }
                    if (showTranscription && (showReduceMotion || showBatterySaver)) {
                        HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(start = 54.dp))
                    }
                    if (showReduceMotion) {
                        SettingsToggleRow(
                            icon = Icons.Outlined.MotionPhotosOff,
                            title = "Reduce Motion",
                            subtitle = "Simplify transitions and stop background shaders",
                            checked = settings.reduceMotion,
                            onCheckedChange = onToggleReduceMotion,
                        )
                    }
                    if (showReduceMotion && showBatterySaver) {
                        HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(start = 54.dp))
                    }
                    if (showBatterySaver) {
                        SettingsToggleRow(
                            icon = Icons.Outlined.BatterySaver,
                            title = "Battery Saver Optimisation",
                            subtitle = "Use lightweight frosted glass fallback",
                            checked = settings.batterySaverOptimization,
                            onCheckedChange = onToggleBatterySaver,
                        )
                    }
                }
            }
        }

        // Grouped Library & Sources card + OPML Import/Export
        if (showAddRss || showAutoRefresh || showOpml) {
            item {
                SettingsGroupCard(title = "PODCAST SOURCES") {
                    if (showAddRss) {
                        SettingsNavRow(
                            icon = Icons.Outlined.RssFeed,
                            title = stringResource(R.string.search_add_rss),
                            subtitle = stringResource(R.string.search_add_rss_sub),
                            onClick = onAddRssClick,
                        )
                    }
                    if (showOpml) {
                        if (showAddRss) {
                            HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(start = 54.dp))
                        }
                        SettingsNavRow(
                            icon = Icons.Outlined.FileUpload,
                            title = stringResource(R.string.settings_opml_import),
                            subtitle = stringResource(R.string.settings_opml_import_sub),
                            onClick = {
                                opmlImportLauncher.launch(
                                    arrayOf("text/xml", "application/xml", "text/x-opml", "application/octet-stream", "*/*")
                                )
                            },
                            modifier = Modifier.testTag("settings_opml_import"),
                        )
                        HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(start = 54.dp))
                        SettingsNavRow(
                            icon = Icons.Outlined.FileDownload,
                            title = stringResource(R.string.settings_opml_export),
                            subtitle = stringResource(R.string.settings_opml_export_sub),
                            onClick = { opmlExportLauncher.launch("icasts_subscriptions.opml") },
                            modifier = Modifier.testTag("settings_opml_export"),
                        )
                    }
                    if (showAutoRefresh) {
                        HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(start = 54.dp))
                        SettingsToggleRow(
                            icon = Icons.Outlined.Refresh,
                            title = "Auto-Refresh Feeds",
                            subtitle = "Check subscribed RSS feeds on app launch",
                            checked = settings.autoRefreshOnLaunch,
                            onCheckedChange = onToggleAutoRefresh,
                        )
                    }
                }
            }
        }

        if (showAbout) {
            item {
                SettingsGroupCard(title = "ABOUT") {
                    SettingsNavRow(
                        icon = Icons.Outlined.Info,
                        title = "icasts",
                        subtitle = "Open RSS • Podcasting 2.0 • Version 1.0",
                        onClick = {},
                    )
                }
            }
        }
    }
    StickyGlassTopBar(
        visible = showStickyHeader,
        title = stringResource(R.string.settings_title),
        leadingContent = {
            GlassIconButton(
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = stringResource(R.string.cd_back),
                onClick = onBack,
                visualSize = 36.dp,
                iconSize = 24.dp,
            )
        },
        modifier = Modifier.align(Alignment.TopCenter),
    )
    }
}

@Composable
private fun SettingsSegmentPill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalIcastsColors.current
    val ink = remember(accent) { readableOnAccent(accent) }
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) accent else palette.chipFill)
            .background(
                Brush.verticalGradient(
                    0.0f to Color.White.copy(alpha = if (selected) 0.24f else if (palette.isLight) 0.35f else 0.08f),
                    0.55f to Color.Transparent,
                )
            )
            .border(
                width = if (selected) 0.9.dp else 0.65.dp,
                brush = Brush.verticalGradient(
                    if (selected) listOf(Color.White.copy(alpha = 0.42f), accent)
                    else listOf(Color.White.copy(alpha = if (palette.isLight) 0.85f else 0.20f), palette.hairline)
                ),
                shape = RoundedCornerShape(10.dp),
            )
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = if (selected) ink else palette.textSecondary,
            maxLines = 1,
        )
    }
}

@Composable
fun SettingsGroupCard(
    title: String?,
    content: @Composable () -> Unit,
) {
    val palette = LocalIcastsColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        if (!title.isNullOrBlank()) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                ),
                color = palette.textSecondary,
                modifier = Modifier.padding(start = 6.dp),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .icastsSurfaceGlass(shape = RoundedCornerShape(22.dp))
                .padding(vertical = 4.dp),
        ) {
            content()
        }
    }
}

@Composable
private fun SettingsStatusBadge(label: String) {
    val palette = LocalIcastsColors.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(palette.surfaceHighest)
            .padding(horizontal = 7.dp, vertical = 2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.4.sp,
            ),
            color = palette.textPrimary,
        )
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    badge: String? = null,
    trailingValue: String? = null,
    iconTint: Color? = null,
    modifier: Modifier = Modifier,
) {
    val palette = LocalIcastsColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(icon, contentDescription = null, tint = iconTint ?: palette.textPrimary, modifier = Modifier.size(22.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textPrimary,
                )
                if (badge != null) SettingsStatusBadge(badge)
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                color = palette.textSecondary,
            )
        }
        if (trailingValue != null) {
            Text(
                text = trailingValue,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = palette.textSecondary,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = palette.textTertiary,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    badge: String? = null,
) {
    val palette = LocalIcastsColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(icon, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(22.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textPrimary,
                )
                if (badge != null) SettingsStatusBadge(badge)
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                color = palette.textSecondary,
            )
        }
        GlassSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SkipIntervalSelectorRow(
    title: String,
    selectedSeconds: Int,
    accent: Color,
    onSelect: (Int) -> Unit,
    testTagPrefix: String,
) {
    val palette = LocalIcastsColors.current
    val ink = remember(accent) { readableOnAccent(accent) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.textPrimary,
            )
            Text(
                text = "${selectedSeconds}s",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                ),
                color = accent,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            AppearanceSettings.ALLOWED_SKIP_INTERVALS.forEach { sec ->
                val selected = sec == selectedSeconds
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) accent else palette.chipFill)
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.White.copy(alpha = if (selected) 0.24f else if (palette.isLight) 0.32f else 0.07f),
                                0.55f to Color.Transparent,
                            )
                        )
                        .border(
                            width = if (selected) 0.9.dp else 0.65.dp,
                            brush = Brush.verticalGradient(
                                if (selected) listOf(Color.White.copy(alpha = 0.42f), accent)
                                else listOf(Color.White.copy(alpha = if (palette.isLight) 0.85f else 0.18f), palette.hairline)
                            ),
                            shape = RoundedCornerShape(10.dp),
                        )
                        .testTag("${testTagPrefix}_${sec}s")
                        .clickable { onSelect(sec) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "${sec}s",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = if (selected) ink else palette.textSecondary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private fun formatRelativeSyncTime(timestampMs: Long): String {
    if (timestampMs <= 0L) return "Not synced yet"
    val diffMs = (System.currentTimeMillis() - timestampMs).coerceAtLeast(0L)
    val mins = diffMs / 60_000L
    val hours = mins / 60L
    return when {
        mins < 1L -> "Last synced just now"
        mins < 60L -> "Last synced ${mins}m ago"
        hours < 24L -> "Last synced ${hours}h ago"
        else -> "Last synced ${hours / 24L}d ago"
    }
}
