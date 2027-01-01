package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RamayanDao {
    // Languages (22 scheduled Indian languages + English)
    @Query("SELECT * FROM indian_languages ORDER BY displayOrder ASC")
    fun observeLanguages(): Flow<List<IndianLanguageEntity>>

    @Query("SELECT COUNT(*) FROM indian_languages")
    suspend fun getLanguageCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLanguages(languages: List<IndianLanguageEntity>)

    // Kandas (7 books)
    @Query("SELECT * FROM kandas ORDER BY number ASC")
    fun observeKandas(): Flow<List<KandaEntity>>

    @Query("SELECT COUNT(*) FROM kandas")
    suspend fun getKandaCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertKandas(kandas: List<KandaEntity>)

    // Episodes (42 episodes linked by kandaId)
    @Query("SELECT * FROM episodes ORDER BY number ASC")
    fun observeAllEpisodes(): Flow<List<EpisodeEntity>>

    @Query("SELECT * FROM episodes WHERE kandaId = :kandaId ORDER BY number ASC")
    fun observeEpisodesByKanda(kandaId: String): Flow<List<EpisodeEntity>>

    @Query(
        """
        SELECT * FROM episodes
        WHERE (:kandaId IS NULL OR kandaId = :kandaId)
          AND (:query = ''
               OR LOWER(title) LIKE '%' || LOWER(:query) || '%'
               OR LOWER(sanskritTitle) LIKE '%' || LOWER(:query) || '%'
               OR LOWER(summary) LIKE '%' || LOWER(:query) || '%'
               OR LOWER(charactersCsv) LIKE '%' || LOWER(:query) || '%')
        ORDER BY number ASC
        """
    )
    fun observeFilteredEpisodes(kandaId: String?, query: String): Flow<List<EpisodeEntity>>

    @Query("SELECT COUNT(*) FROM episodes")
    suspend fun getEpisodeCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEpisodes(episodes: List<EpisodeEntity>)

    // Episode localizations (multi-language content)
    @Query(
        "SELECT * FROM episode_localizations " +
            "WHERE episodeId = :episodeId AND languageCode = :languageCode LIMIT 1"
    )
    suspend fun getLocalization(episodeId: String, languageCode: String): EpisodeLocalizationEntity?

    @Query("SELECT episodeId FROM episode_localizations WHERE languageCode = :languageCode")
    fun observeLocalizedEpisodeIdsForLanguage(languageCode: String): Flow<List<String>>

    @Query(
        "SELECT languageCode, COUNT(*) AS savedCount " +
            "FROM episode_localizations GROUP BY languageCode"
    )
    fun observeLanguageCoverageCounts(): Flow<List<LanguageCoverageCount>>

    @Query("SELECT COUNT(*) FROM episode_localizations")
    fun observeTotalLocalizedCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLocalization(entity: EpisodeLocalizationEntity)

    @Query("DELETE FROM episode_localizations WHERE episodeId = :episodeId AND languageCode = :languageCode")
    suspend fun deleteLocalization(episodeId: String, languageCode: String)

    // Episode storyboard video scenes
    @Query(
        "SELECT * FROM episode_scenes " +
            "WHERE episodeId = :episodeId AND languageCode = :languageCode " +
            "ORDER BY sceneNumber ASC"
    )
    fun observeScenes(episodeId: String, languageCode: String): Flow<List<EpisodeSceneEntity>>

    @Query(
        "SELECT * FROM episode_scenes " +
            "WHERE episodeId = :episodeId AND languageCode = :languageCode " +
            "ORDER BY sceneNumber ASC"
    )
    suspend fun getScenesOnce(episodeId: String, languageCode: String): List<EpisodeSceneEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertScenes(scenes: List<EpisodeSceneEntity>)

    @Query("DELETE FROM episode_scenes WHERE episodeId = :episodeId AND languageCode = :languageCode")
    suspend fun deleteScenesForLanguage(episodeId: String, languageCode: String)

    // Reading & bookmark progress
    @Query("SELECT * FROM episode_progress")
    fun observeAllProgress(): Flow<List<EpisodeProgressEntity>>

    @Query("SELECT * FROM episode_progress WHERE episodeId = :episodeId LIMIT 1")
    suspend fun getProgress(episodeId: String): EpisodeProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(entity: EpisodeProgressEntity)
}
