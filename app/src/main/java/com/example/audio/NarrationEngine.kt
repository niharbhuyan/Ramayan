package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.data.AudioPlaybackState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

private const val TAG = "NarrationEngine"

/**
 * Dual-purpose audio engine:
 * 1) Android TextToSpeech with smart BCP-47 locale matching for all Indian languages.
 * 2) Pure-Kotlin synthesized Tanpura harmonic drone (Sa - Pa - Sa) for atmospheric listening.
 */
class NarrationEngine(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var tts: TextToSpeech? = null
    private var currentParagraphs: List<String> = emptyList()
    private var activeIndex: Int = 0
    private var activeLocaleTag: String = "hi-IN"
    private var activeRate: Float = 1.0f
    private var isStoppedByUser: Boolean = true

    private var droneJob: Job? = null
    private var audioTrack: AudioTrack? = null

    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    init {
        initTts()
    }

    private fun initTts() {
        try {
            tts = TextToSpeech(appContext) { status ->
                val ready = status == TextToSpeech.SUCCESS
                _state.update {
                    it.copy(
                        ttsReady = ready,
                        ttsStatusMessage = if (ready) "Voice engine ready" else "Device TTS unavailable"
                    )
                }
                if (ready) {
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            val idx = utteranceId?.removePrefix("p_")?.toIntOrNull() ?: return
                            scope.launch {
                                activeIndex = idx
                                _state.update {
                                    it.copy(
                                        isPlaying = true,
                                        isPaused = false,
                                        currentParagraphIndex = idx,
                                        currentParagraphText = currentParagraphs.getOrNull(idx).orEmpty()
                                    )
                                }
                            }
                        }

                        override fun onDone(utteranceId: String?) {
                            scope.launch {
                                if (isStoppedByUser) return@launch
                                val nextIdx = activeIndex + 1
                                if (nextIdx < currentParagraphs.size) {
                                    speakParagraph(nextIdx)
                                } else {
                                    _state.update {
                                        it.copy(
                                            isPlaying = false,
                                            isPaused = false,
                                            currentParagraphIndex = 0
                                        )
                                    }
                                    isStoppedByUser = true
                                }
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            scope.launch {
                                Log.w(TAG, "TTS error on utterance $utteranceId")
                                _state.update {
                                    it.copy(
                                        isPlaying = false,
                                        ttsStatusMessage = "Could not speak this segment; check installed device voice data."
                                    )
                                }
                            }
                        }
                    })
                    applyLocale(activeLocaleTag)
                    tts?.setSpeechRate(activeRate)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize TextToSpeech", e)
            _state.update { it.copy(ttsReady = false, ttsStatusMessage = "TTS unavailable: ${e.localizedMessage}") }
        }
    }

    private fun applyLocale(localeTag: String) {
        val engine = tts ?: return
        val desired = Locale.forLanguageTag(localeTag)
        val result = engine.setLanguage(desired)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            val fallback = Locale.forLanguageTag("hi-IN")
            val fbResult = engine.setLanguage(fallback)
            val finalMessage = if (fbResult >= TextToSpeech.LANG_AVAILABLE) {
                "Voice pack for ${desired.displayLanguage} missing; using Hindi/Indian accent fallback."
            } else {
                engine.setLanguage(Locale.forLanguageTag("en-IN"))
                "Voice pack for ${desired.displayLanguage} not installed; using English (India)."
            }
            _state.update { it.copy(activeLocaleTag = localeTag, ttsStatusMessage = finalMessage) }
        } else {
            _state.update { it.copy(activeLocaleTag = localeTag, ttsStatusMessage = "Speaking in ${desired.displayLanguage}") }
        }
    }

    fun startEpisodeNarration(
        episodeId: String,
        rawText: String,
        localeTag: String,
        rate: Float = _state.value.speechRate,
        startParagraphIndex: Int = 0
    ) {
        val paragraphs = cleanParagraphs(rawText)
        if (paragraphs.isEmpty()) return

        currentParagraphs = paragraphs
        activeLocaleTag = localeTag
        activeRate = rate.coerceIn(0.7f, 1.6f)
        activeIndex = startParagraphIndex.coerceIn(0, paragraphs.lastIndex)
        isStoppedByUser = false

        applyLocale(localeTag)
        tts?.setSpeechRate(activeRate)

        _state.update {
            it.copy(
                currentEpisodeId = episodeId,
                totalParagraphs = paragraphs.size,
                currentParagraphIndex = activeIndex,
                currentParagraphText = paragraphs[activeIndex],
                isPlaying = true,
                isPaused = false,
                speechRate = activeRate
            )
        }
        speakParagraph(activeIndex)
    }

    private fun speakParagraph(index: Int) {
        val engine = tts ?: return
        val chunk = currentParagraphs.getOrNull(index) ?: return
        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "p_$index")
        }
        engine.speak(chunk, TextToSpeech.QUEUE_FLUSH, params, "p_$index")
    }

    fun pause() {
        isStoppedByUser = true
        tts?.stop()
        _state.update { it.copy(isPlaying = false, isPaused = true) }
    }

    fun resume() {
        if (currentParagraphs.isEmpty()) return
        isStoppedByUser = false
        _state.update { it.copy(isPlaying = true, isPaused = false) }
        speakParagraph(activeIndex.coerceIn(0, currentParagraphs.lastIndex))
    }

    fun stop() {
        isStoppedByUser = true
        tts?.stop()
        _state.update {
            it.copy(
                isPlaying = false,
                isPaused = false,
                currentParagraphIndex = 0,
                currentParagraphText = ""
            )
        }
    }

    fun skipNext() {
        if (currentParagraphs.isEmpty()) return
        val next = (activeIndex + 1).coerceAtMost(currentParagraphs.lastIndex)
        activeIndex = next
        if (!isStoppedByUser || _state.value.isPlaying) {
            speakParagraph(next)
        } else {
            _state.update {
                it.copy(
                    currentParagraphIndex = next,
                    currentParagraphText = currentParagraphs[next]
                )
            }
        }
    }

    fun skipPrevious() {
        if (currentParagraphs.isEmpty()) return
        val prev = (activeIndex - 1).coerceAtLeast(0)
        seekToParagraph(prev)
    }

    fun seekToParagraph(index: Int) {
        if (currentParagraphs.isEmpty()) return
        val target = index.coerceIn(0, currentParagraphs.lastIndex)
        activeIndex = target
        _state.update {
            it.copy(
                currentParagraphIndex = target,
                currentParagraphText = currentParagraphs[target]
            )
        }
        if (!isStoppedByUser || _state.value.isPlaying) {
            speakParagraph(target)
        }
    }

    fun setSpeechRate(rate: Float) {
        val clamped = rate.coerceIn(0.7f, 1.6f)
        activeRate = clamped
        tts?.setSpeechRate(clamped)
        _state.update { it.copy(speechRate = clamped) }
    }

    fun toggleTanpuraDrone() {
        if (_state.value.isTanpuraOn) {
            stopTanpuraDrone()
        } else {
            startTanpuraDrone()
        }
    }

    private fun startTanpuraDrone() {
        stopTanpuraDrone()
        _state.update { it.copy(isTanpuraOn = true) }
        droneJob = scope.launch(Dispatchers.Default) {
            try {
                val sampleRate = 22050
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(4096)

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                audioTrack = track
                track.play()

                // Meditative warm Sa (C3 = 130.81Hz), Pa (G3 = 196.00Hz), Sa (C4 = 261.63Hz)
                val fSaLow = 130.81
                val fPa = 196.00
                val fSaMid = 261.63
                val fSaDetune = 262.18
                val chunk = ShortArray(2048)
                var sampleIndex = 0L

                while (isActive) {
                    for (i in chunk.indices) {
                        val t = sampleIndex.toDouble() / sampleRate
                        // Slow gentle breathing amplitude envelope
                        val swell = 0.65 + 0.35 * sin(2.0 * PI * 0.12 * t)
                        val wave =
                            0.32 * sin(2.0 * PI * fSaLow * t) +
                            0.14 * sin(2.0 * PI * fSaLow * 2.0 * t) +
                            0.22 * sin(2.0 * PI * fPa * t) +
                            0.18 * sin(2.0 * PI * fSaMid * t) +
                            0.10 * sin(2.0 * PI * fSaDetune * t) +
                            0.06 * sin(2.0 * PI * fSaMid * 1.5 * t)
                        val sample = (wave * swell * 2600.0).toInt().coerceIn(-32767, 32767)
                        chunk[i] = sample.toShort()
                        sampleIndex++
                    }
                    track.write(chunk, 0, chunk.size)
                }
            } catch (e: Exception) {
                Log.w(TAG, "Tanpura audio track stopped", e)
            }
        }
    }

    private fun stopTanpuraDrone() {
        droneJob?.cancel()
        droneJob = null
        try {
            audioTrack?.pause()
            audioTrack?.flush()
            audioTrack?.release()
        } catch (_: Exception) {
        }
        audioTrack = null
        _state.update { it.copy(isTanpuraOn = false) }
    }

    private fun cleanParagraphs(raw: String): List<String> {
        return raw
            .replace("#", "")
            .replace("*", "")
            .split(Regex("\\n\\s*\\n|\\n"))
            .map { it.trim() }
            .filter { it.length >= 4 }
    }

    fun release() {
        stop()
        stopTanpuraDrone()
        tts?.shutdown()
        tts = null
        scope.cancel()
    }
}
