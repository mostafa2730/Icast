package com.example.data.local

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.GlassTintCyan
import com.example.ui.theme.GlassTintForest
import com.example.ui.theme.GlassTintMidnight
import com.example.ui.theme.GlassTintNeutral
import com.example.ui.theme.GlassTintPlum
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.appearanceDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "icasts_appearance"
)

enum class FullPlayerStyle(val label: String, val subtitle: String) {
    DEFAULT_BLUR("Default Blur", "Rich blurred episode artwork backdrop"),
    LIVE_MESH_GRADIENT("Live Mesh", "Organic shader gradient from artwork"),
    ALBUM_GRADIENT("Artwork Gradient", "Smooth vertical tonal gradient"),
    SOLID_COLOR("Solid Obsidian", "Minimal pure dark surface"),
    LIQUID_GLASS("Liquid Glass", "Translucent refracting glass layer"),
}

enum class MiniPlayerStyle(val label: String, val subtitle: String) {
    DEFAULT_BLUR("Default Blur", "Strong smoked glass blur over feed"),
    LIVE_MESH_GRADIENT("Live Mesh", "Animated artwork colors inside pill"),
    ALBUM_GRADIENT("Artwork Gradient", "Artwork-tinted glass surface"),
    TRANSPARENT_GLASS("Clear Glass", "Ultra-translucent refracting glass"),
    SOLID_COLOR("Solid Dark", "High-contrast matte capsule"),
}

enum class NavBarStyle(val label: String, val subtitle: String) {
    FLOATING_CAPSULE("Floating Capsule", "Airy floating Liquid Glass pill"),
    DOCKED_GLASS("Docked Glass", "Classic edge-to-edge bar with glass blur"),
}

enum class GlassQuality(val label: String, val subtitle: String) {
    HIGH("High", "Max blur radius, lens refraction & sheen"),
    BALANCED("Balanced", "Strong blur with smooth GPU efficiency"),
    PERFORMANCE("Performance", "Lightweight frosted fallback"),
}

enum class GlassPreset(val label: String) {
    CLEAR("Clear"),
    STANDARD("Standard"),
    THICK("Thick"),
    FROSTED("Frosted"),
    DARK("Dark"),
    INTERACTIVE("Interactive"),
    FLOATING("Floating"),
}

enum class GlassTintPreset(val label: String, val color: Color) {
    NEUTRAL("Obsidian", GlassTintNeutral),
    MIDNIGHT("Midnight", GlassTintMidnight),
    CYAN("Deep Cyan", GlassTintCyan),
    FOREST("Forest", GlassTintForest),
    PLUM("Smoked Plum", GlassTintPlum),
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light"),
}

enum class AppLanguage(val label: String, val tag: String?) {
    SYSTEM("System", null),
    ENGLISH("English", "en"),
    ARABIC("العربية", "ar"),
}

@Immutable
data class AppearanceSettings(
    val fullPlayerStyle: FullPlayerStyle = FullPlayerStyle.ALBUM_GRADIENT,
    val miniPlayerStyle: MiniPlayerStyle = MiniPlayerStyle.DEFAULT_BLUR,
    val navBarStyle: NavBarStyle = NavBarStyle.FLOATING_CAPSULE,
    val blurIntensity: Float = 0.85f,       // Strong blur priority by default
    val refractionStrength: Float = 0.65f,
    val glassTransparency: Float = 0.52f,
    val glassTint: GlassTintPreset = GlassTintPreset.NEUTRAL,
    val highlightIntensity: Float = 0.72f,
    val dynamicArtworkColors: Boolean = true,
    val gradientAnimation: Boolean = true,
    val glassQuality: GlassQuality = GlassQuality.BALANCED,
    val reduceMotion: Boolean = false,
    val batterySaverOptimization: Boolean = false,
    val skipSilence: Boolean = false,
    val autoRefreshOnLaunch: Boolean = true,
    val preferredCountry: String = "us",
    val backgroundSyncEnabled: Boolean = true,
    val syncIntervalHours: Int = 6,
    val autoDownloadWifiOnly: Boolean = false,
    val autoCleanPlayedDownloads: Boolean = false,
    val lastSyncTimestampMs: Long = 0L,
    val eqPresetName: String = "FLAT",
    val loudnessBoostMb: Int = 0,
    val skipBackSeconds: Int = 10,
    val skipForwardSeconds: Int = 10,
    val newEpisodeNotificationsEnabled: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val smartRewindEnabled: Boolean = true,
    val autoPlayNext: Boolean = true,
    val autoRemovePlayedFromQueue: Boolean = true,
    val onDeviceTranscriptionEnabled: Boolean = false,
    val audioCrossfadeEnabled: Boolean = true,
    val audioCrossfadeSeconds: Int = 4,
) {
    companion object {
        val ALLOWED_SKIP_INTERVALS = listOf(10, 15, 30, 45, 60)
        val ALLOWED_CROSSFADE_SECONDS = listOf(2, 4, 6, 8)
    }
}

class AppearancePreferences(private val context: Context) {

    private object Keys {
        val FULL_PLAYER_STYLE = stringPreferencesKey("full_player_style")
        val MINI_PLAYER_STYLE = stringPreferencesKey("mini_player_style")
        val NAV_BAR_STYLE = stringPreferencesKey("nav_bar_style")
        val BLUR_INTENSITY = floatPreferencesKey("blur_intensity")
        val REFRACTION_STRENGTH = floatPreferencesKey("refraction_strength")
        val GLASS_TRANSPARENCY = floatPreferencesKey("glass_transparency")
        val GLASS_TINT = stringPreferencesKey("glass_tint")
        val HIGHLIGHT_INTENSITY = floatPreferencesKey("highlight_intensity")
        val DYNAMIC_ARTWORK_COLORS = booleanPreferencesKey("dynamic_artwork_colors")
        val GRADIENT_ANIMATION = booleanPreferencesKey("gradient_animation")
        val GLASS_QUALITY = stringPreferencesKey("glass_quality")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val BATTERY_SAVER = booleanPreferencesKey("battery_saver")
        val SKIP_SILENCE = booleanPreferencesKey("skip_silence")
        val AUTO_REFRESH = booleanPreferencesKey("auto_refresh_on_launch")
        val BACKGROUND_SYNC_ENABLED = booleanPreferencesKey("background_sync_enabled")
        val SYNC_INTERVAL_HOURS = intPreferencesKey("sync_interval_hours")
        val AUTO_DOWNLOAD_WIFI_ONLY = booleanPreferencesKey("auto_download_wifi_only")
        val AUTO_CLEAN_PLAYED = booleanPreferencesKey("auto_clean_played_downloads")
        val LAST_SYNC_TIMESTAMP_MS = longPreferencesKey("last_sync_timestamp_ms")
        val EQ_PRESET_NAME = stringPreferencesKey("eq_preset_name")
        val LOUDNESS_BOOST_MB = intPreferencesKey("loudness_boost_mb")
        val SKIP_BACK_SECONDS = intPreferencesKey("skip_back_seconds")
        val SKIP_FORWARD_SECONDS = intPreferencesKey("skip_forward_seconds")
        val NEW_EPISODE_NOTIFICATIONS = booleanPreferencesKey("new_episode_notifications_enabled")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val SMART_REWIND_ENABLED = booleanPreferencesKey("smart_rewind_enabled")
        val AUTO_PLAY_NEXT = booleanPreferencesKey("auto_play_next")
        val AUTO_REMOVE_PLAYED_FROM_QUEUE = booleanPreferencesKey("auto_remove_played_from_queue")
        val ON_DEVICE_TRANSCRIPTION_ENABLED = booleanPreferencesKey("on_device_transcription_enabled")
        val AUDIO_CROSSFADE_ENABLED = booleanPreferencesKey("audio_crossfade_enabled")
        val AUDIO_CROSSFADE_SECONDS = intPreferencesKey("audio_crossfade_seconds")
    }

    val settingsFlow: Flow<AppearanceSettings> = context.appearanceDataStore.data.map { prefs ->
        AppearanceSettings(
            fullPlayerStyle = prefs[Keys.FULL_PLAYER_STYLE]
                ?.let { name -> FullPlayerStyle.entries.find { it.name == name } }
                ?: FullPlayerStyle.ALBUM_GRADIENT,
            miniPlayerStyle = prefs[Keys.MINI_PLAYER_STYLE]
                ?.let { name -> MiniPlayerStyle.entries.find { it.name == name } }
                ?: MiniPlayerStyle.DEFAULT_BLUR,
            navBarStyle = prefs[Keys.NAV_BAR_STYLE]
                ?.let { name -> NavBarStyle.entries.find { it.name == name } }
                ?: NavBarStyle.FLOATING_CAPSULE,
            blurIntensity = prefs[Keys.BLUR_INTENSITY] ?: 0.85f,
            refractionStrength = prefs[Keys.REFRACTION_STRENGTH] ?: 0.65f,
            glassTransparency = prefs[Keys.GLASS_TRANSPARENCY] ?: 0.52f,
            glassTint = prefs[Keys.GLASS_TINT]
                ?.let { name -> GlassTintPreset.entries.find { it.name == name } }
                ?: GlassTintPreset.NEUTRAL,
            highlightIntensity = prefs[Keys.HIGHLIGHT_INTENSITY] ?: 0.72f,
            dynamicArtworkColors = prefs[Keys.DYNAMIC_ARTWORK_COLORS] ?: true,
            gradientAnimation = prefs[Keys.GRADIENT_ANIMATION] ?: true,
            glassQuality = prefs[Keys.GLASS_QUALITY]
                ?.let { name -> GlassQuality.entries.find { it.name == name } }
                ?: GlassQuality.BALANCED,
            reduceMotion = prefs[Keys.REDUCE_MOTION] ?: false,
            batterySaverOptimization = prefs[Keys.BATTERY_SAVER] ?: false,
            skipSilence = prefs[Keys.SKIP_SILENCE] ?: false,
            autoRefreshOnLaunch = prefs[Keys.AUTO_REFRESH] ?: true,
            backgroundSyncEnabled = prefs[Keys.BACKGROUND_SYNC_ENABLED] ?: true,
            syncIntervalHours = (prefs[Keys.SYNC_INTERVAL_HOURS] ?: 6).let {
                if (it in listOf(3, 6, 12)) it else 6
            },
            autoDownloadWifiOnly = prefs[Keys.AUTO_DOWNLOAD_WIFI_ONLY] ?: false,
            autoCleanPlayedDownloads = prefs[Keys.AUTO_CLEAN_PLAYED] ?: false,
            lastSyncTimestampMs = prefs[Keys.LAST_SYNC_TIMESTAMP_MS] ?: 0L,
            eqPresetName = prefs[Keys.EQ_PRESET_NAME] ?: "FLAT",
            loudnessBoostMb = (prefs[Keys.LOUDNESS_BOOST_MB] ?: 0).coerceIn(0, 900),
            skipBackSeconds = (prefs[Keys.SKIP_BACK_SECONDS] ?: 10).let {
                if (it in AppearanceSettings.ALLOWED_SKIP_INTERVALS) it else 10
            },
            skipForwardSeconds = (prefs[Keys.SKIP_FORWARD_SECONDS] ?: 10).let {
                if (it in AppearanceSettings.ALLOWED_SKIP_INTERVALS) it else 10
            },
            newEpisodeNotificationsEnabled = prefs[Keys.NEW_EPISODE_NOTIFICATIONS] ?: true,
            themeMode = prefs[Keys.THEME_MODE]
                ?.let { name -> ThemeMode.entries.find { it.name == name } }
                ?: ThemeMode.DARK,
            appLanguage = prefs[Keys.APP_LANGUAGE]
                ?.let { name -> AppLanguage.entries.find { it.name == name } }
                ?: AppLanguage.SYSTEM,
            smartRewindEnabled = prefs[Keys.SMART_REWIND_ENABLED] ?: true,
            autoPlayNext = prefs[Keys.AUTO_PLAY_NEXT] ?: true,
            autoRemovePlayedFromQueue = prefs[Keys.AUTO_REMOVE_PLAYED_FROM_QUEUE] ?: true,
            onDeviceTranscriptionEnabled = prefs[Keys.ON_DEVICE_TRANSCRIPTION_ENABLED] ?: false,
            audioCrossfadeEnabled = prefs[Keys.AUDIO_CROSSFADE_ENABLED] ?: true,
            audioCrossfadeSeconds = (prefs[Keys.AUDIO_CROSSFADE_SECONDS] ?: 4).let {
                if (it in AppearanceSettings.ALLOWED_CROSSFADE_SECONDS) it else 4
            },
        )
    }

    suspend fun updateFullPlayerStyle(style: FullPlayerStyle) {
        context.appearanceDataStore.edit { it[Keys.FULL_PLAYER_STYLE] = style.name }
    }

    suspend fun updateMiniPlayerStyle(style: MiniPlayerStyle) {
        context.appearanceDataStore.edit { it[Keys.MINI_PLAYER_STYLE] = style.name }
    }

    suspend fun updateNavBarStyle(style: NavBarStyle) {
        context.appearanceDataStore.edit { it[Keys.NAV_BAR_STYLE] = style.name }
    }

    suspend fun updateBlurIntensity(value: Float) {
        context.appearanceDataStore.edit { it[Keys.BLUR_INTENSITY] = value.coerceIn(0f, 1f) }
    }

    suspend fun updateRefractionStrength(value: Float) {
        context.appearanceDataStore.edit { it[Keys.REFRACTION_STRENGTH] = value.coerceIn(0f, 1f) }
    }

    suspend fun updateGlassTransparency(value: Float) {
        context.appearanceDataStore.edit { it[Keys.GLASS_TRANSPARENCY] = value.coerceIn(0.15f, 0.92f) }
    }

    suspend fun updateGlassTint(tint: GlassTintPreset) {
        context.appearanceDataStore.edit { it[Keys.GLASS_TINT] = tint.name }
    }

    suspend fun updateHighlightIntensity(value: Float) {
        context.appearanceDataStore.edit { it[Keys.HIGHLIGHT_INTENSITY] = value.coerceIn(0f, 1f) }
    }

    suspend fun updateDynamicArtworkColors(enabled: Boolean) {
        context.appearanceDataStore.edit { it[Keys.DYNAMIC_ARTWORK_COLORS] = enabled }
    }

    suspend fun updateGradientAnimation(enabled: Boolean) {
        context.appearanceDataStore.edit { it[Keys.GRADIENT_ANIMATION] = enabled }
    }

    suspend fun updateGlassQuality(quality: GlassQuality) {
        context.appearanceDataStore.edit { it[Keys.GLASS_QUALITY] = quality.name }
    }

    suspend fun updateReduceMotion(enabled: Boolean) {
        context.appearanceDataStore.edit { it[Keys.REDUCE_MOTION] = enabled }
    }

    suspend fun updateBatterySaver(enabled: Boolean) {
        context.appearanceDataStore.edit { it[Keys.BATTERY_SAVER] = enabled }
    }

    suspend fun updateSkipSilence(enabled: Boolean) {
        context.appearanceDataStore.edit { it[Keys.SKIP_SILENCE] = enabled }
    }

    suspend fun updateAutoRefresh(enabled: Boolean) {
        context.appearanceDataStore.edit { it[Keys.AUTO_REFRESH] = enabled }
    }

    suspend fun updateBackgroundSyncEnabled(enabled: Boolean) {
        context.appearanceDataStore.edit { it[Keys.BACKGROUND_SYNC_ENABLED] = enabled }
    }

    suspend fun updateSyncIntervalHours(hours: Int) {
        val valid = if (hours in listOf(3, 6, 12)) hours else 6
        context.appearanceDataStore.edit { it[Keys.SYNC_INTERVAL_HOURS] = valid }
    }

    suspend fun updateAutoDownloadWifiOnly(enabled: Boolean) {
        context.appearanceDataStore.edit { it[Keys.AUTO_DOWNLOAD_WIFI_ONLY] = enabled }
    }

    suspend fun updateAutoCleanPlayedDownloads(enabled: Boolean) {
        context.appearanceDataStore.edit { it[Keys.AUTO_CLEAN_PLAYED] = enabled }
    }

    suspend fun updateLastSyncTimestamp(timestampMs: Long) {
        context.appearanceDataStore.edit { it[Keys.LAST_SYNC_TIMESTAMP_MS] = timestampMs }
    }

    suspend fun updateEqPresetName(presetName: String) {
        context.appearanceDataStore.edit { it[Keys.EQ_PRESET_NAME] = presetName }
    }

    suspend fun updateLoudnessBoostMb(gainMb: Int) {
        context.appearanceDataStore.edit { it[Keys.LOUDNESS_BOOST_MB] = gainMb.coerceIn(0, 900) }
    }

    suspend fun updateSkipBackSeconds(seconds: Int) {
        val valid = if (seconds in AppearanceSettings.ALLOWED_SKIP_INTERVALS) seconds else 10
        context.appearanceDataStore.edit { it[Keys.SKIP_BACK_SECONDS] = valid }
    }

    suspend fun updateSkipForwardSeconds(seconds: Int) {
        val valid = if (seconds in AppearanceSettings.ALLOWED_SKIP_INTERVALS) seconds else 10
        context.appearanceDataStore.edit { it[Keys.SKIP_FORWARD_SECONDS] = valid }
    }

    suspend fun updateNewEpisodeNotificationsEnabled(enabled: Boolean) {
        context.appearanceDataStore.edit { it[Keys.NEW_EPISODE_NOTIFICATIONS] = enabled }
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.appearanceDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun updateAppLanguage(language: AppLanguage) {
        context.appearanceDataStore.edit { it[Keys.APP_LANGUAGE] = language.name }
    }

    suspend fun updateSmartRewindEnabled(enabled: Boolean) {
        context.appearanceDataStore.edit { it[Keys.SMART_REWIND_ENABLED] = enabled }
    }

    suspend fun updateAutoPlayNext(enabled: Boolean) {
        context.appearanceDataStore.edit { it[Keys.AUTO_PLAY_NEXT] = enabled }
    }

    suspend fun updateAutoRemovePlayedFromQueue(enabled: Boolean) {
        context.appearanceDataStore.edit { it[Keys.AUTO_REMOVE_PLAYED_FROM_QUEUE] = enabled }
    }

    suspend fun updateOnDeviceTranscriptionEnabled(enabled: Boolean) {
        context.appearanceDataStore.edit { it[Keys.ON_DEVICE_TRANSCRIPTION_ENABLED] = enabled }
    }

    suspend fun updateAudioCrossfadeEnabled(enabled: Boolean) {
        context.appearanceDataStore.edit { it[Keys.AUDIO_CROSSFADE_ENABLED] = enabled }
    }

    suspend fun updateAudioCrossfadeSeconds(seconds: Int) {
        val valid = if (seconds in AppearanceSettings.ALLOWED_CROSSFADE_SECONDS) seconds else 4
        context.appearanceDataStore.edit { it[Keys.AUDIO_CROSSFADE_SECONDS] = valid }
    }

    suspend fun applyGlassPreset(preset: GlassPreset) {
        context.appearanceDataStore.edit { prefs ->
            when (preset) {
                GlassPreset.CLEAR -> {
                    prefs[Keys.BLUR_INTENSITY] = 0.55f
                    prefs[Keys.REFRACTION_STRENGTH] = 0.78f
                    prefs[Keys.GLASS_TRANSPARENCY] = 0.80f
                    prefs[Keys.HIGHLIGHT_INTENSITY] = 0.88f
                }
                GlassPreset.STANDARD -> {
                    prefs[Keys.BLUR_INTENSITY] = 0.74f
                    prefs[Keys.REFRACTION_STRENGTH] = 0.58f
                    prefs[Keys.GLASS_TRANSPARENCY] = 0.56f
                    prefs[Keys.HIGHLIGHT_INTENSITY] = 0.65f
                }
                GlassPreset.THICK -> {
                    prefs[Keys.BLUR_INTENSITY] = 0.94f
                    prefs[Keys.REFRACTION_STRENGTH] = 0.70f
                    prefs[Keys.GLASS_TRANSPARENCY] = 0.34f
                    prefs[Keys.HIGHLIGHT_INTENSITY] = 0.76f
                }
                GlassPreset.FROSTED -> {
                    prefs[Keys.BLUR_INTENSITY] = 1.0f
                    prefs[Keys.REFRACTION_STRENGTH] = 0.42f
                    prefs[Keys.GLASS_TRANSPARENCY] = 0.46f
                    prefs[Keys.HIGHLIGHT_INTENSITY] = 0.68f
                }
                GlassPreset.DARK -> {
                    prefs[Keys.BLUR_INTENSITY] = 0.82f
                    prefs[Keys.REFRACTION_STRENGTH] = 0.48f
                    prefs[Keys.GLASS_TRANSPARENCY] = 0.28f
                    prefs[Keys.HIGHLIGHT_INTENSITY] = 0.52f
                }
                GlassPreset.INTERACTIVE -> {
                    prefs[Keys.BLUR_INTENSITY] = 0.70f
                    prefs[Keys.REFRACTION_STRENGTH] = 0.90f
                    prefs[Keys.GLASS_TRANSPARENCY] = 0.64f
                    prefs[Keys.HIGHLIGHT_INTENSITY] = 0.92f
                }
                GlassPreset.FLOATING -> {
                    prefs[Keys.BLUR_INTENSITY] = 0.96f
                    prefs[Keys.REFRACTION_STRENGTH] = 0.74f
                    prefs[Keys.GLASS_TRANSPARENCY] = 0.52f
                    prefs[Keys.HIGHLIGHT_INTENSITY] = 0.82f
                }
            }
        }
    }

    suspend fun resetDefaults() {
        context.appearanceDataStore.edit { it.clear() }
    }
}
