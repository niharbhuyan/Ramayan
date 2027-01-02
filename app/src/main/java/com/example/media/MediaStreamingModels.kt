package com.example.media

import androidx.media3.common.MimeTypes
import com.example.data.db.EpisodeMediaTrackEntity
import java.net.URI

enum class MediaTrackKind(val storageKey: String, val label: String) {
    VIDEO("VIDEO", "Video Stream"),
    AUDIO_VOICEOVER("AUDIO_VOICEOVER", "Audio Voiceover"),
    SUBTITLE("SUBTITLE", "Subtitle Track");

    companion object {
        fun fromKey(key: String): MediaTrackKind =
            entries.firstOrNull { it.storageKey == key } ?: VIDEO
    }
}

data class MediaTrackRecord(
    val episodeId: String,
    val languageCode: String,
    val kind: MediaTrackKind,
    val streamUrl: String,
    val mimeType: String,
    val label: String,
    val isDefault: Boolean = false
) {
    fun toEntity(): EpisodeMediaTrackEntity = EpisodeMediaTrackEntity(
        episodeId = episodeId,
        languageCode = languageCode,
        trackType = kind.storageKey,
        streamUrl = streamUrl,
        mimeType = mimeType,
        label = label,
        isDefault = isDefault,
        updatedAtMillis = System.currentTimeMillis()
    )
}

fun EpisodeMediaTrackEntity.toDomain(): MediaTrackRecord = MediaTrackRecord(
    episodeId = episodeId,
    languageCode = languageCode,
    kind = MediaTrackKind.fromKey(trackType),
    streamUrl = streamUrl,
    mimeType = mimeType,
    label = label,
    isDefault = isDefault
)

/**
 * Resolved streaming manifest for a single Ramayan episode.
 */
data class EpisodeMediaManifest(
    val episodeId: String,
    val videoTrack: MediaTrackRecord? = null,
    val audioTracks: Map<String, MediaTrackRecord> = emptyMap(),
    val subtitleTracks: Map<String, MediaTrackRecord> = emptyMap()
) {
    val hasRemoteVideo: Boolean get() = videoTrack != null
    val hasAnyRemoteAudio: Boolean get() = audioTracks.isNotEmpty()
    val totalTrackCount: Int get() = (if (videoTrack != null) 1 else 0) + audioTracks.size + subtitleTracks.size

    fun audioForLanguage(languageCode: String): MediaTrackRecord? =
        audioTracks[languageCode] ?: audioTracks.values.firstOrNull { it.isDefault }

    companion object {
        fun fromEntities(episodeId: String, rows: List<EpisodeMediaTrackEntity>): EpisodeMediaManifest {
            val records = rows.map { it.toDomain() }
            val video = records.firstOrNull { it.kind == MediaTrackKind.VIDEO }
            val audio = records.filter { it.kind == MediaTrackKind.AUDIO_VOICEOVER }
                .associateBy { it.languageCode }
            val subs = records.filter { it.kind == MediaTrackKind.SUBTITLE }
                .associateBy { it.languageCode }
            return EpisodeMediaManifest(
                episodeId = episodeId,
                videoTrack = video,
                audioTracks = audio,
                subtitleTracks = subs
            )
        }
    }
}

/**
 * Represents a selectable audio or subtitle track discovered inside an active
 * ExoPlayer stream (HLS/DASH/MP4).
 */
data class EmbeddedTrackOption(
    val id: String,
    val groupIndex: Int,
    val trackIndex: Int,
    val languageCode: String,
    val label: String,
    val isSelected: Boolean
)

enum class StreamPlaybackStatus {
    IDLE,
    BUFFERING,
    READY,
    ENDED,
    ERROR
}

enum class StreamContentMode {
    NONE,
    VIDEO,
    AUDIO_ONLY
}

data class MediaStreamState(
    val status: StreamPlaybackStatus = StreamPlaybackStatus.IDLE,
    val mode: StreamContentMode = StreamContentMode.NONE,
    val isPlaying: Boolean = false,
    val episodeId: String? = null,
    val activeStreamUrl: String? = null,
    val activeAudioLanguageCode: String = "hi",
    val activeSubtitleLanguageCode: String? = null,
    val usingSidecarVoiceover: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val bufferedPositionMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val embeddedAudioTracks: List<EmbeddedTrackOption> = emptyList(),
    val embeddedSubtitleTracks: List<EmbeddedTrackOption> = emptyList(),
    val errorMessage: String? = null
)

object StreamUrlValidator {
    fun isValidHttpsUrl(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return false
        return try {
            val uri = URI(trimmed)
            uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()
        } catch (_: Exception) {
            false
        }
    }

    fun inferMimeType(url: String, kind: MediaTrackKind): String {
        val clean = url.substringBefore('?').lowercase()
        return when {
            clean.endsWith(".m3u8") -> MimeTypes.APPLICATION_M3U8
            clean.endsWith(".mpd") -> MimeTypes.APPLICATION_MPD
            clean.endsWith(".vtt") -> MimeTypes.TEXT_VTT
            clean.endsWith(".srt") -> MimeTypes.APPLICATION_SUBRIP
            clean.endsWith(".ttml") || clean.endsWith(".xml") -> MimeTypes.APPLICATION_TTML
            clean.endsWith(".mp3") -> MimeTypes.AUDIO_MPEG
            clean.endsWith(".m4a") || clean.endsWith(".aac") -> MimeTypes.AUDIO_AAC
            clean.endsWith(".ogg") || clean.endsWith(".opus") -> MimeTypes.AUDIO_OGG
            clean.endsWith(".webm") && kind == MediaTrackKind.VIDEO -> MimeTypes.VIDEO_WEBM
            kind == MediaTrackKind.AUDIO_VOICEOVER -> MimeTypes.AUDIO_MPEG
            kind == MediaTrackKind.SUBTITLE -> MimeTypes.TEXT_VTT
            else -> MimeTypes.VIDEO_MP4
        }
    }
}
