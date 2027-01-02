package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ArtAspectRatio
import com.example.data.ArtResolution
import com.example.data.AudioPlaybackState
import com.example.data.Episode
import com.example.data.ImageGenState
import com.example.data.IndianLanguage
import com.example.data.RamayanCatalog
import com.example.data.SceneCue
import com.example.data.StoryboardGenState
import androidx.media3.exoplayer.ExoPlayer
import com.example.localization.RamayanLocalizationModule
import com.example.media.EpisodeMediaManifest
import com.example.media.MediaStreamState
import com.example.media.StreamContentMode
import com.example.ui.components.BadgeTag
import com.example.ui.components.EpicArtwork
import com.example.ui.components.ErrorBanner
import com.example.ui.components.ExoVideoPlayerSurface
import com.example.ui.components.LanguageSelectorPill
import com.example.ui.components.RamayanLogoBadge
import com.example.ui.components.RamayanVideoWatermark
import com.example.ui.components.formatStreamTime
import com.example.ui.theme.DiyaGlow
import kotlinx.coroutines.delay

@Composable
fun TheaterScreen(
    episode: Episode,
    language: IndianLanguage,
    scenes: List<SceneCue>,
    storyboardState: StoryboardGenState,
    sceneBitmaps: Map<String, Bitmap>,
    imageGenState: ImageGenState,
    audioState: AudioPlaybackState,
    streamingPlayer: ExoPlayer,
    streamState: MediaStreamState,
    mediaManifest: EpisodeMediaManifest,
    onOpenLanguagePicker: () -> Unit,
    onOpenTracksSheet: () -> Unit,
    onSelectEpisode: (Episode) -> Unit,
    onGenerateStoryboard: () -> Unit,
    onGenerateSceneImage: (SceneCue, ArtAspectRatio, ArtResolution) -> Unit,
    onSpeakScene: (String) -> Unit,
    onStopAudio: () -> Unit,
    onToggleTanpura: () -> Unit,
    onToggleStreamPlayPause: () -> Unit,
    onSeekStream: (Long) -> Unit,
    onRetryStream: () -> Unit,
    onSetStreamSubtitles: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val safeScenes = if (scenes.isNotEmpty()) scenes else episode.defaultScenes
    val locStrings = remember(language.code) { RamayanLocalizationModule.strings(language.code) }
    var currentSceneIndex by remember(episode.id, safeScenes.size) { mutableIntStateOf(0) }
    var isPlayingTheater by remember(episode.id) { mutableStateOf(false) }
    var showSubtitles by remember { mutableStateOf(true) }
    var selectedAspect by remember { mutableStateOf(ArtAspectRatio.LANDSCAPE_16_9) }
    var selectedResolution by remember { mutableStateOf(ArtResolution.SIZE_4K) }

    val isVideoStreaming = streamState.mode == StreamContentMode.VIDEO && streamState.episodeId == episode.id
    val activeScene = safeScenes.getOrElse(currentSceneIndex) { safeScenes.first() }
    val activeBitmap = sceneBitmaps["${episode.id}_s${activeScene.sceneNumber}"]

    // Auto-advance scenes smoothly while storyboard theater playback is active
    LaunchedEffect(isPlayingTheater, isVideoStreaming, currentSceneIndex, safeScenes) {
        if (isPlayingTheater && !isVideoStreaming) {
            onSpeakScene(activeScene.narration)
            delay(activeScene.durationSeconds * 1000L)
            if (currentSceneIndex < safeScenes.lastIndex) {
                currentSceneIndex += 1
            } else {
                isPlayingTheater = false
                onStopAudio()
            }
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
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
                                text = "CINEMATIC STORYBOARD",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "Epic Theater",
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

            // Video Player Viewport
            item {
                val kenBurns = rememberInfiniteTransition(label = "ken_burns")
                val scale by kenBurns.animateFloat(
                    initialValue = 1.0f,
                    targetValue = 1.12f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 12000, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "kb_scale"
                )
                val panX by kenBurns.animateFloat(
                    initialValue = -18f,
                    targetValue = 18f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 14000, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "kb_pan"
                )
                val emberPhase by kenBurns.animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 6000, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "ember"
                )

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.Black,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9.5f)
                        .testTag("theater_video_viewport")
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (isVideoStreaming) {
                            ExoVideoPlayerSurface(
                                player = streamingPlayer,
                                streamState = streamState,
                                onRetry = onRetryStream,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            AnimatedContent(
                                targetState = activeScene.sceneNumber to activeBitmap,
                                transitionSpec = { fadeIn(tween(650)) togetherWith fadeOut(tween(650)) },
                                label = "scene_transition"
                            ) { (_, bmp) ->
                                val motionModifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        if (isPlayingTheater) {
                                            scaleX = scale
                                            scaleY = scale
                                            translationX = panX
                                        }
                                    }
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = activeScene.heading,
                                        contentScale = ContentScale.Crop,
                                        modifier = motionModifier
                                    )
                                } else {
                                    EpicArtwork(
                                        drawableRes = episode.artworkRes,
                                        contentDescription = activeScene.heading,
                                        modifier = motionModifier
                                    )
                                }
                            }
                        }

                        // Warm cinematic vignette + floating golden diya embers
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color(0x55090402),
                                            Color.Transparent,
                                            Color(0xDD0D0603)
                                        )
                                    )
                                )
                        )
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            for (i in 0 until 12) {
                                val x = ((i * 89 + emberPhase * 120f) % size.width)
                                val y = size.height - (((i * 67 + emberPhase * size.height) % size.height))
                                drawCircle(
                                    color = DiyaGlow.copy(alpha = 0.25f + (i % 3) * 0.14f),
                                    radius = (2.2f + (i % 3) * 1.1f).dp.toPx(),
                                    center = Offset(x, y)
                                )
                            }
                        }

                        // Top overlay badges
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BadgeTag(
                                label = if (isVideoStreaming) {
                                    "EP ${episode.number} · ${if (streamState.usingSidecarVoiceover) "MERGED VOICEOVER" else "ADAPTIVE STREAM"}"
                                } else {
                                    "EP ${episode.number} · SCENE ${activeScene.sceneNumber}/${safeScenes.size}"
                                },
                                containerColor = Color(0xB3160A04),
                                contentColor = Color(0xFFFFE5B4)
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BadgeTag(
                                    label = when {
                                        isVideoStreaming -> "${language.nativeName} Track"
                                        activeBitmap != null -> "${selectedResolution.label} AI Frame"
                                        else -> "4K UHD Theater"
                                    },
                                    containerColor = if (isVideoStreaming || activeBitmap != null) Color(0xCCE68A2E) else Color(0x99341B0A),
                                    contentColor = if (isVideoStreaming || activeBitmap != null) Color(0xFF1E0D02) else Color(0xFFFFE5B4),
                                    leadingSpark = true
                                )
                                if (!isVideoStreaming) {
                                    RamayanVideoWatermark()
                                }
                            }
                        }

                        // Bottom subtitle & title bar
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = activeScene.heading,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFFFFE29C),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (showSubtitles) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0x99000000)
                                ) {
                                    Text(
                                        text = activeScene.narration,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            LinearProgressIndicator(
                                progress = {
                                    ((currentSceneIndex + 1).toFloat() / safeScenes.size.coerceAtLeast(1))
                                },
                                color = Color(0xFFE68A2E),
                                trackColor = Color(0x55FFFFFF),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(50))
                            )
                        }
                    }
                }
            }

            // Multi-Track Stream Seek Slider (shown when real Media3 stream is active)
            if (isVideoStreaming && streamState.durationMs > 0L) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Slider(
                            value = streamState.positionMs.toFloat().coerceIn(0f, streamState.durationMs.toFloat()),
                            onValueChange = { onSeekStream(it.toLong()) },
                            valueRange = 0f..streamState.durationMs.toFloat(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("theater_stream_seek_slider")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = formatStreamTime(streamState.positionMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatStreamTime(streamState.durationMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Player Transport Controls
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                showSubtitles = !showSubtitles
                                if (isVideoStreaming) onSetStreamSubtitles(showSubtitles)
                            },
                            modifier = Modifier.testTag("theater_subtitle_toggle")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ClosedCaption,
                                contentDescription = locStrings.subtitles,
                                tint = if (showSubtitles) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = {
                                if (isVideoStreaming) {
                                    onSeekStream((streamState.positionMs - 10_000L).coerceAtLeast(0L))
                                } else if (currentSceneIndex > 0) {
                                    currentSceneIndex--
                                }
                            },
                            modifier = Modifier.testTag("theater_prev_scene")
                        ) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", modifier = Modifier.size(30.dp))
                        }
                        Surface(
                            onClick = {
                                if (isVideoStreaming) {
                                    onToggleStreamPlayPause()
                                } else {
                                    val nextPlay = !isPlayingTheater
                                    isPlayingTheater = nextPlay
                                    if (!nextPlay) onStopAudio()
                                }
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(58.dp)
                                .testTag("theater_play_button")
                        ) {
                            val playingNow = if (isVideoStreaming) streamState.isPlaying else isPlayingTheater
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (playingNow) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (playingNow) "Pause Theater" else "Play Theater",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                if (isVideoStreaming) {
                                    onSeekStream((streamState.positionMs + 10_000L).coerceAtMost(streamState.durationMs.coerceAtLeast(0L)))
                                } else if (currentSceneIndex < safeScenes.lastIndex) {
                                    currentSceneIndex++
                                }
                            },
                            modifier = Modifier.testTag("theater_next_scene")
                        ) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Next", modifier = Modifier.size(30.dp))
                        }
                        IconButton(
                            onClick = onToggleTanpura,
                            modifier = Modifier.testTag("theater_tanpura_toggle")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = "Toggle ambient Tanpura soundtrack",
                                tint = if (audioState.isTanpuraOn) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Active Multi-Language Audio Track & Stream Switcher Pill
                    FilledTonalButton(
                        onClick = onOpenTracksSheet,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("theater_tracks_button")
                    ) {
                        Icon(Icons.Rounded.Audiotrack, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        val trackSummary = if (mediaManifest.hasRemoteVideo || mediaManifest.hasAnyRemoteAudio) {
                            "${locStrings.tracksAndStreams} · ${language.nativeName} (${mediaManifest.totalTrackCount} attached)"
                        } else {
                            "${locStrings.tracksAndStreams} · ${locStrings.audioTrack}: ${language.nativeName}"
                        }
                        Text(
                            text = trackSummary,
                            style = RamayanLocalizationModule.adaptTextStyle(MaterialTheme.typography.labelLarge, language.code),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // AI Director Actions
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Videocam, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "AI Storyboard & Frame Studio",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Button(
                            onClick = onGenerateStoryboard,
                            enabled = storyboardState !is StoryboardGenState.Loading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("generate_storyboard_button")
                        ) {
                            if (storyboardState is StoryboardGenState.Loading) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Writing 5-Scene Script…")
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Generate AI Storyboard in ${language.nativeName}")
                            }
                        }

                        if (storyboardState is StoryboardGenState.Error) {
                            ErrorBanner(message = storyboardState.message, onRetry = onGenerateStoryboard)
                        }

                        Text(
                            text = "Scene Frame Ratio & Resolution",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(ArtAspectRatio.entries) { ratio ->
                                FilterChip(
                                    selected = selectedAspect == ratio,
                                    onClick = { selectedAspect = ratio },
                                    label = { Text(ratio.label) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                            items(ArtResolution.entries) { res ->
                                FilterChip(
                                    selected = selectedResolution == res,
                                    onClick = { selectedResolution = res },
                                    label = { Text(res.label) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }

                        FilledTonalButton(
                            onClick = {
                                onGenerateSceneImage(activeScene, selectedAspect, selectedResolution)
                            },
                            enabled = imageGenState !is ImageGenState.Loading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("generate_scene_image_button")
                        ) {
                            if (imageGenState is ImageGenState.Loading) {
                                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Painting Scene (30–60s)…")
                            } else {
                                Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Generate ${selectedResolution.label} Art for Scene ${activeScene.sceneNumber}")
                            }
                        }

                        if (imageGenState is ImageGenState.Error) {
                            ErrorBanner(
                                message = imageGenState.message,
                                onRetry = { onGenerateSceneImage(activeScene, selectedAspect, selectedResolution) }
                            )
                        }
                    }
                }
            }

            // Scene-by-scene breakdown
            item {
                Text(
                    text = "Scene Timeline (${safeScenes.size} Scenes)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            itemsIndexed(safeScenes) { index, scene ->
                val isSelected = index == currentSceneIndex
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { currentSceneIndex = index }
                        .testTag("scene_card_${scene.sceneNumber}")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Scene ${scene.sceneNumber}: ${scene.heading}",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${scene.durationSeconds}s",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = scene.narration,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Camera: ${scene.cameraDirection}",
                            style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            // Switch Episode Strip
            item {
                Text(
                    text = "Switch Episode",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(RamayanCatalog.episodes.take(14), key = { it.id }) { ep ->
                        val active = ep.id == episode.id
                        FilterChip(
                            selected = active,
                            onClick = { onSelectEpisode(ep) },
                            label = { Text("Ep ${ep.number}: ${ep.title.take(18)}") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        }
    }
}
