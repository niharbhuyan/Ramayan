package com.example.localization

import android.util.Log
import com.example.data.Episode
import com.example.data.IndianLanguage
import com.example.data.LocalizedEpisodeMetadata
import com.example.data.RamayanAiRepository
import com.example.data.RamayanCatalog
import com.example.data.RamayanContentRepository
import com.example.data.db.EpisodeLocalizationEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

private const val TAG = "RamayanTranslationEngine"

sealed interface TranslationProgress {
    data class FromCache(
        val localization: EpisodeLocalizationEntity
    ) : TranslationProgress

    data class Streaming(
        val partialText: String,
        val modelUsed: String,
        val sourceLanguage: IndianLanguage?
    ) : TranslationProgress

    data class Completed(
        val localization: EpisodeLocalizationEntity,
        val sourceLanguage: IndianLanguage?
    ) : TranslationProgress
}

/**
 * Coordinates the multilingual Ramayan text translation workflow:
 * 1. Returns instant cached translations from Room when available.
 * 2. Resolves any existing cached source language for the episode (e.g., Hindi,
 *    Sanskrit, English, Tamil, Marathi) so switching languages preserves narrative continuity.
 * 3. Translates both episode metadata (title, summary, dharma reflection) and full story text
 *    into the target Indian language, persisting the result in Room.
 */
class RamayanTranslationEngine(
    private val contentRepo: RamayanContentRepository,
    private val aiRepo: RamayanAiRepository
) {
    /**
     * Resolves an episode in [targetLanguage] by checking the local Room cache first,
     * and otherwise translating from [activeTextOverride] (if non-blank) or any cached
     * language version in Room, or generating a fresh localized rendition when none exists.
     */
    fun resolveOrTranslateEpisode(
        episode: Episode,
        targetLanguage: IndianLanguage,
        activeLanguage: IndianLanguage? = null,
        activeTextOverride: String? = null,
        forceRetranslate: Boolean = false
    ): Flow<TranslationProgress> = flow {
        if (!forceRetranslate) {
            val cached = contentRepo.getLocalization(episode.id, targetLanguage.code)
            if (cached != null && cached.fullText.isNotBlank()) {
                emit(TranslationProgress.FromCache(cached))
                return@flow
            }
        }

        val (sourceText, sourceLanguage) = resolveSourceForTranslation(
            episode = episode,
            targetCode = targetLanguage.code,
            activeLanguage = activeLanguage,
            activeTextOverride = activeTextOverride
        )

        var finalText = ""
        var finalModel = "gemini-4-hydrogen"
        var translatedMeta: LocalizedEpisodeMetadata? = null

        coroutineScope {
            val metaJob = async {
                try {
                    if (targetLanguage.code == "en") {
                        LocalizedEpisodeMetadata(episode.title, episode.summary, episode.dharmaLesson)
                    } else {
                        aiRepo.translateEpisodeMetadata(episode, targetLanguage)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Metadata translation fell back to base strings", e)
                    null
                }
            }

            val storyFlow = if (!sourceText.isNullOrBlank() && sourceLanguage != null && sourceLanguage.code != targetLanguage.code) {
                aiRepo.streamTranslateEpisode(
                    episode = episode,
                    sourceText = sourceText,
                    sourceLanguage = sourceLanguage,
                    targetLanguage = targetLanguage
                )
            } else {
                aiRepo.streamEpisode(episode, targetLanguage)
            }

            storyFlow.collect { (partial, model) ->
                finalText = partial
                finalModel = model
                emit(
                    TranslationProgress.Streaming(
                        partialText = partial,
                        modelUsed = model,
                        sourceLanguage = sourceLanguage
                    )
                )
            }

            translatedMeta = metaJob.await()
        }

        if (finalText.isBlank()) {
            throw IllegalStateException("Translation returned an empty response. Please try again.")
        }

        val meta = translatedMeta ?: LocalizedEpisodeMetadata(
            localizedTitle = episode.title,
            localizedSummary = episode.summary,
            dharmaReflection = episode.dharmaLesson
        )

        contentRepo.saveLocalization(
            episode = episode,
            languageCode = targetLanguage.code,
            fullText = finalText,
            modelUsed = finalModel,
            localizedTitle = meta.localizedTitle,
            localizedSummary = meta.localizedSummary,
            dharmaReflection = meta.dharmaReflection
        )

        val saved = contentRepo.getLocalization(episode.id, targetLanguage.code)
            ?: EpisodeLocalizationEntity(
                episodeId = episode.id,
                languageCode = targetLanguage.code,
                localizedTitle = meta.localizedTitle,
                localizedSummary = meta.localizedSummary,
                fullText = finalText,
                dharmaReflection = meta.dharmaReflection,
                modelUsed = finalModel,
                updatedAtMillis = System.currentTimeMillis()
            )

        emit(TranslationProgress.Completed(localization = saved, sourceLanguage = sourceLanguage))
    }

    private suspend fun resolveSourceForTranslation(
        episode: Episode,
        targetCode: String,
        activeLanguage: IndianLanguage?,
        activeTextOverride: String?
    ): Pair<String?, IndianLanguage?> {
        if (!activeTextOverride.isNullOrBlank() &&
            activeLanguage != null &&
            activeLanguage.code != targetCode
        ) {
            return activeTextOverride to activeLanguage
        }
        val anyCached = contentRepo.getAnyLocalizationForEpisode(episode.id)
        if (anyCached != null && anyCached.fullText.isNotBlank() && anyCached.languageCode != targetCode) {
            val lang = RamayanCatalog.findLanguage(anyCached.languageCode)
            return anyCached.fullText to lang
        }
        return null to null
    }
}
