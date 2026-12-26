package com.bhimanijay.sevenanime.data.model

data class StreamSkipWindowDto(
    val start: Double = 0.0,
    val end: Double = 0.0
)

data class MediaSubtitleTrackDto(
    val lang: String? = null,
    val label: String = "Subtitle",
    val default: Boolean = false,
    val url: String = ""
)

data class MediaLanguageOptionDto(
    val code: String,
    val label: String
)

data class MediaDownloadOptionDto(
    val quality: String = "HD",
    val label: String = "HD",
    val filename: String = "",
    val downloadUrl: String = "",
    val isM3U8: Boolean = true
)

data class MediaSessionResponseDto(
    val ok: Boolean = false,
    val serverId: String = "server1",
    val serverLabel: String = "Server 1",
    val streamUrl: String? = null,
    val primaryUrl: String? = null,
    val fallbackUrls: List<String> = emptyList(),
    val playbackMode: String = "hls",
    val referer: String? = null,
    val requiresRefererProxy: Boolean = false,
    val intro: StreamSkipWindowDto? = null,
    val outro: StreamSkipWindowDto? = null,
    val subtitles: List<MediaSubtitleTrackDto> = emptyList(),
    val languages: List<MediaLanguageOptionDto> = emptyList(),
    val selectedLanguage: String? = null,
    val downloads: List<MediaDownloadOptionDto> = emptyList(),
    val errorMessage: String? = null
)

enum class SkipSegmentType {
    OP,
    ED,
    RECAP
}

enum class SkipSegmentSource {
    STREAM,
    ANISKIP,
    ANIME_SKIP
}

data class SkipSegment(
    val skipId: String,
    val skipType: SkipSegmentType,
    val startTimeSec: Double,
    val endTimeSec: Double,
    val label: String,
    val buttonLabel: String,
    val source: SkipSegmentSource
)

sealed interface PlaybackSource {
    data class Direct(
        val url: String,
        val mimeType: String? = null,
        val fallbackUrls: List<String> = emptyList(),
        val referer: String? = null,
        val subtitles: List<MediaSubtitleTrackDto> = emptyList(),
        val languages: List<MediaLanguageOptionDto> = emptyList(),
        val selectedLanguage: String? = null,
        val intro: StreamSkipWindowDto? = null,
        val outro: StreamSkipWindowDto? = null,
        val serverId: String = "server1",
        val serverLabel: String = "Server 1"
    ) : PlaybackSource

    data class Embed(
        val embedUrl: String
    ) : PlaybackSource

    data class Unsupported(
        val reason: String
    ) : PlaybackSource
}
