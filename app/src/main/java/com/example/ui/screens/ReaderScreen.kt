package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TextDecrease
import androidx.compose.material.icons.rounded.TextIncrease
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AudioPlaybackState
import com.example.data.Episode
import com.example.data.EpisodeProgress
import com.example.data.IndianLanguage
import com.example.data.db.EpisodeLocalizationEntity
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.TextStreamState
import com.example.localization.IndicRamayanContent
import com.example.localization.RamayanLocalizationModule
import com.example.media.EpisodeMediaManifest
import com.example.media.MediaStreamState
import com.example.ui.components.BadgeTag
import com.example.ui.components.EpicArtwork
import com.example.ui.components.EpisodeMediaPlayerCard
import com.example.ui.components.ErrorBanner
import com.example.ui.components.GoldenDivider
import com.example.ui.components.IndicScriptQuickBar
import com.example.ui.components.LanguageSelectorPill
import com.example.ui.components.RamayanVideoWatermark

@Composable
fun ReaderScreen(
    episode: Episode,
    language: IndianLanguage,
    languages: List<IndianLanguage>,
    readerState: TextStreamState,
    modelUsed: String,
    fontScale: Float,
    progress: EpisodeProgress?,
    audioState: AudioPlaybackState,
    streamingPlayer: ExoPlayer,
    streamState: MediaStreamState,
    mediaManifest: EpisodeMediaManifest,
    activeLocalization: EpisodeLocalizationEntity? = null,
    translatedLanguages: Set<String> = emptySet(),
    autoTranslateOnSwitch: Boolean = true,
    translationSourceNote: String? = null,
    isDarkTheme: Boolean = false,
    onBack: () -> Unit,
    onOpenLanguagePicker: () -> Unit,
    onSelectLanguage: (IndianLanguage) -> Unit,
    onOpenTracksSheet: () -> Unit,
    onToggleAutoTranslate: () -> Unit = {},
    onGenerateEpisode: () -> Unit,
    onFontScaleDelta: (Float) -> Unit,
    onToggleBookmark: () -> Unit,
    onToggleCompleted: () -> Unit,
    onListen: () -> Unit,
    onToggleAudioPlayPause: () -> Unit,
    onSkipPrevParagraph: () -> Unit,
    onSkipNextParagraph: () -> Unit,
    onToggleTanpura: () -> Unit,
    onCycleSpeed: () -> Unit,
    onStopAudio: () -> Unit,
    onPlayVideoStream: () -> Unit,
    onToggleStreamPlayPause: () -> Unit,
    onSeekStream: (Long) -> Unit,
    onWatchTheater: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val locStrings = remember(language.code) { RamayanLocalizationModule.strings(language.code) }
    val localizedExcerpt = remember(language.code, episode.kanda) {
        IndicRamayanContent.excerpt(language.code, episode.kanda)
    }

    val isSpeakingThis = audioState.isPlaying && audioState.currentEpisodeId == episode.id
    val displayParagraphs = remember(readerState) {
        when (readerState) {
            is TextStreamState.Streaming -> splitReadableParagraphs(readerState.text)
            is TextStreamState.Success -> splitReadableParagraphs(readerState.text)
            else -> emptyList()
        }
    }

    val shareText = remember(episode, language, readerState) {
        val body = when (readerState) {
            is TextStreamState.Success -> readerState.text.take(3500)
            is TextStreamState.Streaming -> readerState.text.take(3500)
            else -> "${episode.openingShloka}\n${episode.shlokaMeaning}\n\n${episode.summary}\n\nDharma Reflection: ${episode.dharmaLesson}"
        }
        "Ramayan — Episode ${episode.number}: ${episode.title} (${language.nativeName})\n\n$body"
    }

    Surface(
        color = Color.Transparent,
        modifier = modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
            ) {
                // Top Action Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("reader_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to library")
                    }

                    LanguageSelectorPill(
                        language = language,
                        onClick = onOpenLanguagePicker
                    )

                    Row {
                        IconButton(
                            onClick = onToggleBookmark,
                            modifier = Modifier.testTag("reader_bookmark_button")
                        ) {
                            Icon(
                                imageVector = if (progress?.isBookmarked == true) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = "Bookmark episode",
                                tint = if (progress?.isBookmarked == true) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground
                            )
                        }
                        IconButton(
                            onClick = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Ramayan Ep. ${episode.number}: ${episode.title}")
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                                context.startActivity(Intent.createChooser(intent, "Share Episode"))
                            },
                            modifier = Modifier.testTag("reader_share_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share episode")
                        }
                    }
                }

                val displayTitle = activeLocalization?.localizedTitle?.takeIf { it.isNotBlank() } ?: episode.title
                val displaySummary = activeLocalization?.localizedSummary?.takeIf { it.isNotBlank() } ?: episode.summary
                val displayDharma = activeLocalization?.dharmaReflection?.takeIf { it.isNotBlank() }
                    ?: if (language.code != "en") localizedExcerpt.dharmaLine else episode.dharmaLesson

                // One-tap Indic + Sanskrit script quick switcher (checkmarks show saved translations)
                IndicScriptQuickBar(
                    languages = languages,
                    selectedCode = language.code,
                    onSelect = onSelectLanguage,
                    translatedCodes = translatedLanguages,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp)
                )

                // Multilingual Translation Engine Status & Auto-Translate Control Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = autoTranslateOnSwitch,
                        onClick = onToggleAutoTranslate,
                        leadingIcon = {
                            Icon(Icons.Rounded.Translate, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = {
                            Text(
                                text = locStrings.autoTranslate,
                                style = RamayanLocalizationModule.adaptTextStyle(MaterialTheme.typography.labelMedium, language.code),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("reader_auto_translate_chip")
                    )

                    if (!translatedLanguages.contains(language.code) && readerState !is TextStreamState.Loading && readerState !is TextStreamState.Streaming) {
                        FilterChip(
                            selected = false,
                            onClick = onGenerateEpisode,
                            leadingIcon = {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = {
                                Text(
                                    text = "${locStrings.translateAction} (${language.nativeName})",
                                    style = RamayanLocalizationModule.adaptTextStyle(MaterialTheme.typography.labelMedium, language.code),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("reader_quick_translate_chip")
                        )
                    } else if (!translationSourceNote.isNullOrBlank()) {
                        BadgeTag(
                            label = translationSourceNote,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    } else if (translatedLanguages.contains(language.code)) {
                        BadgeTag(
                            label = "${locStrings.offlineSaved} · ${translatedLanguages.size} langs",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }

                // Scrollable Content
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Header Art Banner
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(24.dp))
                        ) {
                            EpicArtwork(
                                drawableRes = episode.artworkRes,
                                contentDescription = displayTitle,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, Color(0xCC160A04))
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
                                Text(
                                    text = "${RamayanLocalizationModule.localizedKandaTitle(episode.kanda, language.code)} · ${RamayanLocalizationModule.formatEpisodeHeading(episode.number, language.code)}",
                                    style = RamayanLocalizationModule.adaptTextStyle(MaterialTheme.typography.labelSmall, language.code),
                                    color = Color(0xFFFFE3A3)
                                )
                                Text(
                                    text = displayTitle,
                                    style = RamayanLocalizationModule.adaptTextStyle(MaterialTheme.typography.headlineMedium, language.code),
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = episode.sanskritTitle,
                                    style = RamayanLocalizationModule.adaptTextStyle(MaterialTheme.typography.bodySmall, "sa"),
                                    color = Color(0xFFEDD9C2)
                                )
                            }
                        }
                    }

                    // Integrated Per-Episode Audio & Video Media Player
                    item {
                        EpisodeMediaPlayerCard(
                            episode = episode,
                            language = language,
                            audioState = audioState,
                            streamingPlayer = streamingPlayer,
                            streamState = streamState,
                            manifest = mediaManifest,
                            onPlayAudio = onListen,
                            onToggleAudioPlayPause = onToggleAudioPlayPause,
                            onStopAudio = onStopAudio,
                            onSkipPrevParagraph = onSkipPrevParagraph,
                            onSkipNextParagraph = onSkipNextParagraph,
                            onToggleTanpura = onToggleTanpura,
                            onCycleSpeed = onCycleSpeed,
                            onPlayVideoStream = onPlayVideoStream,
                            onToggleStreamPlayPause = onToggleStreamPlayPause,
                            onSeekStream = onSeekStream,
                            onOpenTheater = onWatchTheater,
                            onOpenTracksSheet = onOpenTracksSheet
                        )
                    }

                    // Shloka Callout
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = episode.openingShloka,
                                    style = RamayanLocalizationModule.adaptTextStyle(
                                        MaterialTheme.typography.titleLarge.copy(
                                            fontSize = (18f * fontScale).sp
                                        ),
                                        "sa"
                                    ),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = episode.shlokaMeaning,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontStyle = FontStyle.Italic,
                                        fontSize = (14f * fontScale).sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }

                    // Reading Controls Bar
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                BadgeTag(
                                    label = language.nativeName,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                if (modelUsed.isNotBlank()) {
                                    BadgeTag(
                                        label = modelUsed.replace("gemini-", "G"),
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onFontScaleDelta(-0.1f) },
                                    modifier = Modifier.testTag("reader_font_decrease")
                                ) {
                                    Icon(Icons.Rounded.TextDecrease, contentDescription = "Decrease font size")
                                }
                                IconButton(
                                    onClick = { onFontScaleDelta(0.1f) },
                                    modifier = Modifier.testTag("reader_font_increase")
                                ) {
                                    Icon(Icons.Rounded.TextIncrease, contentDescription = "Increase font size")
                                }
                            }
                        }
                    }

                    // Body state
                    when (readerState) {
                        is TextStreamState.Idle -> {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(
                                            text = locStrings.episodeOverview,
                                            style = RamayanLocalizationModule.adaptTextStyle(MaterialTheme.typography.titleMedium, language.code),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = localizedExcerpt.invocation,
                                            style = RamayanLocalizationModule.adaptTextStyle(
                                                MaterialTheme.typography.titleMedium.copy(
                                                    fontStyle = FontStyle.Italic,
                                                    fontSize = (16f * fontScale).sp
                                                ),
                                                language.code
                                            ),
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                        Text(
                                            text = localizedExcerpt.narrativePreview,
                                            style = RamayanLocalizationModule.adaptTextStyle(
                                                MaterialTheme.typography.bodyLarge.copy(
                                                    fontSize = (16f * fontScale).sp
                                                ),
                                                language.code
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${locStrings.dharmaReflection}: ${localizedExcerpt.dharmaLine}",
                                            style = RamayanLocalizationModule.adaptTextStyle(
                                                MaterialTheme.typography.bodyMedium.copy(fontSize = (14f * fontScale).sp),
                                                language.code
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        GoldenDivider()
                                        Text(
                                            text = displaySummary,
                                            style = RamayanLocalizationModule.adaptTextStyle(
                                                MaterialTheme.typography.bodyMedium.copy(
                                                    fontSize = (14.5f * fontScale).sp
                                                ),
                                                if (activeLocalization != null) language.code else "en"
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "${locStrings.keyCharacters}: ${episode.keyCharacters.joinToString(", ")}",
                                            style = RamayanLocalizationModule.adaptTextStyle(MaterialTheme.typography.bodySmall, language.code),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Button(
                                            onClick = onGenerateEpisode,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 52.dp)
                                                .testTag("write_full_episode_button")
                                        ) {
                                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = "${locStrings.writeFullEpisode} (${language.nativeName})",
                                                style = RamayanLocalizationModule.adaptTextStyle(MaterialTheme.typography.labelLarge, language.code)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        is TextStreamState.Loading -> {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(28.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                        Text(
                                            text = "Composing Episode ${episode.number} in ${language.nativeName}…",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Drawing from Valmiki's epic tradition with invocation, dialogues & dharma reflection.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        is TextStreamState.Error -> {
                            item {
                                ErrorBanner(
                                    message = readerState.message,
                                    onRetry = onGenerateEpisode
                                )
                            }
                        }

                        is TextStreamState.Streaming, is TextStreamState.Success -> {
                            if (readerState is TextStreamState.Streaming) {
                                item {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Streaming live in ${language.nativeName}…",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }

                            itemsIndexed(displayParagraphs) { idx, paragraph ->
                                val isHeading = isSectionHeading(paragraph)
                                val isActiveAudio = isSpeakingThis && audioState.currentParagraphIndex == idx
                                if (isHeading) {
                                    Column(modifier = Modifier.padding(top = 8.dp)) {
                                        Text(
                                            text = paragraph,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = (15f * fontScale).sp
                                            ),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        GoldenDivider(modifier = Modifier.padding(top = 4.dp))
                                    }
                                } else {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isActiveAudio) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                        else Color.Transparent
                                    ) {
                                        Text(
                                            text = paragraph,
                                            style = RamayanLocalizationModule.adaptTextStyle(
                                                MaterialTheme.typography.bodyLarge.copy(
                                                    fontSize = (16f * fontScale).sp
                                                ),
                                                language.code
                                            ),
                                            color = MaterialTheme.colorScheme.onBackground,
                                            modifier = Modifier.padding(
                                                horizontal = if (isActiveAudio) 10.dp else 0.dp,
                                                vertical = if (isActiveAudio) 6.dp else 0.dp
                                            )
                                        )
                                    }
                                }
                            }

                            if (readerState is TextStreamState.Success) {
                                item {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = onGenerateEpisode,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("regenerate_episode_button")
                                        ) {
                                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = locStrings.rewrite,
                                                style = RamayanLocalizationModule.adaptTextStyle(MaterialTheme.typography.labelLarge, language.code),
                                                maxLines = 1
                                            )
                                        }
                                        FilledTonalButton(
                                            onClick = onToggleCompleted,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("mark_complete_button")
                                        ) {
                                            Icon(
                                                imageVector = if (progress?.isCompleted == true) Icons.Rounded.CheckCircle else Icons.Outlined.CheckCircle,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = if (progress?.isCompleted == true) locStrings.completed else locStrings.markDone,
                                                style = RamayanLocalizationModule.adaptTextStyle(MaterialTheme.typography.labelLarge, language.code),
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Dharma Takeaway Footer
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp, bottom = 20.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = locStrings.dharmaReflection,
                                    style = RamayanLocalizationModule.adaptTextStyle(MaterialTheme.typography.labelSmall, language.code),
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                                Text(
                                    text = displayDharma,
                                    style = RamayanLocalizationModule.adaptTextStyle(
                                        MaterialTheme.typography.bodyLarge.copy(
                                            fontStyle = FontStyle.Italic,
                                            fontSize = (15f * fontScale).sp
                                        ),
                                        language.code
                                    ),
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                }

                // Bottom Quick Media Action Bar
                Surface(
                    tonalElevation = 6.dp,
                    shadowElevation = 8.dp,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = if (isSpeakingThis) onStopAudio else onListen,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("reader_listen_button")
                        ) {
                            Icon(
                                imageVector = if (isSpeakingThis) Icons.Rounded.Stop else Icons.Rounded.Headphones,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isSpeakingThis) locStrings.stopAudio else "${locStrings.listenAudio} (${language.nativeName})",
                                style = RamayanLocalizationModule.adaptTextStyle(MaterialTheme.typography.labelLarge, language.code),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        FilledTonalButton(
                            onClick = onWatchTheater,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("reader_theater_button")
                        ) {
                            Icon(Icons.Rounded.Movie, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = locStrings.watchTheater,
                                style = RamayanLocalizationModule.adaptTextStyle(MaterialTheme.typography.labelLarge, language.code),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun splitReadableParagraphs(raw: String): List<String> {
    return raw
        .replace("**", "")
        .replace("##", "")
        .replace("#", "")
        .split(Regex("\\n\\s*\\n|\\n"))
        .map { it.trim() }
        .filter { it.isNotEmpty() }
}

private fun isSectionHeading(text: String): Boolean {
    if (text.length > 68) return false
    val upper = text.uppercase()
    return text.matches(Regex("^\\d+\\..*")) ||
        (text.endsWith(":") && text.length < 48) ||
        upper == text && text.any { it.isLetter() }
}
