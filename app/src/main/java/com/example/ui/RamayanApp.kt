package com.example.ui

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppTab
import com.example.data.RamayanCatalog
import androidx.compose.material3.ExperimentalMaterial3Api
import com.example.ui.components.AudioPlayerBottomSheet
import com.example.ui.components.FloatingMiniAudioBar
import com.example.ui.components.LanguagePickerSheet
import com.example.ui.components.MediaTrackSwitcherSheet
import com.example.ui.components.RamayanWatermarkLayer
import com.example.ui.screens.AudioScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.ReaderScreen
import com.example.ui.screens.ScholarScreen
import com.example.ui.screens.TheaterScreen
import com.example.ui.theme.RamayanTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RamayanApp(viewModel: RamayanViewModel) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    val useDark = prefs.darkMode ?: systemDark

    val languages by viewModel.languages.collectAsStateWithLifecycle()
    val kandas by viewModel.kandas.collectAsStateWithLifecycle()
    val filteredEpisodes by viewModel.managedEpisodes.collectAsStateWithLifecycle()
    val episodeFilterMode by viewModel.episodeFilterMode.collectAsStateWithLifecycle()
    val languageCoverage by viewModel.languageCoverage.collectAsStateWithLifecycle()
    val totalCachedCount by viewModel.totalCachedCount.collectAsStateWithLifecycle()

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val selectedKanda by viewModel.selectedKanda.collectAsStateWithLifecycle()
    val activeEpisodeId by viewModel.activeEpisodeId.collectAsStateWithLifecycle()
    val isReaderOpen by viewModel.isReaderOpen.collectAsStateWithLifecycle()
    val showLanguagePicker by viewModel.showLanguagePicker.collectAsStateWithLifecycle()
    val showAudioSheet by viewModel.showAudioSheet.collectAsStateWithLifecycle()
    val showMediaTracksSheet by viewModel.showMediaTracksSheet.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val cachedIds by viewModel.cachedEpisodeIds.collectAsStateWithLifecycle()
    val progressMap by viewModel.progressMap.collectAsStateWithLifecycle()
    val readerState by viewModel.readerState.collectAsStateWithLifecycle()
    val modelUsed by viewModel.activeModelUsed.collectAsStateWithLifecycle()
    val audioState by viewModel.audioState.collectAsStateWithLifecycle()
    val streamState by viewModel.streamState.collectAsStateWithLifecycle()
    val activeMediaManifest by viewModel.activeMediaManifest.collectAsStateWithLifecycle()
    val mediaTrackCounts by viewModel.mediaTrackCounts.collectAsStateWithLifecycle()
    val activeEpisodeLocalization by viewModel.activeEpisodeLocalization.collectAsStateWithLifecycle()
    val translatedLanguages by viewModel.activeEpisodeTranslatedLanguages.collectAsStateWithLifecycle()
    val translationSourceNote by viewModel.translationSourceNote.collectAsStateWithLifecycle()

    val theaterScenes by viewModel.theaterScenes.collectAsStateWithLifecycle()
    val storyboardState by viewModel.storyboardState.collectAsStateWithLifecycle()
    val sceneBitmaps by viewModel.sceneBitmaps.collectAsStateWithLifecycle()
    val theaterImageState by viewModel.theaterImageState.collectAsStateWithLifecycle()

    val scholarMessages by viewModel.scholarMessages.collectAsStateWithLifecycle()
    val scholarStreaming by viewModel.scholarStreamingText.collectAsStateWithLifecycle()
    val scholarError by viewModel.scholarError.collectAsStateWithLifecycle()
    val isDeepThinking by viewModel.isDeepThinking.collectAsStateWithLifecycle()
    val studioImageState by viewModel.studioImageState.collectAsStateWithLifecycle()
    val visionState by viewModel.visionAnalysisState.collectAsStateWithLifecycle()

    val language = languages.firstOrNull { it.code == prefs.languageCode }
        ?: RamayanCatalog.findLanguage(prefs.languageCode)
    val activeEpisode = RamayanCatalog.findEpisode(activeEpisodeId)

    RamayanTheme(darkTheme = useDark) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            if (isReaderOpen) {
                ReaderScreen(
                    episode = activeEpisode,
                    language = language,
                    languages = languages,
                    readerState = readerState,
                    modelUsed = modelUsed,
                    fontScale = prefs.readerFontScale,
                    progress = progressMap[activeEpisode.id],
                    audioState = audioState,
                    streamingPlayer = viewModel.streamingEngine.player,
                    streamState = streamState,
                    mediaManifest = activeMediaManifest,
                    activeLocalization = activeEpisodeLocalization,
                    translatedLanguages = translatedLanguages,
                    autoTranslateOnSwitch = prefs.autoTranslateOnSwitch,
                    translationSourceNote = translationSourceNote,
                    isDarkTheme = useDark,
                    onBack = { viewModel.closeReader() },
                    onOpenLanguagePicker = { viewModel.openLanguagePicker() },
                    onSelectLanguage = { viewModel.selectLanguage(it) },
                    onOpenTracksSheet = { viewModel.openMediaTracksSheet() },
                    onToggleAutoTranslate = { viewModel.toggleAutoTranslateOnSwitch() },
                    onGenerateEpisode = { viewModel.generateFullEpisode(activeEpisode, language) },
                    onFontScaleDelta = { viewModel.adjustFontScale(it) },
                    onToggleBookmark = { viewModel.toggleBookmark(activeEpisode.id) },
                    onToggleCompleted = { viewModel.toggleCompleted(activeEpisode.id) },
                    onListen = {
                        viewModel.playEpisodeAudio(activeEpisode)
                        viewModel.openAudioSheet()
                    },
                    onToggleAudioPlayPause = { viewModel.togglePlayPauseAudio() },
                    onSkipPrevParagraph = { viewModel.skipPrevParagraph() },
                    onSkipNextParagraph = { viewModel.skipNextParagraph() },
                    onToggleTanpura = { viewModel.toggleTanpuraDrone() },
                    onCycleSpeed = { viewModel.cycleSpeechRate() },
                    onStopAudio = { viewModel.stopAudio() },
                    onPlayVideoStream = { viewModel.playEpisodeVideoStream() },
                    onToggleStreamPlayPause = { viewModel.toggleMediaStreamPlayPause() },
                    onSeekStream = { viewModel.seekMediaStream(it) },
                    onWatchTheater = { viewModel.openEpisodeInTheater(activeEpisode) }
                )
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 640.dp

                    Scaffold(
                        containerColor = Color.Transparent,
                        contentWindowInsets = WindowInsets.safeDrawing,
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar(
                                windowInsets = WindowInsets.navigationBars,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            ) {
                                AppTab.entries.forEach { tab ->
                                    val selected = selectedTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(tab) },
                                        icon = {
                                            Icon(
                                                imageVector = tabIcon(tab, selected),
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label, maxLines = 1) },
                                        modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                            ) {
                                Spacer(Modifier.height(16.dp))
                                AppTab.entries.forEach { tab ->
                                    val selected = selectedTab == tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(tab) },
                                        icon = {
                                            Icon(
                                                imageVector = tabIcon(tab, selected),
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label) },
                                        modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                                    )
                                }
                            }
                        }

                        Crossfade(
                            targetState = selectedTab,
                            label = "tab_crossfade",
                            modifier = Modifier.weight(1f)
                        ) { tab ->
                            when (tab) {
                                AppTab.EPICS -> LibraryScreen(
                                    language = language,
                                    languages = languages,
                                    kandas = kandas,
                                    episodes = filteredEpisodes,
                                    selectedKanda = selectedKanda,
                                    episodeFilterMode = episodeFilterMode,
                                    searchQuery = searchQuery,
                                    cachedIds = cachedIds,
                                    mediaTrackCounts = mediaTrackCounts,
                                    totalCachedCount = totalCachedCount,
                                    progressMap = progressMap,
                                    lastEpisodeId = prefs.lastEpisodeId,
                                    isDarkTheme = useDark,
                                    onToggleTheme = { viewModel.toggleDarkMode(useDark) },
                                    onOpenLanguagePicker = { viewModel.openLanguagePicker() },
                                    onSelectLanguage = { viewModel.selectLanguage(it) },
                                    onSelectKanda = { viewModel.selectKanda(it) },
                                    onSelectFilterMode = { viewModel.selectEpisodeFilterMode(it) },
                                    onSearchChange = { viewModel.updateSearchQuery(it) },
                                    onOpenEpisode = { viewModel.openEpisode(it) },
                                    onPlayAudio = { viewModel.openEpisodeInAudio(it) },
                                    onWatchTheater = { viewModel.openEpisodeInTheater(it) },
                                    onToggleBookmark = { viewModel.toggleBookmark(it) }
                                )

                                AppTab.AUDIO -> AudioScreen(
                                    language = language,
                                    languages = languages,
                                    activeEpisode = activeEpisode,
                                    audioState = audioState,
                                    streamState = streamState,
                                    cachedIds = cachedIds,
                                    mediaTrackCounts = mediaTrackCounts,
                                    onOpenLanguagePicker = { viewModel.openLanguagePicker() },
                                    onSelectLanguage = { viewModel.selectLanguage(it) },
                                    onOpenTracksSheet = { viewModel.openMediaTracksSheet() },
                                    onPlayEpisode = { viewModel.playEpisodeAudio(it) },
                                    onTogglePlayPause = { viewModel.togglePlayPauseAudio() },
                                    onToggleStreamPlayPause = { viewModel.toggleMediaStreamPlayPause() },
                                    onStop = { viewModel.stopAudio() },
                                    onSkipNext = { viewModel.skipNextParagraph() },
                                    onSkipPrev = { viewModel.skipPrevParagraph() },
                                    onSetSpeed = { viewModel.setSpeechRate(it) },
                                    onToggleTanpura = { viewModel.toggleTanpuraDrone() }
                                )

                                AppTab.THEATER -> TheaterScreen(
                                    episode = activeEpisode,
                                    language = language,
                                    scenes = theaterScenes,
                                    storyboardState = storyboardState,
                                    sceneBitmaps = sceneBitmaps,
                                    imageGenState = theaterImageState,
                                    audioState = audioState,
                                    streamingPlayer = viewModel.streamingEngine.player,
                                    streamState = streamState,
                                    mediaManifest = activeMediaManifest,
                                    onOpenLanguagePicker = { viewModel.openLanguagePicker() },
                                    onOpenTracksSheet = { viewModel.openMediaTracksSheet() },
                                    onSelectEpisode = { viewModel.openEpisodeInTheater(it) },
                                    onGenerateStoryboard = { viewModel.generateAiStoryboard(activeEpisode) },
                                    onGenerateSceneImage = { scene, ratio, res ->
                                        viewModel.generateTheaterSceneImage(activeEpisode, scene, ratio, res)
                                    },
                                    onSpeakScene = { text -> viewModel.speakCustomText(text, activeEpisode.id) },
                                    onStopAudio = { viewModel.stopAudio() },
                                    onToggleTanpura = { viewModel.toggleTanpuraDrone() },
                                    onToggleStreamPlayPause = { viewModel.toggleMediaStreamPlayPause() },
                                    onSeekStream = { viewModel.seekMediaStream(it) },
                                    onRetryStream = { viewModel.playEpisodeVideoStream() },
                                    onSetStreamSubtitles = { viewModel.setStreamSubtitlesEnabled(it) }
                                )

                                AppTab.SCHOLAR -> ScholarScreen(
                                    language = language,
                                    messages = scholarMessages,
                                    streamingReply = scholarStreaming,
                                    scholarError = scholarError,
                                    isDeepThinking = isDeepThinking,
                                    studioImageState = studioImageState,
                                    visionState = visionState,
                                    onOpenLanguagePicker = { viewModel.openLanguagePicker() },
                                    onToggleDeepThinking = { viewModel.toggleDeepThinking() },
                                    onAskScholar = { viewModel.askScholar(it) },
                                    onGenerateArt = { prompt, ratio, res ->
                                        viewModel.generateStudioArt(prompt, ratio, res)
                                    },
                                    onAnalyzePhoto = { bmp, q -> viewModel.analyzeSacredPhoto(bmp, q) }
                                )
                            }
                        }
                    }
                }
            }
        }

            // Floating mini narration player pill anchored cleanly above navigation bar / reader bar
            val audioEpisode = audioState.currentEpisodeId?.let { RamayanCatalog.findEpisode(it) }
            if (selectedTab != AppTab.AUDIO) {
                FloatingMiniAudioBar(
                    episode = audioEpisode,
                    language = language,
                    audioState = audioState,
                    onExpand = { viewModel.openAudioSheet() },
                    onTogglePlayPause = { viewModel.togglePlayPauseAudio() },
                    onClose = { viewModel.stopAudio() },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(
                            horizontal = 14.dp,
                            vertical = if (isReaderOpen) 76.dp else 88.dp
                        )
                )
            }

            // Subtle global watermark layer rendered softly across the entire app
            RamayanWatermarkLayer(
                isDarkTheme = useDark,
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(bottom = if (isReaderOpen) 64.dp else 80.dp)
            )

            if (showAudioSheet) {
                AudioPlayerBottomSheet(
                    episode = audioEpisode ?: activeEpisode,
                    language = language,
                    audioState = audioState,
                    onTogglePlayPause = { viewModel.togglePlayPauseAudio() },
                    onSeekToParagraph = { viewModel.seekToParagraph(it) },
                    onSkipPrev = { viewModel.skipPrevParagraph() },
                    onSkipNext = { viewModel.skipNextParagraph() },
                    onStop = { viewModel.stopAudio() },
                    onSetSpeed = { viewModel.setSpeechRate(it) },
                    onToggleTanpura = { viewModel.toggleTanpuraDrone() },
                    onDismiss = { viewModel.closeAudioSheet() }
                )
            }

            if (showMediaTracksSheet) {
                MediaTrackSwitcherSheet(
                    episode = activeEpisode,
                    languages = languages,
                    activeLanguage = language,
                    manifest = activeMediaManifest,
                    streamState = streamState,
                    onSelectLanguage = { viewModel.selectLanguage(it) },
                    onSelectEmbeddedAudio = { viewModel.selectEmbeddedAudioTrack(it) },
                    onSelectEmbeddedSubtitle = { viewModel.selectEmbeddedSubtitleTrack(it) },
                    onDisableSubtitles = { viewModel.disableStreamSubtitles() },
                    onSaveTrack = { kind, code, url -> viewModel.saveEpisodeMediaTrack(kind, code, url) },
                    onRemoveTrack = { kind, code -> viewModel.removeEpisodeMediaTrack(kind, code) },
                    onPlayVideoStream = { viewModel.playEpisodeVideoStream() },
                    onPlayAudioStream = { viewModel.playEpisodeAudioStream() },
                    onUseStoryboardMode = {
                        viewModel.stopMediaStream()
                        viewModel.closeMediaTracksSheet()
                    },
                    onOpenAllLanguages = { viewModel.openLanguagePicker() },
                    onDismiss = { viewModel.closeMediaTracksSheet() }
                )
            }

            if (showLanguagePicker) {
                LanguagePickerSheet(
                    languages = languages,
                    languageCoverage = languageCoverage,
                    selectedCode = language.code,
                    onSelect = { viewModel.selectLanguage(it) },
                    onDismiss = { viewModel.closeLanguagePicker() }
                )
            }
        }
    }
}

private fun tabIcon(tab: AppTab, selected: Boolean): ImageVector = when (tab) {
    AppTab.EPICS -> if (selected) Icons.Rounded.AutoStories else Icons.Outlined.AutoStories
    AppTab.AUDIO -> if (selected) Icons.Rounded.Headphones else Icons.Outlined.Headphones
    AppTab.THEATER -> if (selected) Icons.Rounded.Movie else Icons.Outlined.Movie
    AppTab.SCHOLAR -> if (selected) Icons.Rounded.AutoAwesome else Icons.Outlined.AutoAwesome
}
