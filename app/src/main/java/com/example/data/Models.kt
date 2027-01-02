package com.example.data

import android.graphics.Bitmap
import androidx.annotation.DrawableRes
import com.example.R

enum class AppTab(val label: String) {
    EPICS("Epics"),
    AUDIO("Audio"),
    THEATER("Theater"),
    SCHOLAR("Scholar")
}

enum class EpisodeFilterMode(val label: String) {
    ALL("All"),
    BOOKMARKED("Bookmarked"),
    COMPLETED("Completed"),
    OFFLINE("Offline Saved"),
    STREAMABLE("With Streams")
}

data class IndianLanguage(
    val code: String,
    val englishName: String,
    val nativeName: String,
    val scriptName: String,
    val ttsLocaleTag: String,
    val greeting: String
)

enum class Kanda(
    val id: String,
    val number: Int,
    val sanskritName: String,
    val englishTitle: String,
    val subtitle: String,
    val episodeCount: Int,
    @DrawableRes val artworkRes: Int
) {
    BALA(
        id = "bala",
        number = 1,
        sanskritName = "बालकाण्ड",
        englishTitle = "Bala Kanda",
        subtitle = "The Book of Youth & Sacred Beginnings",
        episodeCount = 6,
        artworkRes = R.drawable.img_hero_ayodhya
    ),
    AYODHYA(
        id = "ayodhya",
        number = 2,
        sanskritName = "अयोध्याकाण्ड",
        englishTitle = "Ayodhya Kanda",
        subtitle = "The Book of Duty & The Fourteen-Year Vow",
        episodeCount = 6,
        artworkRes = R.drawable.img_hero_ayodhya
    ),
    ARANYA(
        id = "aranya",
        number = 3,
        sanskritName = "अरण्यकाण्ड",
        englishTitle = "Aranya Kanda",
        subtitle = "The Book of the Enchanted Forest",
        episodeCount = 6,
        artworkRes = R.drawable.img_kanda_forest
    ),
    KISHKINDHA(
        id = "kishkindha",
        number = 4,
        sanskritName = "किष्किन्धाकाण्ड",
        englishTitle = "Kishkindha Kanda",
        subtitle = "The Book of Alliance & Sacred Friendship",
        episodeCount = 6,
        artworkRes = R.drawable.img_kanda_forest
    ),
    SUNDARA(
        id = "sundara",
        number = 5,
        sanskritName = "सुन्दरकाण्ड",
        englishTitle = "Sundara Kanda",
        subtitle = "The Book of Beauty, Courage & Hanuman",
        episodeCount = 6,
        artworkRes = R.drawable.img_kanda_lanka
    ),
    YUDDHA(
        id = "yuddha",
        number = 6,
        sanskritName = "युद्धकाण्ड",
        englishTitle = "Yuddha Kanda",
        subtitle = "The Book of the Great War & Triumph of Dharma",
        episodeCount = 6,
        artworkRes = R.drawable.img_kanda_lanka
    ),
    UTTARA(
        id = "uttara",
        number = 7,
        sanskritName = "उत्तरकाण्ड",
        englishTitle = "Uttara Kanda",
        subtitle = "The Book of Legacy & Eternal Return",
        episodeCount = 6,
        artworkRes = R.drawable.img_kanda_coronation
    )
}

data class Episode(
    val id: String,
    val number: Int,
    val kanda: Kanda,
    val title: String,
    val sanskritTitle: String,
    val summary: String,
    val openingShloka: String,
    val shlokaMeaning: String,
    val keyCharacters: List<String>,
    val dharmaLesson: String,
    val estimatedMinutes: Int,
    val visualPrompt: String,
    @DrawableRes val artworkRes: Int,
    val defaultScenes: List<SceneCue>
)

data class SceneCue(
    val sceneNumber: Int,
    val heading: String,
    val narration: String,
    val cameraDirection: String,
    val visualPrompt: String,
    val durationSeconds: Int = 10
)

data class GeneratedEpisodeRecord(
    val episodeId: String,
    val languageCode: String,
    val fullText: String,
    val updatedAtMillis: Long,
    val modelUsed: String = "gemini-4-hydrogen"
)

data class LocalizedEpisodeMetadata(
    val localizedTitle: String,
    val localizedSummary: String,
    val dharmaReflection: String
)

data class EpisodeProgress(
    val episodeId: String,
    val isBookmarked: Boolean = false,
    val isCompleted: Boolean = false,
    val lastReadAtMillis: Long = 0L
)

data class ScholarMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val isDeepThought: Boolean = false,
    val timestampMillis: Long = System.currentTimeMillis()
)

enum class ArtAspectRatio(val label: String, val ratioValue: Float) {
    LANDSCAPE_16_9("16:9", 16f / 9f),
    LANDSCAPE_4_3("4:3", 4f / 3f),
    SQUARE_1_1("1:1", 1f),
    PORTRAIT_3_4("3:4", 3f / 4f),
    PORTRAIT_9_16("9:16", 9f / 16f)
}

enum class ArtResolution(val label: String) {
    SIZE_1K("1K"),
    SIZE_2K("2K"),
    SIZE_4K("4K")
}

sealed interface TextStreamState {
    data object Idle : TextStreamState
    data object Loading : TextStreamState
    data class Streaming(val text: String) : TextStreamState
    data class Success(val text: String, val fromCache: Boolean = false) : TextStreamState
    data class Error(val message: String) : TextStreamState
}

sealed interface ImageGenState {
    data object Idle : ImageGenState
    data object Loading : ImageGenState
    data class Success(val bitmap: Bitmap, val caption: String = "") : ImageGenState
    data class Error(val message: String) : ImageGenState
}

sealed interface AnalysisState {
    data object Idle : AnalysisState
    data object Loading : AnalysisState
    data class Success(val text: String) : AnalysisState
    data class Error(val message: String) : AnalysisState
}

sealed interface StoryboardGenState {
    data object Idle : StoryboardGenState
    data object Loading : StoryboardGenState
    data class Success(val scenes: List<SceneCue>) : StoryboardGenState
    data class Error(val message: String) : StoryboardGenState
}

data class AudioPlaybackState(
    val isPlaying: Boolean = false,
    val isPaused: Boolean = false,
    val currentEpisodeId: String? = null,
    val currentParagraphIndex: Int = 0,
    val totalParagraphs: Int = 0,
    val currentParagraphText: String = "",
    val speechRate: Float = 1.0f,
    val activeLocaleTag: String = "en-IN",
    val ttsReady: Boolean = false,
    val ttsStatusMessage: String = "",
    val isTanpuraOn: Boolean = false
)
