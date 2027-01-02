package com.example.ui.components

import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.data.Episode
import com.example.data.IndianLanguage
import com.example.localization.RamayanLocalizationModule
import com.example.media.EmbeddedTrackOption
import com.example.media.EpisodeMediaManifest
import com.example.media.MediaStreamState
import com.example.media.MediaTrackKind
import com.example.media.StreamPlaybackStatus
import com.example.media.StreamUrlValidator

/**
 * Lifecycle-aware Compose wrapper around Media3's [PlayerView] for real video stream rendering.
 */
@OptIn(UnstableApi::class)
@Composable
fun ExoVideoPlayerSurface(
    player: ExoPlayer,
    streamState: MediaStreamState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, player) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> player.pause()
                Lifecycle.Event.ON_RESUME -> Unit
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    this.player = player
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    keepScreenOn = true
                }
            },
            update = { view ->
                if (view.player !== player) {
                    view.player = player
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        if (streamState.status == StreamPlaybackStatus.BUFFERING) {
            CircularProgressIndicator(
                color = Color(0xFFFFE29C),
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(40.dp)
            )
        }

        if (streamState.status == StreamPlaybackStatus.ERROR) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xDD1A0B05),
                border = BorderStroke(1.dp, Color(0x88FF9E80)),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = streamState.errorMessage ?: "Unable to stream media.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Button(
                        onClick = onRetry,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Retry Stream")
                    }
                }
            }
        }

        RamayanVideoWatermark(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp)
        )
    }
}

/**
 * Modal bottom sheet for managing episode media streaming:
 * - Multi-language audio track & subtitle switching across 10 core Indic languages + English
 * - Discovered embedded HLS/DASH tracks from ExoPlayer
 * - Attaching real HTTPS video, per-language audio voiceover, and subtitle URLs saved in Room
 */
@ExperimentalMaterial3Api
@Composable
fun MediaTrackSwitcherSheet(
    episode: Episode,
    languages: List<IndianLanguage>,
    activeLanguage: IndianLanguage,
    manifest: EpisodeMediaManifest,
    streamState: MediaStreamState,
    onSelectLanguage: (IndianLanguage) -> Unit,
    onSelectEmbeddedAudio: (EmbeddedTrackOption) -> Unit,
    onSelectEmbeddedSubtitle: (EmbeddedTrackOption) -> Unit,
    onDisableSubtitles: () -> Unit,
    onSaveTrack: (kind: MediaTrackKind, languageCode: String, url: String) -> Unit,
    onRemoveTrack: (kind: MediaTrackKind, languageCode: String) -> Unit,
    onPlayVideoStream: () -> Unit,
    onPlayAudioStream: () -> Unit,
    onUseStoryboardMode: () -> Unit,
    onOpenAllLanguages: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val locStrings = RamayanLocalizationModule.strings(activeLanguage.code)

    var videoUrlInput by remember(manifest.videoTrack?.streamUrl) {
        mutableStateOf(manifest.videoTrack?.streamUrl.orEmpty())
    }
    var audioUrlInput by remember(activeLanguage.code, manifest.audioTracks[activeLanguage.code]?.streamUrl) {
        mutableStateOf(manifest.audioTracks[activeLanguage.code]?.streamUrl.orEmpty())
    }
    var subtitleUrlInput by remember(activeLanguage.code, manifest.subtitleTracks[activeLanguage.code]?.streamUrl) {
        mutableStateOf(manifest.subtitleTracks[activeLanguage.code]?.streamUrl.orEmpty())
    }
    var urlError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = locStrings.tracksAndStreams,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Ep. ${episode.number}: ${episode.title}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_tracks_sheet")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close tracks sheet")
                }
            }

            // Playback Source Mode
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onUseStoryboardMode,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("mode_storyboard_button")
                ) {
                    Text("Storyboard + TTS", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(
                    onClick = onPlayVideoStream,
                    enabled = manifest.hasRemoteVideo,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("mode_video_stream_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Stream Video", maxLines = 1)
                }
            }

            // Quick 10 Core Indic Language Tracks
            Text(
                text = "${locStrings.audioTrack} & Script (10 Indian Languages + English)",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            IndicScriptQuickBar(
                languages = languages,
                selectedCode = activeLanguage.code,
                onSelect = onSelectLanguage,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 0.dp)
            )
            OutlinedButton(
                onClick = {
                    onDismiss()
                    onOpenAllLanguages()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text("Browse All 23 Languages")
            }

            // Discovered Embedded Tracks (when HLS/DASH stream is active)
            if (streamState.embeddedAudioTracks.isNotEmpty() || streamState.embeddedSubtitleTracks.isNotEmpty()) {
                HorizontalDivider()
                if (streamState.embeddedAudioTracks.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Audiotrack, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                        Text("Stream Audio Tracks", style = MaterialTheme.typography.titleSmall)
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(streamState.embeddedAudioTracks, key = { it.id }) { opt ->
                            FilterChip(
                                selected = opt.isSelected,
                                onClick = { onSelectEmbeddedAudio(opt) },
                                label = { Text("${opt.label} (${opt.languageCode})") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
                if (streamState.embeddedSubtitleTracks.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Subtitles, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                        Text("Stream Subtitles", style = MaterialTheme.typography.titleSmall)
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = streamState.activeSubtitleLanguageCode == null,
                                onClick = onDisableSubtitles,
                                label = { Text("Off") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                        items(streamState.embeddedSubtitleTracks, key = { it.id }) { opt ->
                            FilterChip(
                                selected = opt.isSelected,
                                onClick = { onSelectEmbeddedSubtitle(opt) },
                                label = { Text("${opt.label} (${opt.languageCode})") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
            }

            HorizontalDivider()

            // Attach / Configure Episode Stream URLs (stored locally in Room)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Link, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = "Attach Stream URLs (Saved in Room)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = "Paste HTTPS HLS (.m3u8), DASH (.mpd), or MP4 links for video playback, plus a separate per-language voiceover audio stream (MP3/M4A/AAC) and VTT/SRT subtitles.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = videoUrlInput,
                onValueChange = { videoUrlInput = it; urlError = null },
                label = { Text("Episode Video Stream (HLS/DASH/MP4)") },
                placeholder = { Text("https://...") },
                leadingIcon = { Icon(Icons.Rounded.Videocam, contentDescription = null) },
                trailingIcon = {
                    if (manifest.videoTrack != null) {
                        IconButton(onClick = {
                            onRemoveTrack(MediaTrackKind.VIDEO, "und")
                            videoUrlInput = ""
                        }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove video URL")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("stream_video_url_input")
            )

            OutlinedTextField(
                value = audioUrlInput,
                onValueChange = { audioUrlInput = it; urlError = null },
                label = { Text("Voiceover Audio (${activeLanguage.englishName})") },
                placeholder = { Text("https://... (.mp3/.m4a/.m3u8)") },
                leadingIcon = { Icon(Icons.Rounded.Audiotrack, contentDescription = null) },
                trailingIcon = {
                    if (manifest.audioTracks.containsKey(activeLanguage.code)) {
                        IconButton(onClick = {
                            onRemoveTrack(MediaTrackKind.AUDIO_VOICEOVER, activeLanguage.code)
                            audioUrlInput = ""
                        }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove audio track URL")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("stream_audio_url_input")
            )

            OutlinedTextField(
                value = subtitleUrlInput,
                onValueChange = { subtitleUrlInput = it; urlError = null },
                label = { Text("Subtitle Track (${activeLanguage.englishName})") },
                placeholder = { Text("https://... (.vtt/.srt)") },
                leadingIcon = { Icon(Icons.Rounded.ClosedCaption, contentDescription = null) },
                trailingIcon = {
                    if (manifest.subtitleTracks.containsKey(activeLanguage.code)) {
                        IconButton(onClick = {
                            onRemoveTrack(MediaTrackKind.SUBTITLE, activeLanguage.code)
                            subtitleUrlInput = ""
                        }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove subtitle URL")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("stream_subtitle_url_input")
            )

            if (urlError != null) {
                Text(
                    text = urlError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val v = videoUrlInput.trim()
                        val a = audioUrlInput.trim()
                        val s = subtitleUrlInput.trim()
                        when {
                            v.isNotEmpty() && !StreamUrlValidator.isValidHttpsUrl(v) ->
                                urlError = "Video URL must start with https://"
                            a.isNotEmpty() && !StreamUrlValidator.isValidHttpsUrl(a) ->
                                urlError = "Audio voiceover URL must start with https://"
                            s.isNotEmpty() && !StreamUrlValidator.isValidHttpsUrl(s) ->
                                urlError = "Subtitle URL must start with https://"
                            v.isEmpty() && a.isEmpty() && s.isEmpty() ->
                                urlError = "Enter at least one HTTPS stream URL."
                            else -> {
                                urlError = null
                                if (v.isNotEmpty()) onSaveTrack(MediaTrackKind.VIDEO, "und", v)
                                if (a.isNotEmpty()) onSaveTrack(MediaTrackKind.AUDIO_VOICEOVER, activeLanguage.code, a)
                                if (s.isNotEmpty()) onSaveTrack(MediaTrackKind.SUBTITLE, activeLanguage.code, s)
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("save_stream_tracks_button")
                ) {
                    Text("Save Tracks")
                }

                if (manifest.audioTracks.containsKey(activeLanguage.code)) {
                    OutlinedButton(
                        onClick = onPlayAudioStream,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("play_audio_stream_button")
                    ) {
                        Text("Play Audio Track")
                    }
                }
            }

            // Saved Tracks Summary
            if (manifest.totalTrackCount > 0) {
                Spacer(Modifier.height(2.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = buildString {
                            append("Attached: ")
                            if (manifest.videoTrack != null) append("Video ")
                            if (manifest.audioTracks.isNotEmpty()) {
                                append("· Audio (${manifest.audioTracks.keys.joinToString(", ")}) ")
                            }
                            if (manifest.subtitleTracks.isNotEmpty()) {
                                append("· Sub (${manifest.subtitleTracks.keys.joinToString(", ")})")
                            }
                        }.trim(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}

fun formatStreamTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "%02d:%02d".format(mins, secs)
}
