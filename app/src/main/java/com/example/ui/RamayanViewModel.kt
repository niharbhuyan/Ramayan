package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.NarrationEngine
import com.example.data.db.EpisodeLocalizationEntity
import com.example.localization.IndicRamayanContent
import com.example.localization.RamayanTranslationEngine
import com.example.localization.TranslationProgress
import com.example.media.EmbeddedTrackOption
import com.example.media.EpisodeMediaManifest
import com.example.media.MediaStreamState
import com.example.media.MediaTrackKind
import com.example.media.MediaTrackRecord
import com.example.media.RamayanStreamingEngine
import com.example.media.StreamContentMode
import com.example.media.StreamUrlValidator
import com.example.data.AnalysisState
import com.example.data.AppTab
import com.example.data.ArtAspectRatio
import com.example.data.ArtResolution
import com.example.data.AudioPlaybackState
import com.example.data.Episode
import com.example.data.EpisodeFilterMode
import com.example.data.EpisodeProgress
import com.example.data.ImageGenState
import com.example.data.IndianLanguage
import com.example.data.Kanda
import com.example.data.PreferencesRepository
import com.example.data.RamayanAiRepository
import com.example.data.RamayanCatalog
import com.example.data.RamayanContentRepository
import com.example.data.SceneCue
import com.example.data.ScholarMessage
import com.example.data.StoryboardGenState
import com.example.data.TextStreamState
import com.example.data.UserPreferences
import com.example.data.db.RamayanDatabase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "RamayanViewModel"

@OptIn(ExperimentalCoroutinesApi::class)
class RamayanViewModel(
    application: Application,
    private val contentRepo: RamayanContentRepository
) : AndroidViewModel(application) {

    private val prefsRepo = PreferencesRepository(application)
    private val aiRepo = RamayanAiRepository()
    private val translationEngine = RamayanTranslationEngine(contentRepo, aiRepo)
    private val narrationEngine = NarrationEngine(application)
    val streamingEngine = RamayanStreamingEngine(application)

    private val _selectedTab = MutableStateFlow(AppTab.EPICS)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _selectedKanda = MutableStateFlow<Kanda?>(null)
    val selectedKanda: StateFlow<Kanda?> = _selectedKanda.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _episodeFilterMode = MutableStateFlow(EpisodeFilterMode.ALL)
    val episodeFilterMode: StateFlow<EpisodeFilterMode> = _episodeFilterMode.asStateFlow()

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferences())

    val audioState: StateFlow<AudioPlaybackState> = narrationEngine.state
    val streamState: StateFlow<MediaStreamState> = streamingEngine.state

    // Reactive Room-backed catalog streams
    val languages: StateFlow<List<IndianLanguage>> = contentRepo.observeLanguages()
        .map { if (it.isEmpty()) RamayanCatalog.languages else it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RamayanCatalog.languages)

    val kandas: StateFlow<List<Kanda>> = contentRepo.observeKandas()
        .map { if (it.isEmpty()) Kanda.entries else it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Kanda.entries)

    val filteredEpisodes: StateFlow<List<Episode>> = combine(_selectedKanda, _searchQuery) { kanda, query ->
        kanda to query
    }.flatMapLatest { (kanda, query) ->
        contentRepo.observeEpisodes(kanda, query)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RamayanCatalog.episodes)

    val cachedEpisodeIds: StateFlow<Set<String>> = preferences
        .map { it.languageCode }
        .flatMapLatest { code -> contentRepo.observeLocalizedEpisodeIds(code) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val languageCoverage: StateFlow<Map<String, Int>> = contentRepo.observeLanguageCoverage()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val totalCachedCount: StateFlow<Int> = contentRepo.observeTotalLocalizedCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val progressMap: StateFlow<Map<String, EpisodeProgress>> = contentRepo.observeProgressMap()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val mediaTrackCounts: StateFlow<Map<String, Int>> = contentRepo.observeMediaTrackCounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val managedEpisodes: StateFlow<List<Episode>> = combine(
        filteredEpisodes,
        _episodeFilterMode,
        progressMap,
        cachedEpisodeIds,
        mediaTrackCounts
    ) { episodes, mode, progress, cached, trackCounts ->
        when (mode) {
            EpisodeFilterMode.ALL -> episodes
            EpisodeFilterMode.BOOKMARKED -> episodes.filter { progress[it.id]?.isBookmarked == true }
            EpisodeFilterMode.COMPLETED -> episodes.filter { progress[it.id]?.isCompleted == true }
            EpisodeFilterMode.OFFLINE -> episodes.filter { cached.contains(it.id) }
            EpisodeFilterMode.STREAMABLE -> episodes.filter { (trackCounts[it.id] ?: 0) > 0 }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RamayanCatalog.episodes)

    private val _activeEpisodeId = MutableStateFlow("ep_01")
    val activeEpisodeId: StateFlow<String> = _activeEpisodeId.asStateFlow()

    private val _isReaderOpen = MutableStateFlow(false)
    val isReaderOpen: StateFlow<Boolean> = _isReaderOpen.asStateFlow()

    private val _showLanguagePicker = MutableStateFlow(false)
    val showLanguagePicker: StateFlow<Boolean> = _showLanguagePicker.asStateFlow()

    private val _showAudioSheet = MutableStateFlow(false)
    val showAudioSheet: StateFlow<Boolean> = _showAudioSheet.asStateFlow()

    private val _showMediaTracksSheet = MutableStateFlow(false)
    val showMediaTracksSheet: StateFlow<Boolean> = _showMediaTracksSheet.asStateFlow()

    val activeMediaManifest: StateFlow<EpisodeMediaManifest> = _activeEpisodeId
        .flatMapLatest { epId ->
            contentRepo.observeMediaTracks(epId).map { rows ->
                EpisodeMediaManifest.fromEntities(epId, rows)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EpisodeMediaManifest("ep_01"))

    val activeEpisodeTranslatedLanguages: StateFlow<Set<String>> = _activeEpisodeId
        .flatMapLatest { epId -> contentRepo.observeTranslatedLanguagesForEpisode(epId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val activeEpisodeLocalization: StateFlow<EpisodeLocalizationEntity?> = combine(
        _activeEpisodeId,
        preferences.map { it.languageCode }
    ) { epId, langCode -> epId to langCode }
        .flatMapLatest { (epId, langCode) -> contentRepo.observeLocalization(epId, langCode) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _readerState = MutableStateFlow<TextStreamState>(TextStreamState.Idle)
    val readerState: StateFlow<TextStreamState> = _readerState.asStateFlow()

    private val _activeModelUsed = MutableStateFlow("")
    val activeModelUsed: StateFlow<String> = _activeModelUsed.asStateFlow()

    private val _translationSourceNote = MutableStateFlow<String?>(null)
    val translationSourceNote: StateFlow<String?> = _translationSourceNote.asStateFlow()

    // Theater & Storyboard state
    private val _theaterScenes = MutableStateFlow<List<SceneCue>>(RamayanCatalog.episodes.first().defaultScenes)
    val theaterScenes: StateFlow<List<SceneCue>> = _theaterScenes.asStateFlow()

    private val _storyboardState = MutableStateFlow<StoryboardGenState>(StoryboardGenState.Idle)
    val storyboardState: StateFlow<StoryboardGenState> = _storyboardState.asStateFlow()

    private val _sceneBitmaps = MutableStateFlow<Map<String, Bitmap>>(emptyMap())
    val sceneBitmaps: StateFlow<Map<String, Bitmap>> = _sceneBitmaps.asStateFlow()

    private val _theaterImageState = MutableStateFlow<ImageGenState>(ImageGenState.Idle)
    val theaterImageState: StateFlow<ImageGenState> = _theaterImageState.asStateFlow()

    // Scholar Chat state
    private val _scholarMessages = MutableStateFlow(
        listOf(
            ScholarMessage(
                id = "welcome",
                isUser = false,
                text = "Namaste! Ask me anything about Valmiki's Ramayan, Tulsidas's Ramcharitmanas, characters, shlokas, dharma insights, or regional retellings in any of the 22 Indian languages or English."
            )
        )
    )
    val scholarMessages: StateFlow<List<ScholarMessage>> = _scholarMessages.asStateFlow()

    private val _scholarStreamingText = MutableStateFlow<String?>(null)
    val scholarStreamingText: StateFlow<String?> = _scholarStreamingText.asStateFlow()

    private val _scholarError = MutableStateFlow<String?>(null)
    val scholarError: StateFlow<String?> = _scholarError.asStateFlow()

    private val _isDeepThinking = MutableStateFlow(false)
    val isDeepThinking: StateFlow<Boolean> = _isDeepThinking.asStateFlow()

    // Studio Art & Vision state
    private val _studioImageState = MutableStateFlow<ImageGenState>(ImageGenState.Idle)
    val studioImageState: StateFlow<ImageGenState> = _studioImageState.asStateFlow()

    private val _visionAnalysisState = MutableStateFlow<AnalysisState>(AnalysisState.Idle)
    val visionAnalysisState: StateFlow<AnalysisState> = _visionAnalysisState.asStateFlow()

    private var episodeStreamJob: Job? = null
    private var scholarJob: Job? = null

    init {
        viewModelScope.launch {
            try {
                contentRepo.ensureSeeded()
            } catch (e: Exception) {
                Log.e(TAG, "Failed to seed local Ramayan Room database", e)
            }
        }
    }

    val currentLanguage: IndianLanguage
        get() = languages.value.firstOrNull { it.code == preferences.value.languageCode }
            ?: RamayanCatalog.findLanguage(preferences.value.languageCode)

    val currentEpisode: Episode
        get() = RamayanCatalog.findEpisode(_activeEpisodeId.value)

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
        if (tab == AppTab.THEATER) {
            loadScenesForCurrentEpisode()
        }
    }

    fun selectKanda(kanda: Kanda?) {
        _selectedKanda.value = kanda
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectEpisodeFilterMode(mode: EpisodeFilterMode) {
        _episodeFilterMode.value = mode
    }

    fun cycleSpeechRate() {
        val speeds = listOf(0.8f, 1.0f, 1.2f, 1.4f)
        val current = narrationEngine.state.value.speechRate
        val nextIdx = (speeds.indexOfFirst { kotlin.math.abs(it - current) < 0.05f } + 1) % speeds.size
        setSpeechRate(speeds[nextIdx])
    }

    fun openLanguagePicker() {
        _showLanguagePicker.value = true
    }

    fun closeLanguagePicker() {
        _showLanguagePicker.value = false
    }

    fun toggleAutoTranslateOnSwitch() {
        val next = !preferences.value.autoTranslateOnSwitch
        viewModelScope.launch {
            prefsRepo.setAutoTranslateOnSwitch(next)
        }
    }

    fun selectLanguage(language: IndianLanguage) {
        _showLanguagePicker.value = false
        val previousLanguage = currentLanguage
        val activeDisplayText = when (val st = _readerState.value) {
            is TextStreamState.Success -> st.text
            is TextStreamState.Streaming -> st.text
            else -> null
        }

        viewModelScope.launch {
            prefsRepo.setLanguage(language.code)
            // Update active ExoPlayer stream audio/subtitle tracks seamlessly
            val st = streamingEngine.state.value
            if (st.mode == StreamContentMode.VIDEO && st.episodeId == currentEpisode.id) {
                val manifest = activeMediaManifest.value
                val hasSidecarForNewLang = manifest.audioTracks.containsKey(language.code)
                if (hasSidecarForNewLang || st.usingSidecarVoiceover) {
                    streamingEngine.playEpisodeVideo(
                        manifest = manifest,
                        preferredLanguageCode = language.code,
                        subtitlesEnabled = st.activeSubtitleLanguageCode != null,
                        resumePositionMs = st.positionMs,
                        autoPlay = st.isPlaying
                    )
                } else {
                    streamingEngine.applyLanguagePreferences(
                        audioLangCode = language.code,
                        subtitleLangCode = if (st.activeSubtitleLanguageCode != null) language.code else null
                    )
                }
            } else if (st.mode == StreamContentMode.AUDIO_ONLY && st.episodeId == currentEpisode.id) {
                val nextTrack = activeMediaManifest.value.audioTracks[language.code]
                if (nextTrack != null) {
                    streamingEngine.playEpisodeVoiceoverAudio(currentEpisode.id, nextTrack, autoPlay = st.isPlaying)
                }
            }
            if (_isReaderOpen.value) {
                val cachedTarget = contentRepo.getLocalization(currentEpisode.id, language.code)
                if (cachedTarget != null && cachedTarget.fullText.isNotBlank()) {
                    _activeModelUsed.value = cachedTarget.modelUsed
                    _translationSourceNote.value = null
                    _readerState.value = TextStreamState.Success(cachedTarget.fullText, fromCache = true)
                } else if (preferences.value.autoTranslateOnSwitch &&
                    previousLanguage.code != language.code &&
                    (!activeDisplayText.isNullOrBlank() || contentRepo.getAnyLocalizationForEpisode(currentEpisode.id) != null)
                ) {
                    translateEpisodeToLanguage(
                        episode = currentEpisode,
                        targetLanguage = language,
                        sourceLanguageOverride = previousLanguage,
                        sourceTextOverride = activeDisplayText,
                        forceRetranslate = false
                    )
                } else {
                    _activeModelUsed.value = ""
                    _translationSourceNote.value = null
                    _readerState.value = TextStreamState.Idle
                }
            }
            if (_selectedTab.value == AppTab.THEATER) {
                _theaterScenes.value = contentRepo.getScenesForEpisode(currentEpisode, language.code)
            }
        }
    }

    fun toggleDarkMode(currentDark: Boolean) {
        viewModelScope.launch {
            prefsRepo.setDarkMode(!currentDark)
        }
    }

    fun adjustFontScale(delta: Float) {
        viewModelScope.launch {
            prefsRepo.setFontScale(preferences.value.readerFontScale + delta)
        }
    }

    fun openEpisode(episode: Episode, autoOpenReader: Boolean = true) {
        _activeEpisodeId.value = episode.id
        _storyboardState.value = StoryboardGenState.Idle
        _theaterImageState.value = ImageGenState.Idle
        if (autoOpenReader) {
            _isReaderOpen.value = true
        }
        viewModelScope.launch {
            prefsRepo.setLastEpisodeId(episode.id)
            contentRepo.recordRead(episode.id)
            _theaterScenes.value = contentRepo.getScenesForEpisode(episode, currentLanguage.code)
            loadEpisodeContent(episode, currentLanguage, forceRegenerate = false)
        }
    }

    fun closeReader() {
        _isReaderOpen.value = false
    }

    fun openEpisodeInTheater(episode: Episode) {
        _activeEpisodeId.value = episode.id
        _storyboardState.value = StoryboardGenState.Idle
        _theaterImageState.value = ImageGenState.Idle
        _isReaderOpen.value = false
        _selectedTab.value = AppTab.THEATER
        streamingEngine.stop()
        loadScenesForCurrentEpisode(episode)
    }

    fun openEpisodeInAudio(episode: Episode) {
        _activeEpisodeId.value = episode.id
        _isReaderOpen.value = false
        _selectedTab.value = AppTab.AUDIO
        playEpisodeAudio(episode)
    }

    fun toggleBookmark(episodeId: String) {
        viewModelScope.launch {
            contentRepo.toggleBookmark(episodeId)
        }
    }

    fun toggleCompleted(episodeId: String) {
        viewModelScope.launch {
            contentRepo.toggleCompleted(episodeId)
        }
    }

    fun loadEpisodeContent(
        episode: Episode = currentEpisode,
        language: IndianLanguage = currentLanguage,
        forceRegenerate: Boolean = false
    ) {
        episodeStreamJob?.cancel()
        viewModelScope.launch {
            if (!forceRegenerate) {
                val cached = contentRepo.getLocalization(episode.id, language.code)
                if (cached != null && cached.fullText.isNotBlank()) {
                    _activeModelUsed.value = cached.modelUsed
                    _translationSourceNote.value = null
                    _readerState.value = TextStreamState.Success(cached.fullText, fromCache = true)
                    return@launch
                }
            }
            if (forceRegenerate) {
                translateEpisodeToLanguage(episode, language, forceRetranslate = true)
            } else {
                _activeModelUsed.value = ""
                _translationSourceNote.value = null
                _readerState.value = TextStreamState.Idle
            }
        }
    }

    fun generateFullEpisode(
        episode: Episode = currentEpisode,
        language: IndianLanguage = currentLanguage
    ) {
        val currentText = when (val st = _readerState.value) {
            is TextStreamState.Success -> st.text
            else -> null
        }
        translateEpisodeToLanguage(
            episode = episode,
            targetLanguage = language,
            sourceTextOverride = currentText,
            forceRetranslate = true
        )
    }

    fun translateEpisodeToLanguage(
        episode: Episode = currentEpisode,
        targetLanguage: IndianLanguage = currentLanguage,
        sourceLanguageOverride: IndianLanguage? = null,
        sourceTextOverride: String? = null,
        forceRetranslate: Boolean = false
    ) {
        episodeStreamJob?.cancel()
        episodeStreamJob = viewModelScope.launch {
            _translationSourceNote.value = null
            _readerState.value = TextStreamState.Loading
            try {
                translationEngine.resolveOrTranslateEpisode(
                    episode = episode,
                    targetLanguage = targetLanguage,
                    activeLanguage = sourceLanguageOverride,
                    activeTextOverride = sourceTextOverride,
                    forceRetranslate = forceRetranslate
                ).collect { progress ->
                    when (progress) {
                        is TranslationProgress.FromCache -> {
                            _activeModelUsed.value = progress.localization.modelUsed
                            _translationSourceNote.value = null
                            _readerState.value = TextStreamState.Success(progress.localization.fullText, fromCache = true)
                        }
                        is TranslationProgress.Streaming -> {
                            _activeModelUsed.value = progress.modelUsed
                            _translationSourceNote.value = progress.sourceLanguage?.let {
                                "Translated from ${it.nativeName}"
                            }
                            _readerState.value = TextStreamState.Streaming(progress.partialText)
                        }
                        is TranslationProgress.Completed -> {
                            _activeModelUsed.value = progress.localization.modelUsed
                            _translationSourceNote.value = progress.sourceLanguage?.let {
                                "Translated from ${it.nativeName}"
                            }
                            _readerState.value = TextStreamState.Success(progress.localization.fullText, fromCache = false)
                        }
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Episode translation timed out", e)
                _readerState.value = TextStreamState.Error("Translation timed out. Tap Retry to continue.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Episode translation failed", e)
                _readerState.value = TextStreamState.Error(
                    e.localizedMessage ?: "Unable to translate episode right now. Check connection and try again."
                )
            }
        }
    }

    // Audio controls (prefers remote language voiceover stream if attached in Room, else live TTS)
    fun playEpisodeAudio(episode: Episode = currentEpisode) {
        viewModelScope.launch {
            val lang = currentLanguage
            val tracks = contentRepo.getMediaTracksOnce(episode.id)
            val manifest = EpisodeMediaManifest.fromEntities(episode.id, tracks)
            val voiceoverTrack = manifest.audioForLanguage(lang.code)
            if (voiceoverTrack != null && StreamUrlValidator.isValidHttpsUrl(voiceoverTrack.streamUrl)) {
                narrationEngine.stop()
                streamingEngine.playEpisodeVoiceoverAudio(episode.id, voiceoverTrack, autoPlay = true)
                return@launch
            }

            streamingEngine.stop()
            val cached = contentRepo.getLocalization(episode.id, lang.code)
            val textToSpeak = when {
                cached != null && cached.fullText.isNotBlank() -> cached.fullText
                _readerState.value is TextStreamState.Success && _activeEpisodeId.value == episode.id ->
                    (_readerState.value as TextStreamState.Success).text
                lang.code != "en" -> {
                    val localized = IndicRamayanContent.excerpt(lang.code, episode.kanda)
                    buildString {
                        append(localized.kandaIntro).append(". ")
                        append(episode.openingShloka).append(". ")
                        append(localized.invocation).append(". ")
                        append(localized.narrativePreview).append(". ")
                        append(localized.dharmaLine)
                    }
                }
                else -> buildString {
                    append(episode.title).append(". ")
                    append(episode.openingShloka).append(". ")
                    append(episode.shlokaMeaning).append(". ")
                    append(episode.summary).append(" ")
                    append("Dharma reflection: ").append(episode.dharmaLesson)
                }
            }
            narrationEngine.startEpisodeNarration(
                episodeId = episode.id,
                rawText = textToSpeak,
                localeTag = lang.ttsLocaleTag,
                rate = preferences.value.speechRate
            )
        }
    }

    fun speakCustomText(text: String, episodeId: String = _activeEpisodeId.value) {
        narrationEngine.startEpisodeNarration(
            episodeId = episodeId,
            rawText = text,
            localeTag = currentLanguage.ttsLocaleTag,
            rate = preferences.value.speechRate
        )
    }

    fun togglePlayPauseAudio() {
        val current = narrationEngine.state.value
        when {
            current.isPlaying -> narrationEngine.pause()
            current.isPaused -> narrationEngine.resume()
            else -> playEpisodeAudio(currentEpisode)
        }
    }

    fun openAudioSheet() {
        _showAudioSheet.value = true
    }

    fun closeAudioSheet() {
        _showAudioSheet.value = false
    }

    fun stopAudio() {
        narrationEngine.stop()
        if (streamingEngine.state.value.mode == StreamContentMode.AUDIO_ONLY) {
            streamingEngine.stop()
        }
        _showAudioSheet.value = false
    }
    fun skipNextParagraph() = narrationEngine.skipNext()
    fun skipPrevParagraph() = narrationEngine.skipPrevious()
    fun seekToParagraph(index: Int) = narrationEngine.seekToParagraph(index)
    fun toggleTanpuraDrone() = narrationEngine.toggleTanpuraDrone()

    fun setSpeechRate(rate: Float) {
        narrationEngine.setSpeechRate(rate)
        streamingEngine.setPlaybackSpeed(rate)
        viewModelScope.launch { prefsRepo.setSpeechRate(rate) }
    }

    // Multi-track media streaming controls
    fun openMediaTracksSheet() {
        _showMediaTracksSheet.value = true
    }

    fun closeMediaTracksSheet() {
        _showMediaTracksSheet.value = false
    }

    fun saveEpisodeMediaTrack(kind: MediaTrackKind, languageCode: String, rawUrl: String) {
        val url = rawUrl.trim()
        if (!StreamUrlValidator.isValidHttpsUrl(url)) return
        val episodeId = currentEpisode.id
        val mime = StreamUrlValidator.inferMimeType(url, kind)
        val label = if (kind == MediaTrackKind.VIDEO) {
            "Episode Video"
        } else {
            RamayanCatalog.findLanguage(languageCode).nativeName
        }
        viewModelScope.launch {
            contentRepo.saveMediaTrack(
                MediaTrackRecord(
                    episodeId = episodeId,
                    languageCode = languageCode,
                    kind = kind,
                    streamUrl = url,
                    mimeType = mime,
                    label = label,
                    isDefault = languageCode == "hi" || languageCode == "en"
                ).toEntity()
            )
        }
    }

    fun removeEpisodeMediaTrack(kind: MediaTrackKind, languageCode: String) {
        val episodeId = currentEpisode.id
        viewModelScope.launch {
            contentRepo.removeMediaTrack(episodeId, languageCode, kind.storageKey)
            if (kind == MediaTrackKind.VIDEO && streamingEngine.state.value.mode == StreamContentMode.VIDEO) {
                streamingEngine.stop()
            }
        }
    }

    fun playEpisodeVideoStream(subtitlesEnabled: Boolean = true) {
        viewModelScope.launch {
            val episode = currentEpisode
            val lang = currentLanguage
            val tracks = contentRepo.getMediaTracksOnce(episode.id)
            val manifest = EpisodeMediaManifest.fromEntities(episode.id, tracks)
            if (!manifest.hasRemoteVideo) return@launch
            narrationEngine.stop()
            streamingEngine.playEpisodeVideo(
                manifest = manifest,
                preferredLanguageCode = lang.code,
                subtitlesEnabled = subtitlesEnabled,
                autoPlay = true
            )
            _showMediaTracksSheet.value = false
        }
    }

    fun playEpisodeAudioStream() {
        viewModelScope.launch {
            val episode = currentEpisode
            val lang = currentLanguage
            val tracks = contentRepo.getMediaTracksOnce(episode.id)
            val manifest = EpisodeMediaManifest.fromEntities(episode.id, tracks)
            val audioTrack = manifest.audioForLanguage(lang.code) ?: return@launch
            narrationEngine.stop()
            streamingEngine.playEpisodeVoiceoverAudio(episode.id, audioTrack, autoPlay = true)
            _showMediaTracksSheet.value = false
        }
    }

    fun stopMediaStream() = streamingEngine.stop()
    fun toggleMediaStreamPlayPause() = streamingEngine.togglePlayPause()
    fun seekMediaStream(positionMs: Long) = streamingEngine.seekTo(positionMs)
    fun selectEmbeddedAudioTrack(opt: EmbeddedTrackOption) = streamingEngine.selectEmbeddedTrack(opt, isAudio = true)
    fun selectEmbeddedSubtitleTrack(opt: EmbeddedTrackOption) = streamingEngine.selectEmbeddedTrack(opt, isAudio = false)
    fun disableStreamSubtitles() = streamingEngine.disableSubtitles()
    fun setStreamSubtitlesEnabled(enabled: Boolean) {
        if (enabled) {
            streamingEngine.applyLanguagePreferences(currentLanguage.code, currentLanguage.code)
        } else {
            streamingEngine.disableSubtitles()
        }
    }

    // Theater & Storyboard generation (persisted in Room!)
    private fun loadScenesForCurrentEpisode(episode: Episode = currentEpisode) {
        viewModelScope.launch {
            _theaterScenes.value = contentRepo.getScenesForEpisode(episode, currentLanguage.code)
        }
    }

    fun generateAiStoryboard(episode: Episode = currentEpisode) {
        viewModelScope.launch {
            _storyboardState.value = StoryboardGenState.Loading
            try {
                val lang = currentLanguage
                val scenes = aiRepo.generateStoryboardScenes(episode, lang)
                contentRepo.saveScenes(episode.id, lang.code, scenes)
                _theaterScenes.value = scenes
                _storyboardState.value = StoryboardGenState.Success(scenes)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Storyboard generation timed out", e)
                _storyboardState.value = StoryboardGenState.Error("Storyboard generation timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Storyboard generation failed", e)
                _storyboardState.value = StoryboardGenState.Error(
                    e.localizedMessage ?: "Could not generate storyboard scenes."
                )
            }
        }
    }

    fun generateTheaterSceneImage(
        episode: Episode,
        scene: SceneCue,
        aspectRatio: ArtAspectRatio = ArtAspectRatio.LANDSCAPE_16_9,
        resolution: ArtResolution = ArtResolution.SIZE_4K
    ) {
        viewModelScope.launch {
            _theaterImageState.value = ImageGenState.Loading
            try {
                val bmp = aiRepo.generateIllustration(
                    prompt = scene.visualPrompt,
                    aspectRatio = aspectRatio,
                    resolution = resolution
                )
                val key = "${episode.id}_s${scene.sceneNumber}"
                _sceneBitmaps.update { it + (key to bmp) }
                _theaterImageState.value = ImageGenState.Success(bmp, scene.heading)
            } catch (e: TimeoutCancellationException) {
                _theaterImageState.value = ImageGenState.Error("Image synthesis timed out after 60 seconds.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Theater image generation failed", e)
                _theaterImageState.value = ImageGenState.Error(
                    e.localizedMessage ?: "Failed to generate scene artwork. Ensure billing/quota is enabled."
                )
            }
        }
    }

    // Scholar Q&A
    fun toggleDeepThinking() {
        _isDeepThinking.update { !it }
    }

    fun askScholar(question: String) {
        val trimmed = question.trim()
        if (trimmed.isEmpty()) return
        scholarJob?.cancel()

        val userMsg = ScholarMessage(id = UUID.randomUUID().toString(), isUser = true, text = trimmed)
        val priorHistory = _scholarMessages.value
        val deep = _isDeepThinking.value
        _scholarMessages.update { it + userMsg }
        _scholarError.value = null
        _scholarStreamingText.value = ""

        scholarJob = viewModelScope.launch {
            try {
                var finalReply = ""
                aiRepo.streamScholarReply(
                    history = priorHistory,
                    userQuestion = trimmed,
                    language = currentLanguage,
                    deepThinking = deep
                ).collect { accumulated ->
                    finalReply = accumulated
                    _scholarStreamingText.value = accumulated
                }
                if (finalReply.isNotBlank()) {
                    _scholarMessages.update {
                        it + ScholarMessage(
                            id = UUID.randomUUID().toString(),
                            isUser = false,
                            text = finalReply,
                            isDeepThought = deep
                        )
                    }
                } else {
                    _scholarError.value = "Scholar returned an empty response."
                }
                _scholarStreamingText.value = null
            } catch (e: TimeoutCancellationException) {
                _scholarStreamingText.value = null
                _scholarError.value = "Response timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Scholar chat failed", e)
                _scholarStreamingText.value = null
                _scholarError.value = e.localizedMessage ?: "Failed to reach the scholar."
            }
        }
    }

    // Studio Art Generator
    fun generateStudioArt(
        prompt: String,
        aspectRatio: ArtAspectRatio,
        resolution: ArtResolution
    ) {
        if (prompt.isBlank()) return
        viewModelScope.launch {
            _studioImageState.value = ImageGenState.Loading
            try {
                val bmp = aiRepo.generateIllustration(prompt, aspectRatio, resolution)
                _studioImageState.value = ImageGenState.Success(bmp, prompt)
            } catch (e: TimeoutCancellationException) {
                _studioImageState.value = ImageGenState.Error("Image generation timed out after 60 seconds.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Studio image generation failed", e)
                _studioImageState.value = ImageGenState.Error(
                    e.localizedMessage ?: "Image generation failed. Verify quota or billing plan."
                )
            }
        }
    }

    // Multimodal Vision Analysis
    fun analyzeSacredPhoto(bitmap: Bitmap, question: String) {
        viewModelScope.launch {
            _visionAnalysisState.value = AnalysisState.Loading
            try {
                val answer = aiRepo.analyzeSacredImage(bitmap, question, currentLanguage)
                _visionAnalysisState.value = AnalysisState.Success(answer)
            } catch (e: TimeoutCancellationException) {
                _visionAnalysisState.value = AnalysisState.Error("Analysis timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image analysis failed", e)
                _visionAnalysisState.value = AnalysisState.Error(
                    e.localizedMessage ?: "Could not analyze this image."
                )
            }
        }
    }

    fun clearVisionAnalysis() {
        _visionAnalysisState.value = AnalysisState.Idle
    }

    override fun onCleared() {
        narrationEngine.release()
        streamingEngine.release()
        super.onCleared()
    }

    class Factory(
        private val application: Application,
        private val repository: RamayanContentRepository =
            RamayanContentRepository(RamayanDatabase.getInstance(application))
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(RamayanViewModel::class.java)) {
                return RamayanViewModel(application, repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
