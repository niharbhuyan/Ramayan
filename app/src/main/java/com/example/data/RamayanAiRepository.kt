package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "RamayanAiRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class RamayanAiRepository {

    private val systemPrompt = content {
        text(
            "You are a revered scholar and master storyteller of the Ramayan, fluent in all 22 Eighth Schedule Indian languages " +
                "and English. Tell episodes faithfully drawing from Valmiki's Ramayan with warmth, literary beauty, reverence, " +
                "and crystal-clear native script when writing in an Indian language. Never use markdown asterisks for bolding; " +
                "use clean plain headings with uppercase or colons and clear blank lines between paragraphs."
        )
    }

    private fun createTextModel(
        modelName: String,
        level: ThinkingLevel,
        maxTokens: Int? = null
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = systemPrompt,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
            if (maxTokens != null) {
                maxOutputTokens = maxTokens
            }
        }
    )

    private val primaryStoryModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400; LOW keeps latency low safely.
        createTextModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackStoryModel by lazy {
        createTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val deepScholarModel by lazy {
        createTextModel("gemini-4-hydrogen", ThinkingLevel.HIGH)
    }

    private val storyboardSchema = Schema.obj(
        properties = mapOf(
            "scenes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "sceneNumber" to Schema.integer(description = "1-based scene index"),
                        "heading" to Schema.string(description = "Concise evocative scene title"),
                        "narration" to Schema.string(description = "2-3 poetic narration sentences in target language"),
                        "cameraDirection" to Schema.string(description = "Camera movement and lighting cue"),
                        "visualPrompt" to Schema.string(description = "Rich English painterly visual prompt without text"),
                        "durationSeconds" to Schema.integer(description = "Recommended scene duration 8-16 seconds")
                    )
                ),
                description = "5 sequential cinematic storyboard scenes for the episode"
            )
        )
    )

    private fun storyboardConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = storyboardSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryStoryboardModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = storyboardConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackStoryboardModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = storyboardConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val metadataSchema = Schema.obj(
        properties = mapOf(
            "localizedTitle" to Schema.string(description = "Translated episode title in target language"),
            "localizedSummary" to Schema.string(description = "2-3 sentence translated summary in target language"),
            "dharmaReflection" to Schema.string(description = "Translated concise dharma reflection in target language")
        )
    )

    private fun metadataConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = metadataSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryMetadataModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = metadataConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackMetadataModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = metadataConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel = primaryStoryModel,
        fallback: GenerativeModel = fallbackStoryModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    /**
     * Streams a rich full Ramayan episode written completely in the requested Indian language (or English).
     */
    fun streamEpisode(episode: Episode, language: IndianLanguage): Flow<Pair<String, String>> = flow {
        val prompt = """
            Write the COMPLETE, vivid, literary episode ${episode.number} of the Ramayan entirely in ${language.englishName} (${language.nativeName}, using ${language.scriptName} script).
            Kanda: ${episode.kanda.englishTitle} (${episode.kanda.sanskritName})
            Episode Title: ${episode.title} (${episode.sanskritTitle})
            Summary context: ${episode.summary}
            Opening Shloka reference: ${episode.openingShloka}
            Key characters: ${episode.keyCharacters.joinToString(", ")}
            Core Dharma insight: ${episode.dharmaLesson}

            Structure the episode cleanly with these exact flowing sections (translated headings into ${language.englishName}):
            1. INVOCATION: Include the opening shloka and a graceful meaning in ${language.englishName}.
            2. THE STORY: Write 5 to 6 immersive, emotional, descriptive storytelling paragraphs capturing the setting, inner feelings, action, and beauty of this episode.
            3. KEY DIALOGUE: Include 3 to 4 memorable, dignified lines of dialogue between the characters.
            4. DHARMA REFLECTION: Offer a thoughtful spiritual and practical takeaway for modern life.
            5. AUDIO & VIDEO DIRECTION: Briefly describe the musical ragas/mood and visual palette for narration and theater playback.

            Do NOT use markdown stars (** or *), hashtags (#), or code fences. Keep paragraphs crisp so narration sounds serene when read aloud.
        """.trimIndent()

        var modelUsed = "gemini-4-hydrogen"
        var emittedAny = false
        try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                val builder = StringBuilder()
                primaryStoryModel.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        emittedAny = true
                        builder.append(delta)
                        emit(builder.toString() to modelUsed)
                    }
                }
            }
            if (!emittedAny) {
                Log.w(TAG, "Primary episode stream emitted no text; failing over to gemini-3.5-flash-lite")
                modelUsed = "gemini-3.5-flash-lite"
                streamFallback(prompt, modelUsed).collect { emit(it) }
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary episode stream timed out; failing over to gemini-3.5-flash-lite", e)
            modelUsed = "gemini-3.5-flash-lite"
            streamFallback(prompt, modelUsed).collect { emit(it) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary episode stream hit transient error; failing over", e)
            modelUsed = "gemini-3.5-flash-lite"
            streamFallback(prompt, modelUsed).collect { emit(it) }
        }
    }

    /**
     * Faithfully translates an existing Ramayan episode text from [sourceLanguage]
     * into [targetLanguage] while preserving Valmiki's epic tone, original Sanskrit shloka,
     * section structure, and clean native script rendering.
     */
    fun streamTranslateEpisode(
        episode: Episode,
        sourceText: String,
        sourceLanguage: IndianLanguage,
        targetLanguage: IndianLanguage
    ): Flow<Pair<String, String>> = flow {
        val prompt = """
            Translate the following COMPLETE Ramayan Episode ${episode.number} ("${episode.title}", ${episode.kanda.englishTitle}) from ${sourceLanguage.englishName} into authentic, literary ${targetLanguage.englishName} (${targetLanguage.nativeName}, written in native ${targetLanguage.scriptName} script).

            Rules:
            - Translate every section, heading, narrative paragraph, character dialogue, dharma reflection, and audio/video note accurately into natural, poetic ${targetLanguage.englishName}.
            - Preserve the sacred Sanskrit opening shloka verbatim (reference: ${episode.openingShloka}), accompanied by its clear meaning in ${targetLanguage.englishName}.
            - Maintain the same clean paragraph breaks and plain section headings with colons.
            - NEVER use markdown asterisks (** or *), hashtags (#), or code fences.

            SOURCE EPISODE TEXT (${sourceLanguage.englishName}):
            $sourceText
        """.trimIndent()

        var modelUsed = "gemini-4-hydrogen"
        var emittedAny = false
        try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                val builder = StringBuilder()
                primaryStoryModel.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        emittedAny = true
                        builder.append(delta)
                        emit(builder.toString() to modelUsed)
                    }
                }
            }
            if (!emittedAny) {
                Log.w(TAG, "Primary translation stream emitted no text; failing over to gemini-3.5-flash-lite")
                modelUsed = "gemini-3.5-flash-lite"
                streamFallback(prompt, modelUsed).collect { emit(it) }
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary translation stream timed out; failing over to gemini-3.5-flash-lite", e)
            modelUsed = "gemini-3.5-flash-lite"
            streamFallback(prompt, modelUsed).collect { emit(it) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary translation stream hit transient error; failing over", e)
            modelUsed = "gemini-3.5-flash-lite"
            streamFallback(prompt, modelUsed).collect { emit(it) }
        }
    }

    /**
     * Translates an episode's title, summary, and dharma reflection into [targetLanguage]
     * using structured JSON output.
     */
    suspend fun translateEpisodeMetadata(
        episode: Episode,
        targetLanguage: IndianLanguage
    ): LocalizedEpisodeMetadata {
        val prompt = """
            Translate these Ramayan Episode ${episode.number} metadata fields into natural, reverent ${targetLanguage.englishName} (${targetLanguage.nativeName}, ${targetLanguage.scriptName} script).
            Title: ${episode.title}
            Summary: ${episode.summary}
            Dharma Reflection: ${episode.dharmaLesson}
        """.trimIndent()

        val jsonText = runWithFallback(
            primary = primaryMetadataModel,
            fallback = fallbackMetadataModel
        ) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }
        if (jsonText.isBlank()) {
            return LocalizedEpisodeMetadata(episode.title, episode.summary, episode.dharmaLesson)
        }
        val obj = JSONObject(jsonText)
        return LocalizedEpisodeMetadata(
            localizedTitle = obj.optString("localizedTitle", episode.title).ifBlank { episode.title },
            localizedSummary = obj.optString("localizedSummary", episode.summary).ifBlank { episode.summary },
            dharmaReflection = obj.optString("dharmaReflection", episode.dharmaLesson).ifBlank { episode.dharmaLesson }
        )
    }

    private fun streamFallback(prompt: String, modelName: String): Flow<Pair<String, String>> = flow {
        withTimeout(FALLBACK_TIMEOUT_MS) {
            val builder = StringBuilder()
            fallbackStoryModel.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    builder.append(delta)
                    emit(builder.toString() to modelName)
                }
            }
        }
    }

    /**
     * Generates a structured 5-scene cinematic storyboard in the selected Indian language.
     */
    suspend fun generateStoryboardScenes(episode: Episode, language: IndianLanguage): List<SceneCue> {
        val prompt = """
            Create a 5-scene cinematic storyboard for Ramayan Episode ${episode.number}: "${episode.title}" (${episode.kanda.englishTitle}).
            Write the `heading` and `narration` fields in ${language.englishName} (${language.nativeName}, ${language.scriptName} script).
            Write `cameraDirection` and `visualPrompt` in concise English (no text inside the generated art descriptions).
            Episode context: ${episode.summary}
            Characters: ${episode.keyCharacters.joinToString(", ")}
        """.trimIndent()

        val jsonText = runWithFallback(
            primary = primaryStoryboardModel,
            fallback = fallbackStoryboardModel
        ) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }
        if (jsonText.isBlank()) {
            throw IllegalStateException("Storyboard generator returned empty response.")
        }

        val root = JSONObject(jsonText)
        val arr = root.getJSONArray("scenes")
        val list = mutableListOf<SceneCue>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            list.add(
                SceneCue(
                    sceneNumber = obj.optInt("sceneNumber", i + 1),
                    heading = obj.optString("heading", "Scene ${i + 1}"),
                    narration = obj.optString("narration", episode.summary),
                    cameraDirection = obj.optString("cameraDirection", "Slow cinematic pan"),
                    visualPrompt = obj.optString("visualPrompt", episode.visualPrompt),
                    durationSeconds = obj.optInt("durationSeconds", 11).coerceIn(6, 20)
                )
            )
        }
        return list
    }

    /**
     * Streams a scholar Q&A reply with conversation history and optional Deep Thinking mode.
     */
    fun streamScholarReply(
        history: List<ScholarMessage>,
        userQuestion: String,
        language: IndianLanguage,
        deepThinking: Boolean
    ): Flow<String> = flow {
        val promptText = "Please answer clearly in ${language.englishName} (${language.nativeName}, ${language.scriptName} script):\n\n$userQuestion"
        val chatHistory = history.takeLast(8).map { msg ->
            content(if (msg.isUser) "user" else "model") { text(msg.text) }
        }
        val primary = if (deepThinking) deepScholarModel else primaryStoryModel
        val timeoutMs = if (deepThinking) 45_000L else PRIMARY_TIMEOUT_MS

        try {
            withTimeout(timeoutMs) {
                val chat = primary.startChat(history = chatHistory)
                val acc = StringBuilder()
                chat.sendMessageStream(promptText).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        acc.append(delta)
                        emit(acc.toString())
                    }
                }
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Scholar primary timed out; falling back to gemini-3.5-flash-lite", e)
            withTimeout(FALLBACK_TIMEOUT_MS) {
                val chat = fallbackStoryModel.startChat(history = chatHistory)
                val acc = StringBuilder()
                chat.sendMessageStream(promptText).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        acc.append(delta)
                        emit(acc.toString())
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            withTimeout(FALLBACK_TIMEOUT_MS) {
                val chat = fallbackStoryModel.startChat(history = chatHistory)
                val acc = StringBuilder()
                chat.sendMessageStream(promptText).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        acc.append(delta)
                        emit(acc.toString())
                    }
                }
            }
        }
    }

    /**
     * Multimodal analysis of a sacred temple photo, painting, or scripture page.
     */
    suspend fun analyzeSacredImage(
        bitmap: Bitmap,
        question: String,
        language: IndianLanguage
    ): String {
        val prompt = content {
            image(bitmap)
            text(
                "Analyze this image through the lens of Indian epic art, iconography, and the Ramayan. " +
                    "Answer in ${language.englishName} (${language.nativeName}). " +
                    if (question.isNotBlank()) "User question: $question"
                    else "Describe what is depicted, its likely Ramayan connection, symbolism, and cultural significance."
            )
        }
        val response = runWithFallback { model -> model.generateContent(prompt) }
        return response.text?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("No analysis text returned.")
    }

    /**
     * Generates a real AI Ramayan illustration using gemini-nano-banana-2.1 with custom aspect ratio & resolution.
     */
    suspend fun generateIllustration(
        prompt: String,
        aspectRatio: ArtAspectRatio = ArtAspectRatio.LANDSCAPE_16_9,
        resolution: ArtResolution = ArtResolution.SIZE_4K
    ): Bitmap {
        val mappedAspect = when (aspectRatio) {
            ArtAspectRatio.LANDSCAPE_16_9 -> AspectRatio.LANDSCAPE_16x9
            ArtAspectRatio.LANDSCAPE_4_3 -> AspectRatio.LANDSCAPE_4x3
            ArtAspectRatio.SQUARE_1_1 -> AspectRatio.SQUARE_1x1
            ArtAspectRatio.PORTRAIT_3_4 -> AspectRatio.PORTRAIT_3x4
            ArtAspectRatio.PORTRAIT_9_16 -> AspectRatio.PORTRAIT_9x16
        }
        val mappedSize = when (resolution) {
            ArtResolution.SIZE_1K -> ImageSize.SIZE_1K
            ArtResolution.SIZE_2K -> ImageSize.SIZE_2K
            ArtResolution.SIZE_4K -> ImageSize.SIZE_4K
        }

        val config = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
            imageConfig = ImageConfig.builder()
                .setAspectRatio(mappedAspect)
                .setImageSize(mappedSize)
                .build()
        }

        val imageModel = Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = config
        )

        val enrichedPrompt =
            "4K ultra-high-definition painterly Indian epic mythological cinema illustration in warm temple gold, saffron, and sacred indigo palette. " +
                "$prompt. Razor-sharp fine textures, cinematic volumetric lighting, reverent harmonious composition, no embedded text, no watermarks."

        return withTimeout(IMAGE_TIMEOUT_MS) {
            val response = imageModel.generateContent(enrichedPrompt)
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
            imagePart?.image
                ?: throw IllegalStateException("No image was returned by gemini-nano-banana-2.1.")
        }
    }
}
