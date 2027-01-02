package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AudioPlaybackState
import com.example.data.Episode
import com.example.data.IndianLanguage
import com.example.data.RamayanCatalog
import com.example.localization.RamayanLocalizationModule
import com.example.media.MediaStreamState
import com.example.media.StreamContentMode
import com.example.ui.components.BadgeTag
import com.example.ui.components.EpicArtwork
import com.example.ui.components.IndicScriptQuickBar
import com.example.ui.components.LanguageSelectorPill
import com.example.ui.components.RamayanLogoBadge
import com.example.ui.components.RamayanVideoWatermark
import com.example.ui.components.formatStreamTime
import kotlin.math.sin

@Composable
fun AudioScreen(
    language: IndianLanguage,
    languages: List<IndianLanguage>,
    activeEpisode: Episode,
    audioState: AudioPlaybackState,
    streamState: MediaStreamState,
    cachedIds: Set<String>,
    mediaTrackCounts: Map<String, Int>,
    onOpenLanguagePicker: () -> Unit,
    onSelectLanguage: (IndianLanguage) -> Unit,
    onOpenTracksSheet: () -> Unit,
    onPlayEpisode: (Episode) -> Unit,
    onTogglePlayPause: () -> Unit,
    onToggleStreamPlayPause: () -> Unit,
    onStop: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrev: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onToggleTanpura: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isAudioStreaming = streamState.mode == StreamContentMode.AUDIO_ONLY
    val nowPlayingEpisode = remember(audioState.currentEpisodeId, streamState.episodeId, activeEpisode, isAudioStreaming) {
        val id = if (isAudioStreaming) streamState.episodeId else audioState.currentEpisodeId
        RamayanCatalog.findEpisode(id ?: activeEpisode.id)
    }
    val locStrings = remember(language.code) { RamayanLocalizationModule.strings(language.code) }

    val speedOptions = listOf(0.8f, 1.0f, 1.2f, 1.4f)

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        RamayanLogoBadge(size = 40.dp)
                        Column {
                            Text(
                                text = "SPOKEN EPIC",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "Audio Narration",
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                    LanguageSelectorPill(
                        language = language,
                        onClick = onOpenLanguagePicker
                    )
                }
            }

            item {
                IndicScriptQuickBar(
                    languages = languages,
                    selectedCode = language.code,
                    onSelect = onSelectLanguage,
                    contentPadding = PaddingValues(horizontal = 0.dp)
                )
            }

            // Now Playing Hero Card
            item {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(186.dp)
                                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                        ) {
                            EpicArtwork(
                                drawableRes = nowPlayingEpisode.artworkRes,
                                contentDescription = nowPlayingEpisode.title,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color(0x22000000), Color(0xDD1A0C05))
                                        )
                                    )
                            )
                            RamayanVideoWatermark(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(12.dp)
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                BadgeTag(
                                    label = "EP ${nowPlayingEpisode.number} · ${language.nativeName}",
                                    containerColor = Color(0xAA3A1A08),
                                    contentColor = Color(0xFFFFE5B4)
                                )
                                Text(
                                    text = nowPlayingEpisode.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = nowPlayingEpisode.kanda.englishTitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFE7D3BE)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Animated waveform visualizer
                            AudioWaveformBar(
                                isPlaying = audioState.isPlaying || streamState.isPlaying || audioState.isTanpuraOn,
                                activeColor = MaterialTheme.colorScheme.primary,
                                inactiveColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp)
                            )

                            if (isAudioStreaming) {
                                Text(
                                    text = "Streaming Voiceover Track · ${language.nativeName} · ${formatStreamTime(streamState.positionMs)} / ${formatStreamTime(streamState.durationMs)}",
                                    style = RamayanLocalizationModule.adaptTextStyle(MaterialTheme.typography.labelSmall, language.code),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else if (audioState.currentParagraphText.isNotBlank()) {
                                Text(
                                    text = audioState.currentParagraphText,
                                    style = RamayanLocalizationModule.adaptTextStyle(MaterialTheme.typography.bodyMedium, language.code),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (!isAudioStreaming && audioState.totalParagraphs > 0) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    LinearProgressIndicator(
                                        progress = {
                                            ((audioState.currentParagraphIndex + 1).toFloat() /
                                                audioState.totalParagraphs.coerceAtLeast(1)).coerceIn(0f, 1f)
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(50))
                                    )
                                    Text(
                                        text = "Paragraph ${audioState.currentParagraphIndex + 1} of ${audioState.totalParagraphs} · ${audioState.ttsStatusMessage}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else if (!isAudioStreaming && audioState.ttsStatusMessage.isNotBlank()) {
                                Text(
                                    text = audioState.ttsStatusMessage,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            // Transport Controls
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = onSkipPrev,
                                    modifier = Modifier.testTag("audio_prev_button")
                                ) {
                                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous paragraph", modifier = Modifier.size(30.dp))
                                }
                                Spacer(Modifier.width(12.dp))
                                Surface(
                                    onClick = if (isAudioStreaming) onToggleStreamPlayPause else onTogglePlayPause,
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .testTag("audio_play_pause_button")
                                ) {
                                    val isPlayingNow = if (isAudioStreaming) streamState.isPlaying else audioState.isPlaying
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (isPlayingNow) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = if (isPlayingNow) "Pause narration" else "Play narration",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                IconButton(
                                    onClick = onSkipNext,
                                    modifier = Modifier.testTag("audio_next_button")
                                ) {
                                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next paragraph", modifier = Modifier.size(30.dp))
                                }
                                if (audioState.isPlaying || audioState.isPaused) {
                                    IconButton(
                                        onClick = onStop,
                                        modifier = Modifier.testTag("audio_stop_button")
                                    ) {
                                        Icon(Icons.Rounded.Stop, contentDescription = "Stop narration")
                                    }
                                }
                            }

                            // Speed & Tanpura row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                speedOptions.forEach { speed ->
                                    FilterChip(
                                        selected = kotlin.math.abs(audioState.speechRate - speed) < 0.05f,
                                        onClick = { onSetSpeed(speed) },
                                        label = { Text("${speed}x") },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("audio_speed_${speed}")
                                    )
                                }
                            }

                            FilledTonalButton(
                                onClick = onOpenTracksSheet,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("audio_tracks_button")
                            ) {
                                Icon(Icons.Rounded.Audiotrack, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                val attached = mediaTrackCounts[nowPlayingEpisode.id] ?: 0
                                Text(
                                    text = if (attached > 0) "${locStrings.tracksAndStreams} ($attached)"
                                    else "${locStrings.tracksAndStreams} · ${language.nativeName}",
                                    style = RamayanLocalizationModule.adaptTextStyle(MaterialTheme.typography.labelLarge, language.code),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Tanpura Ambience Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(24.dp)
                            )
                            Column {
                                Text(
                                    text = "Tanpura Ambience",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "Live synthesized Sa–Pa–Sa harmonic drone for serene listening",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                )
                            }
                        }
                        Switch(
                            checked = audioState.isTanpuraOn,
                            onCheckedChange = { onToggleTanpura() },
                            modifier = Modifier.testTag("tanpura_toggle_switch")
                        )
                    }
                }
            }

            // Queue Header
            item {
                Text(
                    text = "Episode Queue (${RamayanCatalog.episodes.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            items(RamayanCatalog.episodes, key = { it.id }) { ep ->
                val isCurrent = audioState.currentEpisodeId == ep.id && (audioState.isPlaying || audioState.isPaused)
                val isCached = cachedIds.contains(ep.id)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        1.dp,
                        if (isCurrent) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPlayEpisode(ep) }
                        .testTag("audio_queue_ep_${ep.number}")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                        ) {
                            EpicArtwork(
                                drawableRes = ep.artworkRes,
                                contentDescription = ep.title,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Ep. ${ep.number} · ${ep.title}",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isCurrent) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${ep.kanda.englishTitle} · ${if (isCached) "Full script ready" else "Summary narration ready"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isCurrent) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        Icon(
                            imageVector = if (isCurrent && audioState.isPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.Headphones,
                            contentDescription = "Play episode",
                            tint = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioWaveformBar(
    isPlaying: Boolean,
    activeColor: Color,
    inactiveColor: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "wave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    Canvas(modifier = modifier) {
        val barCount = 28
        val gap = 6.dp.toPx()
        val barWidth = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(3f)
        val midY = size.height / 2f

        for (i in 0 until barCount) {
            val amplitude = if (isPlaying) {
                (0.25f + 0.7f * kotlin.math.abs(sin(phase + i * 0.45f))).coerceIn(0.18f, 1f)
            } else {
                0.2f
            }
            val h = size.height * amplitude
            val x = i * (barWidth + gap)
            drawRoundRect(
                color = if (isPlaying) activeColor.copy(alpha = 0.55f + 0.45f * amplitude) else inactiveColor,
                topLeft = Offset(x, midY - h / 2f),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}
