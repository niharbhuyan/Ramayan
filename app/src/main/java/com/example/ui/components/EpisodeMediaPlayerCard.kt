package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.AudioPlaybackState
import com.example.data.Episode
import com.example.data.IndianLanguage
import com.example.localization.RamayanLocalizationModule
import com.example.media.EpisodeMediaManifest
import com.example.media.MediaStreamState
import com.example.media.StreamContentMode

/**
 * Reusable per-episode media player component supporting both traditional audio
 * narration (voiceover stream or TTS + Tanpura drone) and adaptive video episode
 * streaming via Jetpack Media3 across all supported Indian languages.
 */
@Composable
fun EpisodeMediaPlayerCard(
    episode: Episode,
    language: IndianLanguage,
    audioState: AudioPlaybackState,
    streamingPlayer: ExoPlayer,
    streamState: MediaStreamState,
    manifest: EpisodeMediaManifest,
    onPlayAudio: () -> Unit,
    onToggleAudioPlayPause: () -> Unit,
    onStopAudio: () -> Unit,
    onSkipPrevParagraph: () -> Unit,
    onSkipNextParagraph: () -> Unit,
    onToggleTanpura: () -> Unit,
    onCycleSpeed: () -> Unit,
    onPlayVideoStream: () -> Unit,
    onToggleStreamPlayPause: () -> Unit,
    onSeekStream: (Long) -> Unit,
    onOpenTheater: () -> Unit,
    onOpenTracksSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val locStrings = remember(language.code) { RamayanLocalizationModule.strings(language.code) }
    var isVideoMode by remember(episode.id) { mutableStateOf(false) }

    val isVideoStreamActive = streamState.mode == StreamContentMode.VIDEO && streamState.episodeId == episode.id
    val isAudioStreamActive = streamState.mode == StreamContentMode.AUDIO_ONLY && streamState.episodeId == episode.id
    val isTtsActiveForEpisode = audioState.currentEpisodeId == episode.id && (audioState.isPlaying || audioState.isPaused)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        tonalElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("episode_media_player_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Mode Switcher Header: Audio Narration vs Video Episode
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = !isVideoMode,
                    onClick = { isVideoMode = false },
                    leadingIcon = {
                        Icon(Icons.Rounded.Headphones, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = {
                        Text(
                            text = locStrings.voiceoverNarration,
                            style = RamayanLocalizationModule.adaptTextStyle(MaterialTheme.typography.labelMedium, language.code),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("player_mode_audio")
                )
                FilterChip(
                    selected = isVideoMode,
                    onClick = { isVideoMode = true },
                    leadingIcon = {
                        Icon(Icons.Rounded.Movie, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = {
                        Text(
                            text = locStrings.videoStream,
                            style = RamayanLocalizationModule.adaptTextStyle(MaterialTheme.typography.labelMedium, language.code),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("player_mode_video")
                )
            }

            if (isVideoMode) {
                // Video Viewport (Real Media3 PlayerView when stream attached, else Artwork preview)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black)
                ) {
                    if (isVideoStreamActive) {
                        ExoVideoPlayerSurface(
                            player = streamingPlayer,
                            streamState = streamState,
                            onRetry = onPlayVideoStream,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        EpicArtwork(
                            drawableRes = episode.artworkRes,
                            contentDescription = episode.title,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(listOf(Color(0x33000000), Color(0xCC160A04)))
                                )
                        )
                        RamayanVideoWatermark(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                onClick = {
                                    if (manifest.hasRemoteVideo) onPlayVideoStream() else onOpenTheater()
                                },
                                shape = CircleShape,
                                color = Color(0xFFE68A2E),
                                modifier = Modifier
                                    .size(56.dp)
                                    .testTag("inline_video_play_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = if (manifest.hasRemoteVideo) "Stream video episode" else "Open in Theater",
                                        tint = Color(0xFF1E0D02),
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (manifest.hasRemoteVideo) {
                                    "Stream ready · ${language.nativeName}"
                                } else {
                                    "Open Storyboard Theater or attach stream"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFFFE5B4),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (isVideoStreamActive && streamState.durationMs > 0L) {
                    Slider(
                        value = streamState.positionMs.toFloat().coerceIn(0f, streamState.durationMs.toFloat()),
                        onValueChange = { onSeekStream(it.toLong()) },
                        valueRange = 0f..streamState.durationMs.toFloat(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(formatStreamTime(streamState.positionMs), style = MaterialTheme.typography.labelSmall)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onSeekStream((streamState.positionMs - 10_000L).coerceAtLeast(0L)) }) {
                                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Rewind 10 seconds")
                            }
                            IconButton(
                                onClick = onToggleStreamPlayPause,
                                modifier = Modifier.testTag("inline_video_play_pause")
                            ) {
                                Icon(
                                    imageVector = if (streamState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (streamState.isPlaying) "Pause video" else "Play video"
                                )
                            }
                            IconButton(onClick = { onSeekStream((streamState.positionMs + 10_000L).coerceAtMost(streamState.durationMs.coerceAtLeast(0L))) }) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = "Forward 10 seconds")
                            }
                        }
                        Text(formatStreamTime(streamState.durationMs), style = MaterialTheme.typography.labelSmall)
                    }
                }

                // Synchronized Audio Track Status Indicator
                val syncAudioLabel = when {
                    streamState.usingSidecarVoiceover -> "${locStrings.audioTrack}: ${language.nativeName} (Synced Voiceover)"
                    manifest.audioTracks.containsKey(language.code) -> "${locStrings.audioTrack}: ${language.nativeName} Ready"
                    else -> "${locStrings.audioTrack}: ${language.nativeName} (Narration / Stream)"
                }
                Text(
                    text = syncAudioLabel,
                    style = RamayanLocalizationModule.adaptTextStyle(MaterialTheme.typography.labelSmall, language.code),
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                // Audio Narration Compact Deck
                val statusLine = when {
                    isAudioStreamActive -> "Streaming ${language.nativeName} · ${formatStreamTime(streamState.positionMs)} / ${formatStreamTime(streamState.durationMs)}"
                    isTtsActiveForEpisode && audioState.totalParagraphs > 0 ->
                        "Segment ${audioState.currentParagraphIndex + 1}/${audioState.totalParagraphs} · ${language.nativeName}"
                    manifest.hasAnyRemoteAudio -> "Voiceover stream attached · ${language.nativeName}"
                    else -> "Traditional narration ready · ${language.nativeName}"
                }

                Text(
                    text = statusLine,
                    style = RamayanLocalizationModule.adaptTextStyle(MaterialTheme.typography.labelMedium, language.code),
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (isAudioStreamActive && streamState.durationMs > 0L) {
                    Slider(
                        value = streamState.positionMs.toFloat().coerceIn(0f, streamState.durationMs.toFloat()),
                        onValueChange = { onSeekStream(it.toLong()) },
                        valueRange = 0f..streamState.durationMs.toFloat(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onSkipPrevParagraph) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous segment")
                        }
                        val playingNow = if (isAudioStreamActive) streamState.isPlaying else (isTtsActiveForEpisode && audioState.isPlaying)
                        Surface(
                            onClick = {
                                when {
                                    isAudioStreamActive -> onToggleStreamPlayPause()
                                    isTtsActiveForEpisode -> onToggleAudioPlayPause()
                                    else -> onPlayAudio()
                                }
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("inline_audio_play_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (playingNow) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (playingNow) "Pause audio" else "Play audio",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        IconButton(onClick = onSkipNextParagraph) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Next segment")
                        }
                        if (isTtsActiveForEpisode || isAudioStreamActive) {
                            IconButton(onClick = onStopAudio) {
                                Icon(Icons.Rounded.Stop, contentDescription = "Stop playback")
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(
                            onClick = onCycleSpeed,
                            modifier = Modifier.testTag("inline_player_speed_button")
                        ) {
                            Text(
                                text = "${audioState.speechRate}x",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = onToggleTanpura,
                            modifier = Modifier.testTag("inline_player_tanpura_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = "Toggle Tanpura drone",
                                tint = if (audioState.isTanpuraOn) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Shared Multi-Language Audio & Stream Track Action
            FilledTonalButton(
                onClick = onOpenTracksSheet,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("inline_player_tracks_button")
            ) {
                Icon(Icons.Rounded.Audiotrack, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                val label = if (manifest.totalTrackCount > 0) {
                    "${locStrings.tracksAndStreams} · ${language.nativeName} (${manifest.totalTrackCount})"
                } else {
                    "${locStrings.tracksAndStreams} · ${locStrings.audioTrack}: ${language.nativeName}"
                }
                Text(
                    text = label,
                    style = RamayanLocalizationModule.adaptTextStyle(MaterialTheme.typography.labelLarge, language.code),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
