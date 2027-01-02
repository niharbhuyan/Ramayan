package com.example.media

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.dash.DashMediaSource
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.common.MimeTypes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val TAG = "RamayanStreamingEngine"

/**
 * Production Jetpack Media3 / ExoPlayer streaming engine supporting:
 * - Adaptive HLS (.m3u8) and DASH (.mpd) video streams with embedded multi-language audio & subtitles
 * - Progressive MP4 video merged with a separate per-language audio voiceover stream via [MergingMediaSource]
 * - Standalone per-language audio voiceover stream playback
 * - Constraint-based preferred language selection and explicit [TrackSelectionOverride] switching
 */
@OptIn(UnstableApi::class)
class RamayanStreamingEngine(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val trackSelector = DefaultTrackSelector(appContext)
    private val httpDataSourceFactory = DefaultHttpDataSource.Factory()
        .setUserAgent("RamayanAndroid/1.0 (Media3)")
        .setAllowCrossProtocolRedirects(true)

    val player: ExoPlayer = ExoPlayer.Builder(appContext)
        .setTrackSelector(trackSelector)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .build(),
            /* handleAudioFocus = */ true
        )
        .setHandleAudioBecomingNoisy(true)
        .build()

    private val _state = MutableStateFlow(MediaStreamState())
    val state: StateFlow<MediaStreamState> = _state.asStateFlow()

    private var positionJob: Job? = null
    private var lastLoadedGroups: List<Tracks.Group> = emptyList()

    private val listener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            val mapped = when (playbackState) {
                Player.STATE_BUFFERING -> StreamPlaybackStatus.BUFFERING
                Player.STATE_READY -> StreamPlaybackStatus.READY
                Player.STATE_ENDED -> StreamPlaybackStatus.ENDED
                else -> if (_state.value.errorMessage != null) StreamPlaybackStatus.ERROR else StreamPlaybackStatus.IDLE
            }
            _state.update {
                it.copy(
                    status = mapped,
                    durationMs = player.duration.coerceAtLeast(0L),
                    positionMs = player.currentPosition.coerceAtLeast(0L),
                    bufferedPositionMs = player.bufferedPosition.coerceAtLeast(0L)
                )
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) startPositionPolling() else stopPositionPolling()
        }

        override fun onTracksChanged(tracks: Tracks) {
            updateDiscoveredTracks(tracks)
        }

        override fun onPlayerError(error: PlaybackException) {
            Log.e(TAG, "Stream playback error (${error.errorCodeName})", error)
            _state.update {
                it.copy(
                    status = StreamPlaybackStatus.ERROR,
                    isPlaying = false,
                    errorMessage = error.localizedMessage
                        ?: "Stream playback failed (${error.errorCodeName}). Verify HTTPS URL and network."
                )
            }
        }
    }

    init {
        player.addListener(listener)
    }

    /**
     * Streams a video episode manifest using Media3. When a separate audio voiceover
     * track matches [preferredLanguageCode], it merges both timelines via [MergingMediaSource].
     * Otherwise ExoPlayer automatically picks the matching embedded HLS/DASH track.
     */
    fun playEpisodeVideo(
        manifest: EpisodeMediaManifest,
        preferredLanguageCode: String,
        subtitlesEnabled: Boolean = true,
        resumePositionMs: Long = 0L,
        autoPlay: Boolean = true
    ) {
        val videoTrack = manifest.videoTrack ?: return
        if (!StreamUrlValidator.isValidHttpsUrl(videoTrack.streamUrl)) {
            _state.update {
                it.copy(
                    status = StreamPlaybackStatus.ERROR,
                    errorMessage = "Video stream URL must use HTTPS."
                )
            }
            return
        }

        val subtitleConfigs = manifest.subtitleTracks.values
            .filter { StreamUrlValidator.isValidHttpsUrl(it.streamUrl) }
            .map { sub ->
                MediaItem.SubtitleConfiguration.Builder(Uri.parse(sub.streamUrl))
                    .setMimeType(sub.mimeType)
                    .setLanguage(sub.languageCode)
                    .setLabel(sub.label)
                    .setSelectionFlags(if (sub.languageCode == preferredLanguageCode) C.SELECTION_FLAG_DEFAULT else 0)
                    .build()
            }

        val sidecarAudio = manifest.audioTracks[preferredLanguageCode]
            ?.takeIf { StreamUrlValidator.isValidHttpsUrl(it.streamUrl) }

        val videoSource = buildMediaSource(videoTrack.streamUrl, videoTrack.mimeType, subtitleConfigs)
        val finalSource: MediaSource = if (sidecarAudio != null) {
            val audioSource = buildMediaSource(sidecarAudio.streamUrl, sidecarAudio.mimeType, emptyList())
            MergingMediaSource(true, videoSource, audioSource)
        } else {
            videoSource
        }

        applyLanguagePreferences(preferredLanguageCode, if (subtitlesEnabled) preferredLanguageCode else null)

        _state.update {
            it.copy(
                status = StreamPlaybackStatus.BUFFERING,
                mode = StreamContentMode.VIDEO,
                episodeId = manifest.episodeId,
                activeStreamUrl = videoTrack.streamUrl,
                activeAudioLanguageCode = preferredLanguageCode,
                activeSubtitleLanguageCode = if (subtitlesEnabled) preferredLanguageCode else null,
                usingSidecarVoiceover = sidecarAudio != null,
                errorMessage = null
            )
        }

        player.setMediaSource(finalSource)
        player.prepare()
        if (resumePositionMs > 0L) player.seekTo(resumePositionMs)
        player.playWhenReady = autoPlay
    }

    /**
     * Streams a standalone episode voiceover audio track (MP3/M4A/AAC/HLS/DASH).
     */
    fun playEpisodeVoiceoverAudio(
        episodeId: String,
        track: MediaTrackRecord,
        autoPlay: Boolean = true
    ) {
        if (!StreamUrlValidator.isValidHttpsUrl(track.streamUrl)) {
            _state.update {
                it.copy(
                    status = StreamPlaybackStatus.ERROR,
                    errorMessage = "Audio voiceover URL must use HTTPS."
                )
            }
            return
        }

        val source = buildMediaSource(track.streamUrl, track.mimeType, emptyList())
        applyLanguagePreferences(track.languageCode, null)

        _state.update {
            it.copy(
                status = StreamPlaybackStatus.BUFFERING,
                mode = StreamContentMode.AUDIO_ONLY,
                episodeId = episodeId,
                activeStreamUrl = track.streamUrl,
                activeAudioLanguageCode = track.languageCode,
                usingSidecarVoiceover = true,
                errorMessage = null
            )
        }

        player.setMediaSource(source)
        player.prepare()
        player.playWhenReady = autoPlay
    }

    fun applyLanguagePreferences(audioLangCode: String, subtitleLangCode: String?) {
        val builder = player.trackSelectionParameters.buildUpon()
            .setPreferredAudioLanguage(audioLangCode)
        if (subtitleLangCode != null) {
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            builder.setPreferredTextLanguage(subtitleLangCode)
        } else {
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
        }
        player.trackSelectionParameters = builder.build()
        _state.update {
            it.copy(
                activeAudioLanguageCode = audioLangCode,
                activeSubtitleLanguageCode = subtitleLangCode
            )
        }
    }

    fun selectEmbeddedTrack(option: EmbeddedTrackOption, isAudio: Boolean) {
        val group = lastLoadedGroups.getOrNull(option.groupIndex) ?: return
        val override = TrackSelectionOverride(group.mediaTrackGroup, listOf(option.trackIndex))
        val builder = player.trackSelectionParameters.buildUpon()
        if (isAudio) {
            builder.setOverrideForType(override)
        } else {
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            builder.setOverrideForType(override)
        }
        player.trackSelectionParameters = builder.build()
    }

    fun disableSubtitles() {
        player.trackSelectionParameters = player.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            .build()
        _state.update { it.copy(activeSubtitleLanguageCode = null) }
    }

    fun togglePlayPause() {
        if (player.isPlaying) {
            player.pause()
        } else {
            if (player.playbackState == Player.STATE_ENDED) {
                player.seekTo(0L)
            }
            player.play()
        }
    }

    fun pause() = player.pause()
    fun resume() = player.play()
    fun seekTo(positionMs: Long) {
        val target = positionMs.coerceAtLeast(0L)
        player.seekTo(target)
        _state.update { it.copy(positionMs = target) }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        player.setPlaybackSpeed(clamped)
        _state.update { it.copy(playbackSpeed = clamped) }
    }

    fun stop() {
        stopPositionPolling()
        player.stop()
        player.clearMediaItems()
        lastLoadedGroups = emptyList()
        _state.value = MediaStreamState()
    }

    fun release() {
        stopPositionPolling()
        player.removeListener(listener)
        player.release()
        scope.cancel()
    }

    private fun buildMediaSource(
        url: String,
        mimeType: String,
        subtitles: List<MediaItem.SubtitleConfiguration>
    ): MediaSource {
        val item = MediaItem.Builder()
            .setUri(Uri.parse(url))
            .setMimeType(mimeType)
            .setSubtitleConfigurations(subtitles)
            .build()
        return when (mimeType) {
            MimeTypes.APPLICATION_M3U8 -> HlsMediaSource.Factory(httpDataSourceFactory).createMediaSource(item)
            MimeTypes.APPLICATION_MPD -> DashMediaSource.Factory(httpDataSourceFactory).createMediaSource(item)
            else -> ProgressiveMediaSource.Factory(httpDataSourceFactory).createMediaSource(item)
        }
    }

    private fun updateDiscoveredTracks(tracks: Tracks) {
        lastLoadedGroups = tracks.groups
        val audioOpts = mutableListOf<EmbeddedTrackOption>()
        val subOpts = mutableListOf<EmbeddedTrackOption>()

        tracks.groups.forEachIndexed { gIdx, group ->
            for (tIdx in 0 until group.length) {
                if (!group.isTrackSupported(tIdx)) continue
                val format = group.getTrackFormat(tIdx)
                val lang = format.language ?: "und"
                val displayLabel = format.label ?: lang.uppercase()
                val option = EmbeddedTrackOption(
                    id = "${gIdx}_${tIdx}_$lang",
                    groupIndex = gIdx,
                    trackIndex = tIdx,
                    languageCode = lang,
                    label = displayLabel,
                    isSelected = group.isTrackSelected(tIdx)
                )
                when (group.type) {
                    C.TRACK_TYPE_AUDIO -> audioOpts.add(option)
                    C.TRACK_TYPE_TEXT -> subOpts.add(option)
                }
            }
        }

        _state.update {
            it.copy(
                embeddedAudioTracks = audioOpts,
                embeddedSubtitleTracks = subOpts
            )
        }
    }

    private fun startPositionPolling() {
        if (positionJob?.isActive == true) return
        positionJob = scope.launch {
            while (isActive) {
                _state.update {
                    it.copy(
                        positionMs = player.currentPosition.coerceAtLeast(0L),
                        durationMs = player.duration.coerceAtLeast(0L),
                        bufferedPositionMs = player.bufferedPosition.coerceAtLeast(0L)
                    )
                }
                delay(500L)
            }
        }
    }

    private fun stopPositionPolling() {
        positionJob?.cancel()
        positionJob = null
    }
}
