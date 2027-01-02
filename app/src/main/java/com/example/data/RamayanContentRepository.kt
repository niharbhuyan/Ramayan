package com.example.data

import androidx.room.withTransaction
import com.example.data.db.EpisodeEntity
import com.example.data.db.EpisodeLocalizationEntity
import com.example.data.db.EpisodeMediaTrackEntity
import com.example.data.db.EpisodeProgressEntity
import com.example.data.db.EpisodeSceneEntity
import com.example.data.db.IndianLanguageEntity
import com.example.data.db.KandaEntity
import com.example.data.db.RamayanDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Single source of truth repository managing Kanda-wise, episode-wise, and
 * multi-language Ramayan content in the local Room database.
 */
class RamayanContentRepository(private val database: RamayanDatabase) {
    private val dao = database.ramayanDao()

    /**
     * Idempotently seeds all 22 scheduled Indian languages + English,
     * 7 Kandas, 42 episodes, and default English storyboard scenes into Room.
     */
    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        database.withTransaction {
            if (dao.getLanguageCount() < RamayanCatalog.languages.size) {
                val langEntities = RamayanCatalog.languages.mapIndexed { index, lang ->
                    IndianLanguageEntity(
                        code = lang.code,
                        englishName = lang.englishName,
                        nativeName = lang.nativeName,
                        scriptName = lang.scriptName,
                        ttsLocaleTag = lang.ttsLocaleTag,
                        greeting = lang.greeting,
                        displayOrder = index
                    )
                }
                dao.upsertLanguages(langEntities)
            }

            if (dao.getKandaCount() < Kanda.entries.size) {
                val kandaEntities = Kanda.entries.map { kanda ->
                    KandaEntity(
                        id = kanda.id,
                        number = kanda.number,
                        sanskritName = kanda.sanskritName,
                        englishTitle = kanda.englishTitle,
                        subtitle = kanda.subtitle,
                        episodeCount = kanda.episodeCount
                    )
                }
                dao.upsertKandas(kandaEntities)
            }

            if (dao.getEpisodeCount() < RamayanCatalog.episodes.size) {
                val episodeEntities = RamayanCatalog.episodes.map { ep ->
                    EpisodeEntity(
                        id = ep.id,
                        number = ep.number,
                        kandaId = ep.kanda.id,
                        title = ep.title,
                        sanskritTitle = ep.sanskritTitle,
                        summary = ep.summary,
                        openingShloka = ep.openingShloka,
                        shlokaMeaning = ep.shlokaMeaning,
                        charactersCsv = ep.keyCharacters.joinToString("|"),
                        dharmaLesson = ep.dharmaLesson,
                        estimatedMinutes = ep.estimatedMinutes,
                        visualPrompt = ep.visualPrompt
                    )
                }
                dao.upsertEpisodes(episodeEntities)

                val defaultSceneEntities = RamayanCatalog.episodes.flatMap { ep ->
                    ep.defaultScenes.map { scene ->
                        EpisodeSceneEntity(
                            episodeId = ep.id,
                            languageCode = "en",
                            sceneNumber = scene.sceneNumber,
                            heading = scene.heading,
                            narration = scene.narration,
                            cameraDirection = scene.cameraDirection,
                            visualPrompt = scene.visualPrompt,
                            durationSeconds = scene.durationSeconds
                        )
                    }
                }
                dao.upsertScenes(defaultSceneEntities)
            }
        }
    }

    fun observeLanguages(): Flow<List<IndianLanguage>> =
        dao.observeLanguages().map { entities ->
            entities.map { entity ->
                IndianLanguage(
                    code = entity.code,
                    englishName = entity.englishName,
                    nativeName = entity.nativeName,
                    scriptName = entity.scriptName,
                    ttsLocaleTag = entity.ttsLocaleTag,
                    greeting = entity.greeting
                )
            }
        }

    fun observeKandas(): Flow<List<Kanda>> =
        dao.observeKandas().map { entities ->
            entities.mapNotNull { entity ->
                Kanda.entries.firstOrNull { it.id == entity.id }
            }
        }

    fun observeEpisodes(kanda: Kanda?, query: String): Flow<List<Episode>> =
        dao.observeFilteredEpisodes(kandaId = kanda?.id, query = query.trim()).map { rows ->
            rows.map { it.toDomainEpisode() }
        }

    fun observeLocalizedEpisodeIds(languageCode: String): Flow<Set<String>> =
        dao.observeLocalizedEpisodeIdsForLanguage(languageCode).map { it.toSet() }

    fun observeLanguageCoverage(): Flow<Map<String, Int>> =
        dao.observeLanguageCoverageCounts().map { rows ->
            rows.associate { it.languageCode to it.savedCount }
        }

    fun observeTotalLocalizedCount(): Flow<Int> = dao.observeTotalLocalizedCount()

    fun observeProgressMap(): Flow<Map<String, EpisodeProgress>> =
        dao.observeAllProgress().map { list ->
            list.associate { entity ->
                entity.episodeId to EpisodeProgress(
                    episodeId = entity.episodeId,
                    isBookmarked = entity.isBookmarked,
                    isCompleted = entity.isCompleted,
                    lastReadAtMillis = entity.lastReadAtMillis
                )
            }
        }

    suspend fun getLocalization(episodeId: String, languageCode: String): EpisodeLocalizationEntity? =
        dao.getLocalization(episodeId, languageCode)

    fun observeLocalization(episodeId: String, languageCode: String): Flow<EpisodeLocalizationEntity?> =
        dao.observeLocalization(episodeId, languageCode)

    suspend fun getAnyLocalizationForEpisode(episodeId: String): EpisodeLocalizationEntity? =
        dao.getAnyLocalizationForEpisode(episodeId)

    fun observeTranslatedLanguagesForEpisode(episodeId: String): Flow<Set<String>> =
        dao.observeTranslatedLanguagesForEpisode(episodeId).map { it.toSet() }

    suspend fun saveLocalization(
        episode: Episode,
        languageCode: String,
        fullText: String,
        modelUsed: String,
        localizedTitle: String = episode.title,
        localizedSummary: String = episode.summary,
        dharmaReflection: String = episode.dharmaLesson
    ) {
        dao.upsertLocalization(
            EpisodeLocalizationEntity(
                episodeId = episode.id,
                languageCode = languageCode,
                localizedTitle = localizedTitle,
                localizedSummary = localizedSummary,
                fullText = fullText,
                dharmaReflection = dharmaReflection,
                modelUsed = modelUsed,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun getScenesForEpisode(episode: Episode, languageCode: String): List<SceneCue> {
        val localized = dao.getScenesOnce(episode.id, languageCode)
        val source = if (localized.isNotEmpty()) localized else dao.getScenesOnce(episode.id, "en")
        return if (source.isNotEmpty()) {
            source.map {
                SceneCue(
                    sceneNumber = it.sceneNumber,
                    heading = it.heading,
                    narration = it.narration,
                    cameraDirection = it.cameraDirection,
                    visualPrompt = it.visualPrompt,
                    durationSeconds = it.durationSeconds
                )
            }
        } else {
            episode.defaultScenes
        }
    }

    suspend fun saveScenes(
        episodeId: String,
        languageCode: String,
        scenes: List<SceneCue>
    ) {
        database.withTransaction {
            dao.deleteScenesForLanguage(episodeId, languageCode)
            dao.upsertScenes(
                scenes.map { scene ->
                    EpisodeSceneEntity(
                        episodeId = episodeId,
                        languageCode = languageCode,
                        sceneNumber = scene.sceneNumber,
                        heading = scene.heading,
                        narration = scene.narration,
                        cameraDirection = scene.cameraDirection,
                        visualPrompt = scene.visualPrompt,
                        durationSeconds = scene.durationSeconds
                    )
                }
            )
        }
    }

    suspend fun recordRead(episodeId: String) {
        val existing = dao.getProgress(episodeId)
        dao.upsertProgress(
            EpisodeProgressEntity(
                episodeId = episodeId,
                isBookmarked = existing?.isBookmarked ?: false,
                isCompleted = existing?.isCompleted ?: false,
                lastReadAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun toggleBookmark(episodeId: String) {
        val existing = dao.getProgress(episodeId)
        dao.upsertProgress(
            EpisodeProgressEntity(
                episodeId = episodeId,
                isBookmarked = !(existing?.isBookmarked ?: false),
                isCompleted = existing?.isCompleted ?: false,
                lastReadAtMillis = existing?.lastReadAtMillis ?: System.currentTimeMillis()
            )
        )
    }

    suspend fun toggleCompleted(episodeId: String) {
        val existing = dao.getProgress(episodeId)
        dao.upsertProgress(
            EpisodeProgressEntity(
                episodeId = episodeId,
                isBookmarked = existing?.isBookmarked ?: false,
                isCompleted = !(existing?.isCompleted ?: false),
                lastReadAtMillis = System.currentTimeMillis()
            )
        )
    }

    fun observeMediaTracks(episodeId: String): Flow<List<EpisodeMediaTrackEntity>> =
        dao.observeMediaTracks(episodeId)

    suspend fun getMediaTracksOnce(episodeId: String): List<EpisodeMediaTrackEntity> =
        dao.getMediaTracksOnce(episodeId)

    fun observeMediaTrackCounts(): Flow<Map<String, Int>> =
        dao.observeAllMediaTrackCounts().map { rows ->
            rows.associate { it.episodeId to it.trackCount }
        }

    suspend fun saveMediaTrack(track: EpisodeMediaTrackEntity) {
        dao.upsertMediaTrack(track)
    }

    suspend fun removeMediaTrack(episodeId: String, languageCode: String, trackType: String) {
        dao.deleteMediaTrack(episodeId, languageCode, trackType)
    }

    private fun EpisodeEntity.toDomainEpisode(): Episode {
        val kanda = Kanda.entries.firstOrNull { it.id == kandaId } ?: Kanda.BALA
        val template = RamayanCatalog.episodes.firstOrNull { it.id == id }
        val chars = charactersCsv.split("|").map { it.trim() }.filter { it.isNotEmpty() }
        return Episode(
            id = id,
            number = number,
            kanda = kanda,
            title = title,
            sanskritTitle = sanskritTitle,
            summary = summary,
            openingShloka = openingShloka,
            shlokaMeaning = shlokaMeaning,
            keyCharacters = chars,
            dharmaLesson = dharmaLesson,
            estimatedMinutes = estimatedMinutes,
            visualPrompt = visualPrompt,
            artworkRes = template?.artworkRes ?: kanda.artworkRes,
            defaultScenes = template?.defaultScenes ?: emptyList()
        )
    }
}
