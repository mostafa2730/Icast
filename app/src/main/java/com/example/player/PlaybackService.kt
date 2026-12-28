package com.example.player

import android.app.PendingIntent
import android.content.Intent
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.os.Build
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import androidx.media3.common.MediaItem
import com.example.MainActivity
import com.example.widget.WidgetPlaybackBridge
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

class PlaybackService : MediaSessionService() {

    companion object {
        const val ACTION_SET_SKIP_SILENCE = "com.example.icasts.SET_SKIP_SILENCE"
        const val EXTRA_SKIP_SILENCE_ENABLED = "skip_silence_enabled"
        val COMMAND_SET_SKIP_SILENCE = SessionCommand(ACTION_SET_SKIP_SILENCE, Bundle.EMPTY)

        const val ACTION_SET_VOICE_BOOST = "com.example.icasts.SET_VOICE_BOOST"
        const val EXTRA_VOICE_BOOST_ENABLED = "voice_boost_enabled"
        val COMMAND_SET_VOICE_BOOST = SessionCommand(ACTION_SET_VOICE_BOOST, Bundle.EMPTY)

        const val ACTION_SET_EQ_PRESET = "com.example.icasts.SET_EQ_PRESET"
        const val EXTRA_EQ_PRESET_NAME = "eq_preset_name"
        val COMMAND_SET_EQ_PRESET = SessionCommand(ACTION_SET_EQ_PRESET, Bundle.EMPTY)

        const val ACTION_SET_LOUDNESS_BOOST = "com.example.icasts.SET_LOUDNESS_BOOST"
        const val EXTRA_LOUDNESS_BOOST_MB = "loudness_boost_mb"
        val COMMAND_SET_LOUDNESS_BOOST = SessionCommand(ACTION_SET_LOUDNESS_BOOST, Bundle.EMPTY)

        const val ACTION_SET_SKIP_INTERVALS = "com.example.icasts.SET_SKIP_INTERVALS"
        const val EXTRA_SKIP_BACK_MS = "skip_back_ms"
        const val EXTRA_SKIP_FORWARD_MS = "skip_forward_ms"
        val COMMAND_SET_SKIP_INTERVALS = SessionCommand(ACTION_SET_SKIP_INTERVALS, Bundle.EMPTY)

        const val ACTION_WIDGET_PLAY_PAUSE = "com.example.icasts.service.WIDGET_PLAY_PAUSE"
        const val ACTION_WIDGET_NEXT = "com.example.icasts.service.WIDGET_NEXT"
        const val ACTION_WIDGET_PREV = "com.example.icasts.service.WIDGET_PREV"

        @Volatile
        var isServiceRunning: Boolean = false
            private set

        @Volatile
        var isEqualizerSupported: Boolean = true
            private set

        private const val VOICE_BOOST_GAIN_MB = 650 // +6.5 dB subtle speech clarity boost
    }

    private var mediaSession: MediaSession? = null
    private var exoPlayer: ExoPlayer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var equalizer: Equalizer? = null
    private var voiceBoostEnabled: Boolean = false
    private var loudnessBoostMb: Int = 0
    private var activeEqPreset: AudioEqPreset = AudioEqPreset.FLAT
    private var boundAudioSessionId: Int = C.AUDIO_SESSION_ID_UNSET
    @Volatile
    private var seekBackIncrementMs: Long = 15_000L
    @Volatile
    private var seekForwardIncrementMs: Long = 30_000L

    private val audioSessionListener = @OptIn(UnstableApi::class)
    object : Player.Listener {
        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            if (audioSessionId != C.AUDIO_SESSION_ID_UNSET && audioSessionId != boundAudioSessionId) {
                rebindAudioEffects(audioSessionId)
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            pushWidgetSnapshot()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            pushWidgetSnapshot()
        }
    }

    private val sessionCallback = object : MediaSession.Callback {
        @OptIn(UnstableApi::class)
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): MediaSession.ConnectionResult {
            val base = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
            val custom = base.buildUpon()
                .add(COMMAND_SET_SKIP_SILENCE)
                .add(COMMAND_SET_VOICE_BOOST)
                .add(COMMAND_SET_EQ_PRESET)
                .add(COMMAND_SET_LOUDNESS_BOOST)
                .add(COMMAND_SET_SKIP_INTERVALS)
                .build()
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(custom)
                .build()
        }

        @OptIn(UnstableApi::class)
        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle,
        ): ListenableFuture<SessionResult> {
            return when (customCommand.customAction) {
                ACTION_SET_SKIP_SILENCE -> {
                    val enabled = args.getBoolean(EXTRA_SKIP_SILENCE_ENABLED, false)
                    exoPlayer?.skipSilenceEnabled = enabled
                    Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                ACTION_SET_VOICE_BOOST -> {
                    val enabled = args.getBoolean(EXTRA_VOICE_BOOST_ENABLED, false)
                    applyVoiceBoost(enabled)
                    Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                ACTION_SET_EQ_PRESET -> {
                    val presetName = args.getString(EXTRA_EQ_PRESET_NAME, AudioEqPreset.FLAT.name)
                    val preset = AudioEqPreset.entries.find { it.name == presetName } ?: AudioEqPreset.FLAT
                    applyEqPreset(preset)
                    Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                ACTION_SET_LOUDNESS_BOOST -> {
                    val gainMb = args.getInt(EXTRA_LOUDNESS_BOOST_MB, 0).coerceIn(0, 900)
                    applyLoudnessBoost(gainMb)
                    Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                ACTION_SET_SKIP_INTERVALS -> {
                    seekBackIncrementMs = args.getLong(EXTRA_SKIP_BACK_MS, 15_000L).coerceIn(5_000L, 120_000L)
                    seekForwardIncrementMs = args.getLong(EXTRA_SKIP_FORWARD_MS, 30_000L).coerceIn(5_000L, 120_000L)
                    Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                else -> Futures.immediateFuture(SessionResult(SessionResult.RESULT_ERROR_NOT_SUPPORTED))
            }
        }
    }

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        isServiceRunning = true
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
            .build()

        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setSeekBackIncrementMs(15_000L)
            .setSeekForwardIncrementMs(30_000L)
            .build()
        player.addListener(audioSessionListener)
        exoPlayer = player
        rebindAudioEffects(player.audioSessionId)

        val sessionActivityIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val pendingIntent = PendingIntent.getActivity(this, 0, sessionActivityIntent, flags)

        val forwardingPlayer = object : ForwardingPlayer(player) {
            override fun getSeekBackIncrement(): Long = seekBackIncrementMs
            override fun getSeekForwardIncrement(): Long = seekForwardIncrementMs
            override fun seekBack() {
                seekTo((currentPosition - seekBackIncrementMs).coerceAtLeast(0L))
            }
            override fun seekForward() {
                val maxPos = duration.takeIf { it > 0L } ?: Long.MAX_VALUE
                seekTo((currentPosition + seekForwardIncrementMs).coerceAtMost(maxPos))
            }
        }

        mediaSession = MediaSession.Builder(this, forwardingPlayer)
            .setSessionActivity(pendingIntent)
            .setCallback(sessionCallback)
            .build()
    }

    private fun rebindAudioEffects(audioSessionId: Int) {
        if (audioSessionId == C.AUDIO_SESSION_ID_UNSET || audioSessionId == 0) return
        try {
            loudnessEnhancer?.release()
        } catch (_: Exception) {
        }
        loudnessEnhancer = null
        try {
            equalizer?.release()
        } catch (_: Exception) {
        }
        equalizer = null
        boundAudioSessionId = audioSessionId

        try {
            loudnessEnhancer = LoudnessEnhancer(audioSessionId).apply {
                val effectiveGain = if (loudnessBoostMb > 0) loudnessBoostMb else if (voiceBoostEnabled) VOICE_BOOST_GAIN_MB else 0
                setTargetGain(effectiveGain)
                enabled = effectiveGain > 0
            }
        } catch (_: Exception) {
            loudnessEnhancer = null
        }

        try {
            equalizer = Equalizer(0, audioSessionId).apply {
                applyBandsToEqualizer(this, activeEqPreset)
            }
            isEqualizerSupported = true
        } catch (_: Exception) {
            equalizer = null
            isEqualizerSupported = false
        }
    }

    private fun applyBandsToEqualizer(eq: Equalizer, preset: AudioEqPreset) {
        try {
            val range = eq.bandLevelRange
            val bandCount = eq.numberOfBands.toInt()
            val mapped = mapPresetBandLevels(preset, bandCount, range[0], range[1])
            mapped.forEachIndexed { idx, levelMb ->
                eq.setBandLevel(idx.toShort(), levelMb)
            }
            eq.enabled = preset != AudioEqPreset.FLAT
        } catch (_: Exception) {
        }
    }

    @OptIn(UnstableApi::class)
    private fun applyVoiceBoost(enabled: Boolean) {
        voiceBoostEnabled = enabled
        val effectiveGain = when {
            enabled && loudnessBoostMb == 0 -> VOICE_BOOST_GAIN_MB
            enabled -> loudnessBoostMb
            loudnessBoostMb == VOICE_BOOST_GAIN_MB -> 0
            else -> loudnessBoostMb
        }
        loudnessBoostMb = effectiveGain
        if (loudnessEnhancer == null) {
            exoPlayer?.audioSessionId?.let { rebindAudioEffects(it) }
        }
        try {
            loudnessEnhancer?.setTargetGain(effectiveGain)
            loudnessEnhancer?.enabled = effectiveGain > 0
        } catch (_: Exception) {
        }
    }

    @OptIn(UnstableApi::class)
    private fun applyLoudnessBoost(gainMb: Int) {
        loudnessBoostMb = gainMb.coerceIn(0, 900)
        voiceBoostEnabled = loudnessBoostMb > 0
        if (loudnessEnhancer == null) {
            exoPlayer?.audioSessionId?.let { rebindAudioEffects(it) }
        }
        try {
            loudnessEnhancer?.setTargetGain(loudnessBoostMb)
            loudnessEnhancer?.enabled = loudnessBoostMb > 0
        } catch (_: Exception) {
        }
    }

    @OptIn(UnstableApi::class)
    private fun applyEqPreset(preset: AudioEqPreset) {
        activeEqPreset = preset
        if (equalizer == null) {
            exoPlayer?.audioSessionId?.let { rebindAudioEffects(it) }
        }
        equalizer?.let { applyBandsToEqualizer(it, preset) }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val player = exoPlayer
        when (intent?.action) {
            ACTION_WIDGET_PLAY_PAUSE -> {
                if (player != null && player.mediaItemCount > 0) {
                    if (player.isPlaying) player.pause() else player.play()
                    pushWidgetSnapshot()
                }
            }
            ACTION_WIDGET_NEXT -> {
                if (player != null) {
                    val maxPos = player.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
                    player.seekTo((player.currentPosition + seekForwardIncrementMs).coerceAtMost(maxPos))
                    pushWidgetSnapshot()
                }
            }
            ACTION_WIDGET_PREV -> {
                if (player != null) {
                    player.seekTo((player.currentPosition - seekBackIncrementMs).coerceAtLeast(0L))
                    pushWidgetSnapshot()
                }
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    private fun pushWidgetSnapshot() {
        val player = exoPlayer ?: return
        val metadata = player.currentMediaItem?.mediaMetadata ?: return
        val title = metadata.title?.toString().orEmpty()
        if (title.isBlank()) return
        val subtitle = metadata.artist?.toString().orEmpty().ifBlank { metadata.albumTitle?.toString().orEmpty() }
        val artwork = metadata.artworkUri?.toString().orEmpty()
        WidgetPlaybackBridge.saveAndRefresh(
            context = this,
            title = title,
            subtitle = subtitle,
            artworkUrl = artwork,
            isPlaying = player.isPlaying,
            positionMs = player.currentPosition.coerceAtLeast(0L),
            durationMs = player.duration.takeIf { it > 0L } ?: -1L,
            skipBackSeconds = (seekBackIncrementMs / 1000L).toInt(),
            skipForwardSeconds = (seekForwardIncrementMs / 1000L).toInt(),
        )
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        isServiceRunning = false
        try {
            loudnessEnhancer?.release()
        } catch (_: Exception) {
        }
        loudnessEnhancer = null
        try {
            equalizer?.release()
        } catch (_: Exception) {
        }
        equalizer = null
        exoPlayer?.removeListener(audioSessionListener)
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        exoPlayer = null
        super.onDestroy()
    }
}
