package com.example.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.model.EpisodeEntity
import com.example.data.model.PlaybackPresetEntity
import com.example.data.model.PodcastExpansionHelpers
import com.example.data.model.PodcastSettingsEntity
import com.example.data.repository.PodcastRepository
import com.example.widget.WidgetPlaybackBridge
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

enum class SleepTimerOption(val label: String, val minutes: Int?) {
    OFF("Off", null),
    END_OF_EPISODE("When Current Episode Ends", -1),
    FIVE("5m", 5),
    TEN("10m", 10),
    FIFTEEN("15m", 15),
    THIRTY("30m", 30),
    FORTY_FIVE("45m", 45),
    SIXTY("1 hour", 60),
}

@Immutable
data class PlayerUiState(
    val currentEpisode: EpisodeEntity? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val skipSilenceEnabled: Boolean = false,
    val voiceBoostEnabled: Boolean = false,
    val repeatEnabled: Boolean = false,
    val shuffleEnabled: Boolean = false,
    val sleepTimerOption: SleepTimerOption = SleepTimerOption.OFF,
    val sleepTimerRemainingSec: Int = 0,
    val isSleepTimerFading: Boolean = false,
    val activeSkipIntroSec: Int = 0,
    val activeSkipOutroSec: Int = 0,
    val lastIntroTrimmedSec: Int = 0,
    val skipBackSeconds: Int = 10,
    val skipForwardSeconds: Int = 10,
    val isVideoModeEnabled: Boolean = false,
    val eqPreset: AudioEqPreset = AudioEqPreset.FLAT,
    val loudnessBoostMb: Int = 0,
    val isEqualizerSupported: Boolean = true,
    val errorMessage: String? = null,
)

class PlayerController(
    private val context: Context,
    private val repository: PodcastRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaController: MediaController? = null
    private var progressJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var fadeInJob: Job? = null
    private var lastPersistMs = 0L
    private var lastTelemetryTickMs = 0L
    private var pendingWallSeconds = 0.0
    private var pendingMediaSeconds = 0.0
    private var lastWidgetProgressPushMs = 0L
    private var lastOutroHandledEpisodeId: String? = null
    private var defaultPlaybackSpeed: Float = 1.0f
    private var defaultVoiceBoost: Boolean = false
    private var pausedAtMs: Long = 0L
    private var smartRewindEnabled: Boolean = true
    private var autoPlayNext: Boolean = true
    private var autoRemovePlayedFromQueue: Boolean = true
    private var crossfadeEnabled: Boolean = true
    private var crossfadeSeconds: Int = 4

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private val _activePlayer = MutableStateFlow<Player?>(null)
    val activePlayer: StateFlow<Player?> = _activePlayer.asStateFlow()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) {
                pausedAtMs = 0L
                lastTelemetryTickMs = System.currentTimeMillis()
                startProgressLoop()
            } else {
                if (pausedAtMs == 0L && _state.value.currentEpisode != null) {
                    pausedAtMs = System.currentTimeMillis()
                }
                fadeInJob?.cancel()
                if (!_state.value.isSleepTimerFading) restoreVolumeSafely()
                flushListeningTelemetry(force = true)
                lastTelemetryTickMs = 0L
                stopProgressLoop()
            }
            pushWidgetState(isPlaying)
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            _state.update {
                it.copy(
                    isBuffering = playbackState == Player.STATE_BUFFERING,
                    durationMs = mediaController?.duration?.takeIf { d -> d > 0L } ?: it.durationMs,
                )
            }
            if (playbackState == Player.STATE_ENDED) {
                fadeInJob?.cancel()
                restoreVolumeSafely()
                flushListeningTelemetry(force = true)
                val episode = _state.value.currentEpisode
                if (episode != null) {
                    scope.launch(Dispatchers.IO) {
                        repository.setPlayed(episode.id, true)
                        repository.recordListeningProgress(episode, wallSeconds = 0L, mediaSeconds = 0L, completedDelta = 1)
                        if (autoRemovePlayedFromQueue) {
                            repository.removeFromQueue(episode.id)
                        }
                    }
                }
                if (_state.value.sleepTimerOption == SleepTimerOption.END_OF_EPISODE) {
                    setSleepTimer(SleepTimerOption.OFF)
                    mediaController?.pause()
                }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            fadeInJob?.cancel()
            restoreVolumeSafely()
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = error.localizedMessage ?: "Unable to play episode",
                )
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val id = mediaItem?.mediaId ?: return
            val prevEpisode = _state.value.currentEpisode
            if (prevEpisode != null && prevEpisode.id == id) return
            val shouldRampIn = reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO &&
                crossfadeEnabled &&
                autoPlayNext &&
                !_state.value.isSleepTimerFading
            if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                if (prevEpisode != null) {
                    scope.launch(Dispatchers.IO) {
                        repository.setPlayed(prevEpisode.id, true)
                        if (autoRemovePlayedFromQueue) {
                            repository.removeFromQueue(prevEpisode.id)
                        }
                    }
                }
                if (!autoPlayNext) {
                    mediaController?.pause()
                }
            }
            scope.launch {
                val nextEp = repository.getEpisodeById(id) ?: return@launch
                val showSettings = repository.getPodcastSettings(nextEp.podcastFeedUrl)
                val resolvedSpeed = showSettings?.customSpeed ?: defaultPlaybackSpeed
                val resolvedBoost = showSettings?.voiceBoostEnabled ?: defaultVoiceBoost
                mediaController?.setPlaybackSpeed(resolvedSpeed.coerceIn(0.5f, 3.0f))
                applyVoiceBoost(resolvedBoost, updateDefault = false)
                lastOutroHandledEpisodeId = null
                _state.update {
                    it.copy(
                        currentEpisode = nextEp,
                        positionMs = 0L,
                        durationMs = nextEp.durationMs,
                        playbackSpeed = resolvedSpeed,
                        activeSkipIntroSec = showSettings?.skipIntroSec ?: 0,
                        activeSkipOutroSec = showSettings?.skipOutroSec ?: 0,
                        isVideoModeEnabled = !nextEp.videoUrl.isNullOrBlank(),
                    )
                }
                if (shouldRampIn) {
                    startIncomingFadeIn()
                } else if (!_state.value.isSleepTimerFading) {
                    restoreVolumeSafely()
                }
                pushWidgetState(mediaController?.isPlaying == true)
            }
        }
    }

    fun connect() {
        if (mediaController != null) return
        try {
            val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
            val future = MediaController.Builder(context, token).buildAsync()
            future.addListener(
                {
                    try {
                        val controller = future.get()
                        mediaController = controller
                        _activePlayer.value = controller
                        controller.addListener(playerListener)
                        _state.update {
                            it.copy(
                                isPlaying = controller.isPlaying,
                                durationMs = controller.duration.takeIf { d -> d > 0L } ?: it.durationMs,
                                positionMs = controller.currentPosition.coerceAtLeast(0L),
                            )
                        }
                        if (controller.isPlaying) {
                            startProgressLoop()
                        } else if (controller.mediaItemCount == 0 && _state.value.currentEpisode == null) {
                            restoreLastPlaybackState()
                        }
                        applySkipSilence(_state.value.skipSilenceEnabled)
                        applyVoiceBoost(_state.value.voiceBoostEnabled, updateDefault = false)
                        applyEqPreset(_state.value.eqPreset)
                        applySkipIntervals(_state.value.skipBackSeconds, _state.value.skipForwardSeconds)
                        if (_state.value.loudnessBoostMb > 0) applyLoudnessBoost(_state.value.loudnessBoostMb)
                    } catch (e: Exception) {
                        _state.update { it.copy(errorMessage = e.localizedMessage) }
                    }
                },
                ContextCompat.getMainExecutor(context),
            )
        } catch (e: Exception) {
            _state.update { it.copy(errorMessage = e.localizedMessage) }
        }
    }

    private fun restoreLastPlaybackState() {
        scope.launch {
            val candidate = repository.getLastPlaybackCandidate() ?: return@launch
            if (_state.value.currentEpisode != null) return@launch
            val showSettings = repository.getPodcastSettings(candidate.podcastFeedUrl)
            val resolvedSpeed = showSettings?.customSpeed ?: defaultPlaybackSpeed
            _state.update {
                it.copy(
                    currentEpisode = candidate,
                    isPlaying = false,
                    positionMs = candidate.positionMs.coerceAtLeast(0L),
                    durationMs = candidate.durationMs.coerceAtLeast(0L),
                    playbackSpeed = resolvedSpeed,
                    activeSkipIntroSec = showSettings?.skipIntroSec ?: 0,
                    activeSkipOutroSec = showSettings?.skipOutroSec ?: 0,
                    lastIntroTrimmedSec = 0,
                    isVideoModeEnabled = false,
                )
            }
            WidgetPlaybackBridge.saveAndRefresh(
                context = context,
                title = candidate.title,
                subtitle = candidate.podcastTitle,
                artworkUrl = candidate.artworkUrl,
                isPlaying = false,
                positionMs = candidate.positionMs.coerceAtLeast(0L),
                durationMs = candidate.durationMs.coerceAtLeast(0L),
                skipBackSeconds = _state.value.skipBackSeconds,
                skipForwardSeconds = _state.value.skipForwardSeconds,
            )
        }
    }

    fun release() {
        stopProgressLoop()
        fadeInJob?.cancel()
        sleepTimerJob?.cancel()
        mediaController?.removeListener(playerListener)
        mediaController?.release()
        mediaController = null
        _activePlayer.value = null
    }

    fun playEpisode(episode: EpisodeEntity, queue: List<EpisodeEntity> = emptyList()) {
        scope.launch {
            repository.ensureEpisodeCached(episode)
            val orderedQueue = if (queue.isNotEmpty()) {
                val mutable = queue.toMutableList()
                val existingIdx = mutable.indexOfFirst { it.id == episode.id }
                if (existingIdx >= 0) {
                    mutable
                } else {
                    mutable.add(0, episode)
                    mutable
                }
            } else {
                listOf(episode)
            }
            repository.setQueue(orderedQueue.map { it.id })

            val showSettings = repository.getPodcastSettings(episode.podcastFeedUrl)
            val resolvedSpeed = showSettings?.customSpeed ?: defaultPlaybackSpeed
            val resolvedBoost = showSettings?.voiceBoostEnabled ?: defaultVoiceBoost
            val introSec = (showSettings?.skipIntroSec ?: 0).coerceAtLeast(0)
            val introMs = introSec * 1000L
            val outroSec = (showSettings?.skipOutroSec ?: 0).coerceAtLeast(0)
            val didTrimIntro = episode.positionMs <= 1000L && introMs > 0L &&
                (episode.durationMs <= 0L || introMs < episode.durationMs - 15_000L)
            val startPositionMs = if (didTrimIntro) introMs else episode.positionMs.coerceAtLeast(0L)
            lastOutroHandledEpisodeId = null

            val startIndex = orderedQueue.indexOfFirst { it.id == episode.id }.coerceAtLeast(0)
            _state.update {
                it.copy(
                    currentEpisode = episode,
                    isBuffering = true,
                    positionMs = startPositionMs,
                    durationMs = episode.durationMs,
                    playbackSpeed = resolvedSpeed,
                    voiceBoostEnabled = resolvedBoost,
                    activeSkipIntroSec = introSec,
                    activeSkipOutroSec = outroSec,
                    lastIntroTrimmedSec = if (didTrimIntro) introSec else 0,
                    isVideoModeEnabled = !episode.videoUrl.isNullOrBlank(),
                    errorMessage = null,
                )
            }
            WidgetPlaybackBridge.saveAndRefresh(
                context = context,
                title = episode.title,
                subtitle = episode.podcastTitle,
                artworkUrl = episode.artworkUrl,
                isPlaying = true,
                positionMs = startPositionMs,
                durationMs = episode.durationMs,
                skipBackSeconds = _state.value.skipBackSeconds,
                skipForwardSeconds = _state.value.skipForwardSeconds,
            )

            val controller = mediaController
            if (controller != null) {
                val items = orderedQueue.map { it.toMediaItem() }
                controller.setMediaItems(items, startIndex, startPositionMs)
                controller.setPlaybackSpeed(resolvedSpeed)
                controller.volume = 1.0f
                controller.repeatMode = if (_state.value.repeatEnabled) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
                controller.shuffleModeEnabled = _state.value.shuffleEnabled
                applyVoiceBoost(resolvedBoost, updateDefault = false)
                controller.prepare()
                controller.play()
            } else {
                _state.update {
                    it.copy(
                        isBuffering = false,
                        errorMessage = "Audio engine is starting. Please tap play again.",
                    )
                }
            }
        }
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) {
            pausedAtMs = System.currentTimeMillis()
            controller.pause()
            persistCurrentPosition(force = true)
        } else {
            if (controller.mediaItemCount == 0 && _state.value.currentEpisode != null) {
                playEpisode(_state.value.currentEpisode!!)
            } else {
                val pauseElapsed = if (pausedAtMs > 0L) System.currentTimeMillis() - pausedAtMs else 0L
                val rewindMs = PodcastExpansionHelpers.computeSmartRewindMs(pauseElapsed, smartRewindEnabled)
                if (rewindMs > 0L) {
                    val target = (controller.currentPosition - rewindMs).coerceAtLeast(0L)
                    controller.seekTo(target)
                    _state.update { it.copy(positionMs = target) }
                }
                pausedAtMs = 0L
                controller.play()
            }
        }
    }

    fun setSmartRewindEnabled(enabled: Boolean) {
        smartRewindEnabled = enabled
    }

    fun setAutoPlayNext(enabled: Boolean) {
        autoPlayNext = enabled
    }

    fun setAutoRemovePlayedFromQueue(enabled: Boolean) {
        autoRemovePlayedFromQueue = enabled
    }

    fun setCrossfadeConfig(enabled: Boolean, seconds: Int) {
        crossfadeEnabled = enabled
        crossfadeSeconds = seconds.coerceIn(1, 12)
        if (!enabled && !_state.value.isSleepTimerFading) {
            fadeInJob?.cancel()
            restoreVolumeSafely()
        }
    }

    fun syncUpcomingQueue(queue: List<EpisodeEntity>) {
        val controller = mediaController ?: return
        val currentId = _state.value.currentEpisode?.id ?: return
        if (controller.mediaItemCount == 0) return
        val currentIdx = controller.currentMediaItemIndex
        if (currentIdx !in 0 until controller.mediaItemCount) return
        if (controller.getMediaItemAt(currentIdx).mediaId != currentId) return

        val curPosInQueue = queue.indexOfFirst { it.id == currentId }
        val desiredUpcoming = if (curPosInQueue >= 0) {
            queue.drop(curPosInQueue + 1)
        } else {
            queue.filter { it.id != currentId }
        }
        val existingUpcomingIds = ((currentIdx + 1) until controller.mediaItemCount).map {
            controller.getMediaItemAt(it).mediaId
        }
        val desiredIds = desiredUpcoming.map { it.id }
        if (existingUpcomingIds == desiredIds) return

        if (currentIdx + 1 < controller.mediaItemCount) {
            controller.removeMediaItems(currentIdx + 1, controller.mediaItemCount)
        }
        if (desiredUpcoming.isNotEmpty()) {
            controller.addMediaItems(desiredUpcoming.map { it.toMediaItem() })
        }
    }

    fun applyPlaybackPreset(preset: PlaybackPresetEntity) {
        setPlaybackSpeed(preset.speed, updateDefault = true)
        val eq = AudioEqPreset.entries.find { it.name == preset.eqPresetName } ?: AudioEqPreset.FLAT
        applyEqPreset(eq)
        applyLoudnessBoost(preset.loudnessBoostMb)
        applySkipSilence(preset.skipSilence)
    }

    fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceAtLeast(0L)
        fadeInJob?.cancel()
        if (!_state.value.isSleepTimerFading) restoreVolumeSafely()
        mediaController?.seekTo(clamped)
        _state.update { it.copy(positionMs = clamped) }
        persistCurrentPosition(force = true)
    }

    fun skipBackward(deltaMs: Long = _state.value.skipBackSeconds * 1000L) {
        val current = mediaController?.currentPosition ?: _state.value.positionMs
        seekTo((current - deltaMs).coerceAtLeast(0L))
    }

    fun skipForward(deltaMs: Long = _state.value.skipForwardSeconds * 1000L) {
        val current = mediaController?.currentPosition ?: _state.value.positionMs
        val max = _state.value.durationMs.takeIf { it > 0L } ?: Long.MAX_VALUE
        seekTo((current + deltaMs).coerceAtMost(max))
    }

    fun applySkipIntervals(backSeconds: Int, forwardSeconds: Int) {
        val safeBack = backSeconds.coerceIn(5, 120)
        val safeForward = forwardSeconds.coerceIn(5, 120)
        _state.update {
            it.copy(
                skipBackSeconds = safeBack,
                skipForwardSeconds = safeForward,
            )
        }
        WidgetPlaybackBridge.updateSkipIntervalsAndRefresh(context, safeBack, safeForward)
        try {
            val args = Bundle().apply {
                putLong(PlaybackService.EXTRA_SKIP_BACK_MS, safeBack * 1000L)
                putLong(PlaybackService.EXTRA_SKIP_FORWARD_MS, safeForward * 1000L)
            }
            mediaController?.sendCustomCommand(PlaybackService.COMMAND_SET_SKIP_INTERVALS, args)
        } catch (_: Exception) {
        }
    }

    fun skipToNext(queue: List<EpisodeEntity>) {
        val controller = mediaController
        if (controller != null && controller.hasNextMediaItem()) {
            controller.seekToNextMediaItem()
            val nextIdx = controller.currentMediaItemIndex
            val nextId = controller.currentMediaItem?.mediaId
            val nextEp = queue.find { it.id == nextId } ?: queue.getOrNull(nextIdx)
            if (nextEp != null) {
                _state.update { it.copy(currentEpisode = nextEp, positionMs = 0L, durationMs = nextEp.durationMs) }
            }
        } else {
            val currentId = _state.value.currentEpisode?.id
            val idx = queue.indexOfFirst { it.id == currentId }
            val nextEp = queue.getOrNull(idx + 1)
            if (nextEp != null) playEpisode(nextEp, queue)
        }
    }

    fun skipToPrevious(queue: List<EpisodeEntity>) {
        val pos = mediaController?.currentPosition ?: _state.value.positionMs
        if (pos > 5_000L) {
            seekTo(0L)
            return
        }
        val controller = mediaController
        if (controller != null && controller.hasPreviousMediaItem()) {
            controller.seekToPreviousMediaItem()
            val prevId = controller.currentMediaItem?.mediaId
            val prevEp = queue.find { it.id == prevId }
            if (prevEp != null) {
                _state.update { it.copy(currentEpisode = prevEp, positionMs = 0L, durationMs = prevEp.durationMs) }
            }
        } else {
            seekTo(0L)
        }
    }

    fun setPlaybackSpeed(speed: Float, updateDefault: Boolean = true) {
        val clamped = speed.coerceIn(0.5f, 3.0f)
        if (updateDefault) defaultPlaybackSpeed = clamped
        mediaController?.setPlaybackSpeed(clamped)
        _state.update { it.copy(playbackSpeed = clamped) }
    }

    fun applySkipSilence(enabled: Boolean) {
        _state.update { it.copy(skipSilenceEnabled = enabled) }
        try {
            val args = Bundle().apply { putBoolean(PlaybackService.EXTRA_SKIP_SILENCE_ENABLED, enabled) }
            mediaController?.sendCustomCommand(PlaybackService.COMMAND_SET_SKIP_SILENCE, args)
        } catch (_: Exception) {
        }
    }

    fun applyVoiceBoost(enabled: Boolean, updateDefault: Boolean = true) {
        if (updateDefault) defaultVoiceBoost = enabled
        val nextGain = if (enabled) {
            if (_state.value.loudnessBoostMb > 0) _state.value.loudnessBoostMb else 650
        } else 0
        _state.update {
            it.copy(
                voiceBoostEnabled = enabled,
                loudnessBoostMb = nextGain,
            )
        }
        try {
            val args = Bundle().apply { putBoolean(PlaybackService.EXTRA_VOICE_BOOST_ENABLED, enabled) }
            mediaController?.sendCustomCommand(PlaybackService.COMMAND_SET_VOICE_BOOST, args)
        } catch (_: Exception) {
        }
    }

    fun applyEqPreset(preset: AudioEqPreset) {
        _state.update {
            it.copy(
                eqPreset = preset,
                isEqualizerSupported = PlaybackService.isEqualizerSupported,
            )
        }
        try {
            val args = Bundle().apply { putString(PlaybackService.EXTRA_EQ_PRESET_NAME, preset.name) }
            mediaController?.sendCustomCommand(PlaybackService.COMMAND_SET_EQ_PRESET, args)
        } catch (_: Exception) {
        }
    }

    fun applyLoudnessBoost(gainMb: Int) {
        val clamped = gainMb.coerceIn(0, 900)
        _state.update {
            it.copy(
                loudnessBoostMb = clamped,
                voiceBoostEnabled = clamped > 0,
            )
        }
        try {
            val args = Bundle().apply { putInt(PlaybackService.EXTRA_LOUDNESS_BOOST_MB, clamped) }
            mediaController?.sendCustomCommand(PlaybackService.COMMAND_SET_LOUDNESS_BOOST, args)
        } catch (_: Exception) {
        }
    }

    fun applyShowSettingsIfCurrent(settings: PodcastSettingsEntity) {
        if (_state.value.currentEpisode?.podcastFeedUrl != settings.feedUrl) return
        val speed = settings.customSpeed ?: defaultPlaybackSpeed
        mediaController?.setPlaybackSpeed(speed.coerceIn(0.5f, 3.0f))
        applyVoiceBoost(settings.voiceBoostEnabled, updateDefault = false)
        _state.update {
            it.copy(
                playbackSpeed = speed.coerceIn(0.5f, 3.0f),
                activeSkipIntroSec = settings.skipIntroSec,
                activeSkipOutroSec = settings.skipOutroSec,
            )
        }
    }

    fun toggleRepeat() {
        val next = !_state.value.repeatEnabled
        mediaController?.repeatMode = if (next) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        _state.update { it.copy(repeatEnabled = next) }
    }

    fun toggleShuffle() {
        val next = !_state.value.shuffleEnabled
        mediaController?.shuffleModeEnabled = next
        _state.update { it.copy(shuffleEnabled = next) }
    }

    fun setSleepTimer(option: SleepTimerOption) {
        sleepTimerJob?.cancel()
        restoreVolumeSafely()
        val minutes = option.minutes
        if (minutes == null) {
            _state.update { it.copy(sleepTimerOption = SleepTimerOption.OFF, sleepTimerRemainingSec = 0, isSleepTimerFading = false) }
            return
        }
        if (minutes == -1) {
            _state.update { it.copy(sleepTimerOption = option, sleepTimerRemainingSec = 0, isSleepTimerFading = false) }
            return
        }
        startSleepCountdown(option, minutes * 60)
    }

    fun extendSleepTimer(extraMinutes: Int = 5) {
        val current = _state.value
        if (current.sleepTimerOption == SleepTimerOption.OFF || current.sleepTimerOption == SleepTimerOption.END_OF_EPISODE) {
            return
        }
        sleepTimerJob?.cancel()
        restoreVolumeSafely()
        val updatedSec = current.sleepTimerRemainingSec + (extraMinutes * 60)
        startSleepCountdown(current.sleepTimerOption, updatedSec)
    }

    private fun startSleepCountdown(option: SleepTimerOption, totalSec: Int) {
        _state.update {
            it.copy(
                sleepTimerOption = option,
                sleepTimerRemainingSec = totalSec,
                isSleepTimerFading = false,
            )
        }
        sleepTimerJob = scope.launch {
            var remaining = totalSec
            val fadeWindowSec = 10
            while (remaining > 0) {
                delay(1000L)
                remaining--
                val fading = remaining in 1..fadeWindowSec
                if (fading) {
                    val targetVolume = (remaining.toFloat() / fadeWindowSec.toFloat()).coerceIn(0f, 1f)
                    try {
                        mediaController?.volume = targetVolume
                    } catch (_: Exception) {
                    }
                }
                _state.update {
                    it.copy(
                        sleepTimerRemainingSec = remaining,
                        isSleepTimerFading = fading,
                    )
                }
            }
            mediaController?.pause()
            restoreVolumeSafely()
            _state.update {
                it.copy(
                    sleepTimerOption = SleepTimerOption.OFF,
                    sleepTimerRemainingSec = 0,
                    isSleepTimerFading = false,
                )
            }
        }
    }

    private fun restoreVolumeSafely() {
        try {
            mediaController?.volume = 1.0f
        } catch (_: Exception) {
        }
    }

    fun syncCurrentEpisodeMetadata(episode: EpisodeEntity) {
        if (_state.value.currentEpisode?.id == episode.id) {
            _state.update { it.copy(currentEpisode = episode) }
            WidgetPlaybackBridge.saveAndRefresh(
                context = context,
                title = episode.title,
                subtitle = episode.podcastTitle,
                artworkUrl = episode.artworkUrl,
                isPlaying = _state.value.isPlaying,
                positionMs = _state.value.positionMs,
                durationMs = _state.value.durationMs,
                skipBackSeconds = _state.value.skipBackSeconds,
                skipForwardSeconds = _state.value.skipForwardSeconds,
            )
        }
    }

    fun clearIntroTrimmedBadge() {
        _state.update { it.copy(lastIntroTrimmedSec = 0) }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    private fun startIncomingFadeIn() {
        fadeInJob?.cancel()
        fadeInJob = scope.launch {
            val totalMs = (crossfadeSeconds * 500L).coerceIn(500L, 4000L)
            val steps = 12
            val stepDelay = (totalMs / steps).coerceAtLeast(35L)
            for (step in 1..steps) {
                if (_state.value.isSleepTimerFading) return@launch
                val vol = (0.12f + (0.88f * step / steps.toFloat())).coerceIn(0.12f, 1.0f)
                try {
                    mediaController?.volume = vol
                } catch (_: Exception) {
                }
                delay(stepDelay)
            }
            if (!_state.value.isSleepTimerFading) restoreVolumeSafely()
        }
    }

    private fun startProgressLoop() {
        if (progressJob?.isActive == true) return
        progressJob = scope.launch {
            while (true) {
                val controller = mediaController
                if (controller != null) {
                    val pos = controller.currentPosition.coerceAtLeast(0L)
                    val dur = controller.duration.takeIf { it > 0L } ?: _state.value.durationMs
                    _state.update { it.copy(positionMs = pos, durationMs = dur) }
                    persistCurrentPosition(force = false)

                    if (controller.isPlaying && fadeInJob?.isActive != true && !_state.value.isSleepTimerFading) {
                        val targetVol = PodcastExpansionHelpers.computeCrossfadeVolume(
                            positionMs = pos,
                            durationMs = dur,
                            crossfadeMs = crossfadeSeconds * 1000L,
                            enabled = crossfadeEnabled && autoPlayNext,
                            hasNextItem = controller.hasNextMediaItem(),
                            isSleepTimerFading = _state.value.isSleepTimerFading,
                        )
                        try {
                            if (kotlin.math.abs(controller.volume - targetVol) > 0.02f) {
                                controller.volume = targetVol
                            }
                        } catch (_: Exception) {
                        }
                    }

                    val now = System.currentTimeMillis()
                    if (controller.isPlaying && lastTelemetryTickMs > 0L) {
                        val deltaSec = ((now - lastTelemetryTickMs).coerceIn(0L, 2_000L)) / 1000.0
                        pendingWallSeconds += deltaSec
                        pendingMediaSeconds += deltaSec * _state.value.playbackSpeed.coerceIn(0.5f, 3.0f)
                    }
                    lastTelemetryTickMs = if (controller.isPlaying) now else 0L
                    flushListeningTelemetry(force = false)

                    if (now - lastWidgetProgressPushMs >= 5_000L) {
                        lastWidgetProgressPushMs = now
                        pushWidgetState(controller.isPlaying)
                    }

                    val outroMs = _state.value.activeSkipOutroSec * 1000L
                    val currentEp = _state.value.currentEpisode
                    if (outroMs > 0L && dur > outroMs + 10_000L && pos >= dur - outroMs &&
                        currentEp != null && lastOutroHandledEpisodeId != currentEp.id
                    ) {
                        lastOutroHandledEpisodeId = currentEp.id
                        flushListeningTelemetry(force = true)
                        scope.launch(Dispatchers.IO) {
                            repository.setPlayed(currentEp.id, true)
                            repository.recordListeningProgress(currentEp, wallSeconds = 0L, mediaSeconds = 0L, completedDelta = 1)
                            if (autoRemovePlayedFromQueue) {
                                repository.removeFromQueue(currentEp.id)
                            }
                        }
                        if (_state.value.sleepTimerOption == SleepTimerOption.END_OF_EPISODE) {
                            setSleepTimer(SleepTimerOption.OFF)
                            controller.pause()
                        } else if (autoPlayNext && controller.hasNextMediaItem()) {
                            controller.seekToNextMediaItem()
                        } else {
                            controller.seekTo(dur)
                            controller.pause()
                        }
                    }
                }
                delay(350L)
            }
        }
    }

    private fun stopProgressLoop() {
        flushListeningTelemetry(force = true)
        progressJob?.cancel()
        progressJob = null
    }

    private fun flushListeningTelemetry(force: Boolean) {
        val wall = pendingWallSeconds.toLong()
        val media = pendingMediaSeconds.toLong()
        if (!force && wall < 15L) return
        if (wall <= 0L && media <= 0L) return
        val episode = _state.value.currentEpisode ?: return
        pendingWallSeconds -= wall
        pendingMediaSeconds -= media
        scope.launch(Dispatchers.IO) {
            repository.recordListeningProgress(
                episode = episode,
                wallSeconds = wall,
                mediaSeconds = media,
                completedDelta = 0,
            )
        }
    }

    private fun pushWidgetState(isPlaying: Boolean) {
        val ep = _state.value.currentEpisode ?: return
        WidgetPlaybackBridge.saveAndRefresh(
            context = context,
            title = ep.title,
            subtitle = ep.podcastTitle,
            artworkUrl = ep.artworkUrl,
            isPlaying = isPlaying,
            positionMs = _state.value.positionMs,
            durationMs = _state.value.durationMs,
            skipBackSeconds = _state.value.skipBackSeconds,
            skipForwardSeconds = _state.value.skipForwardSeconds,
        )
    }

    private fun persistCurrentPosition(force: Boolean) {
        val now = System.currentTimeMillis()
        if (!force && now - lastPersistMs < 3_000L) return
        val episode = _state.value.currentEpisode ?: return
        lastPersistMs = now
        val pos = _state.value.positionMs
        val dur = _state.value.durationMs
        scope.launch(Dispatchers.IO) {
            repository.updatePlaybackProgress(episode.id, pos, dur)
        }
    }

    fun setVideoModeEnabled(enabled: Boolean) {
        val current = _state.value.currentEpisode ?: return
        val hasRealVideo = !current.videoUrl.isNullOrBlank()
        val nextEnabled = enabled && hasRealVideo
        if (_state.value.isVideoModeEnabled == nextEnabled) return
        val controller = mediaController
        val savedPos = controller?.currentPosition?.coerceAtLeast(0L) ?: _state.value.positionMs
        val wasPlaying = controller?.isPlaying ?: _state.value.isPlaying
        _state.update { it.copy(isVideoModeEnabled = nextEnabled) }
        if (controller != null && hasRealVideo && current.videoUrl != current.audioUrl) {
            val targetUri = if (nextEnabled) {
                Uri.parse(current.videoUrl)
            } else {
                current.localFilePath?.takeIf { File(it).exists() }?.let { Uri.fromFile(File(it)) }
                    ?: Uri.parse(current.audioUrl)
            }
            val metadata = MediaMetadata.Builder()
                .setTitle(current.title)
                .setArtist(current.podcastTitle)
                .setAlbumTitle(current.podcastTitle)
                .setArtworkUri(current.artworkUrl.takeIf { it.isNotBlank() }?.let(Uri::parse))
                .build()
            val updated = MediaItem.Builder()
                .setMediaId(current.id)
                .setUri(targetUri)
                .setMediaMetadata(metadata)
                .build()
            val currentIdx = controller.currentMediaItemIndex
            if (currentIdx >= 0 && currentIdx < controller.mediaItemCount) {
                controller.replaceMediaItem(currentIdx, updated)
            } else {
                controller.setMediaItem(updated)
            }
            controller.seekTo(savedPos)
            controller.prepare()
            if (wasPlaying) controller.play()
        }
    }

    private fun EpisodeEntity.toMediaItem(preferVideo: Boolean = !videoUrl.isNullOrBlank()): MediaItem {
        val playableUri = when {
            preferVideo && !videoUrl.isNullOrBlank() -> Uri.parse(videoUrl)
            localFilePath?.let { File(it).exists() } == true -> Uri.fromFile(File(localFilePath))
            else -> Uri.parse(audioUrl)
        }

        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(podcastTitle)
            .setAlbumTitle(podcastTitle)
            .setArtworkUri(artworkUrl.takeIf { it.isNotBlank() }?.let(Uri::parse))
            .build()

        return MediaItem.Builder()
            .setMediaId(id)
            .setUri(playableUri)
            .setMediaMetadata(metadata)
            .build()
    }
}
