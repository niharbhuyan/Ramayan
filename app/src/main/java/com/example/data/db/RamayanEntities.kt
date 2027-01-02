package com.example.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Stores all 22 Eighth Schedule Indian languages plus English.
 */
@Entity(tableName = "indian_languages")
data class IndianLanguageEntity(
    @PrimaryKey
    val code: String,
    val englishName: String,
    val nativeName: String,
    val scriptName: String,
    val ttsLocaleTag: String,
    val greeting: String,
    val displayOrder: Int
)

/**
 * Stores the 7 traditional Kandas (books) of the Ramayan.
 */
@Entity(tableName = "kandas")
data class KandaEntity(
    @PrimaryKey
    val id: String,
    val number: Int,
    val sanskritName: String,
    val englishTitle: String,
    val subtitle: String,
    val episodeCount: Int
)

/**
 * Stores core episode metadata linked to its parent Kanda.
 */
@Entity(
    tableName = "episodes",
    foreignKeys = [
        ForeignKey(
            entity = KandaEntity::class,
            parentColumns = ["id"],
            childColumns = ["kandaId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["kandaId"]), Index(value = ["number"], unique = true)]
)
data class EpisodeEntity(
    @PrimaryKey
    val id: String,
    val number: Int,
    val kandaId: String,
    val title: String,
    val sanskritTitle: String,
    val summary: String,
    val openingShloka: String,
    val shlokaMeaning: String,
    val charactersCsv: String,
    val dharmaLesson: String,
    val estimatedMinutes: Int,
    val visualPrompt: String
)

/**
 * Stores localized episode text (full story, title, summary, reflection) per Indian language.
 */
@Entity(
    tableName = "episode_localizations",
    primaryKeys = ["episodeId", "languageCode"],
    foreignKeys = [
        ForeignKey(
            entity = EpisodeEntity::class,
            parentColumns = ["id"],
            childColumns = ["episodeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["languageCode"]), Index(value = ["episodeId"])]
)
data class EpisodeLocalizationEntity(
    val episodeId: String,
    val languageCode: String,
    val localizedTitle: String,
    val localizedSummary: String,
    val fullText: String,
    val dharmaReflection: String,
    val modelUsed: String,
    val updatedAtMillis: Long
)

/**
 * Stores episode-wise animated video storyboard scenes per language.
 */
@Entity(
    tableName = "episode_scenes",
    primaryKeys = ["episodeId", "languageCode", "sceneNumber"],
    foreignKeys = [
        ForeignKey(
            entity = EpisodeEntity::class,
            parentColumns = ["id"],
            childColumns = ["episodeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["episodeId", "languageCode"])]
)
data class EpisodeSceneEntity(
    val episodeId: String,
    val languageCode: String,
    val sceneNumber: Int,
    val heading: String,
    val narration: String,
    val cameraDirection: String,
    val visualPrompt: String,
    val durationSeconds: Int
)

/**
 * Tracks per-episode bookmarks, completion status, and last-read timestamp.
 */
@Entity(tableName = "episode_progress")
data class EpisodeProgressEntity(
    @PrimaryKey
    val episodeId: String,
    val isBookmarked: Boolean,
    val isCompleted: Boolean,
    val lastReadAtMillis: Long
)

data class LanguageCoverageCount(
    val languageCode: String,
    val savedCount: Int
)

/**
 * Stores streamable media tracks per episode and language:
 * - trackType: "VIDEO" (shared HLS/DASH/MP4 video, languageCode = "und" or source language)
 * - trackType: "AUDIO_VOICEOVER" (per-language audio voiceover stream)
 * - trackType: "SUBTITLE" (per-language VTT/SRT subtitle track)
 */
@Entity(
    tableName = "episode_media_tracks",
    primaryKeys = ["episodeId", "languageCode", "trackType"],
    foreignKeys = [
        ForeignKey(
            entity = EpisodeEntity::class,
            parentColumns = ["id"],
            childColumns = ["episodeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["episodeId"]), Index(value = ["languageCode"])]
)
data class EpisodeMediaTrackEntity(
    val episodeId: String,
    val languageCode: String,
    val trackType: String,
    val streamUrl: String,
    val mimeType: String,
    val label: String,
    val isDefault: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class EpisodeMediaTrackCount(
    val episodeId: String,
    val trackCount: Int
)
