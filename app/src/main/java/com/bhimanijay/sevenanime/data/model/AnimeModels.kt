package com.bhimanijay.sevenanime.data.model

import com.google.gson.annotations.SerializedName

/**
 * Unified envelope returned by 7anime-backend (supports both `success` and legacy `ok` flags).
 */
data class ApiResponse<T>(
    val success: Boolean? = null,
    val ok: Boolean? = null,
    val data: T? = null,
    val error: String? = null,
    val errorCode: String? = null,
    val message: String? = null,
    val meta: ApiMeta? = null
) {
    val isSuccess: Boolean
        get() = success == true || ok == true
}

data class ApiMeta(
    val timestamp: String? = null,
    val requestId: String? = null,
    val cached: Boolean? = null
)

data class Anime(
    val id: String,
    val anilistId: Int,
    val title: String,
    val alternativeTitle: String? = null,
    val nativeTitle: String? = null,
    val poster: String? = null,
    val cover: String? = null,
    val banner: String? = null,
    val logoUrl: String? = null,
    val routeId: String? = null,
    val malId: Int? = null,
    val tmdbId: Int? = null,
    val mediaType: String? = null,
    val status: String? = null,
    val rating: Double? = null,
    val genres: List<String>? = null,
    val type: String? = null,
    val year: Int? = null,
    val synopsis: String? = null,
    val studio: String? = null,
    val source: String? = null,
    val duration: String? = null,
    val totalEpisodes: Int? = null,
    val availableEpisodes: Int? = null,
    val subEpisodes: Int? = null,
    val dubEpisodes: Int? = null,
    val nextAiringAt: Long? = null,
    val nextAiringEpisode: Int? = null,
    val episodes: List<AnimeEpisode>? = null
)

data class AnimeEpisode(
    val id: String,
    val number: Int,
    val title: String? = null,
    val japaneseTitle: String? = null,
    val overview: String? = null,
    val airDate: String? = null,
    val durationMinutes: Int? = null,
    val thumbnail: String? = null,
    val canonType: String? = null, // "canon", "mixed", "filler"
    val isFiller: Boolean = false,
    val isMixed: Boolean = false,
    val hasSub: Boolean = true,
    val hasDub: Boolean = false,
    val seasonNumber: Int? = null,
    val provider: EpisodeProvider? = null,
    val streams: Map<String, Any>? = null,
    val updatedAt: String? = null
)

data class EpisodeProvider(
    val name: String?,
    val episodeId: String?,
    val embedId: String?
)

// ── Backend Resolved DTOs (7anime-backend.bhimanijay89.workers.dev) ──────────────

data class ResolvedAnimeDto(
    val id: String,
    val routeId: String? = null,
    val externalIds: AnimeExternalIdsDto? = null,
    val titles: AnimeTitlesDto? = null,
    val description: String? = null,
    val format: String? = null,
    val status: String? = null,
    val season: String? = null,
    val seasonYear: Int? = null,
    val episodes: Int? = null,
    val duration: Int? = null,
    val genres: List<String>? = null,
    val studios: List<String>? = null,
    val ratings: AnimeRatingsDto? = null,
    val artwork: AnimeArtworkDto? = null,
    val nextAiringEpisode: NextAiringEpisodeDto? = null
)

data class AnimeExternalIdsDto(
    val anilistId: Int? = null,
    val malId: Int? = null,
    val tmdbId: Int? = null,
    val tvdbId: Int? = null,
    val mediaType: String? = null,
    val tmdbSeasonNumber: Int? = null,
    val imdbId: String? = null
)

data class AnimeTitlesDto(
    val romaji: String? = null,
    val english: String? = null,
    val native: String? = null,
    val synonyms: List<String>? = null
)

data class AnimeRatingsDto(
    val anilist: Double? = null,
    val mal: Double? = null,
    val tmdb: Double? = null,
    val imdb: Double? = null
)

data class AnimeArtworkDto(
    val poster: String? = null,
    val cover: String? = null,
    val backdrop: String? = null,
    val banner: String? = null,
    val logo: String? = null
)

data class NextAiringEpisodeDto(
    val airingAt: Long? = null,
    val timeUntilAiring: Long? = null,
    val episode: Int? = null
)

data class AnimeSearchResultDto(
    val items: List<ResolvedAnimeDto>? = null,
    val total: Int? = null,
    val page: Int? = null,
    val hasMore: Boolean? = null
)

data class AnimeLogoResultDto(
    val logoUrl: String? = null,
    val aspectRatio: Double? = null,
    val width: Int? = null,
    val height: Int? = null,
    val language: String? = null,
    val filePath: String? = null,
    val animeId: Int? = null,
    val provider: String? = null,
    val verificationStatus: String? = null
)

data class VerifiedEpisodeDto(
    val number: Int,
    val title: String? = null,
    val overview: String? = null,
    val airDate: String? = null,
    val duration: Int? = null,
    val thumbnail: String? = null,
    val canonType: String? = null,
    val isFiller: Boolean? = null,
    val isMixed: Boolean? = null,
    val classification: String? = null,
    val hasSub: Boolean? = null,
    val hasDub: Boolean? = null,
    val seasonNumber: Int? = null,
    val tmdbSeasonNumber: Int? = null
)

data class AnimeEpisodeCatalogueDto(
    val anilistId: Int,
    val totalAnnouncedEpisodes: Int? = null,
    val airedEpisodeCount: Int? = null,
    val completenessStatus: String? = null,
    val nextUpcomingEpisode: NextAiringEpisodeDto? = null,
    val hasEpisodeList: Boolean? = null,
    val episodes: List<VerifiedEpisodeDto>? = null
)

data class RecentAiredEpisodeDto(
    val id: Long,
    val anilistId: Int,
    val routeId: String? = null,
    val title: String,
    val episode: Int,
    val seasonNumber: Int? = null,
    val airingAt: Long,
    val timeAgoText: String? = null,
    val thumbnail: String? = null,
    val poster: String? = null,
    val duration: String? = null,
    val hasSub: Boolean = true,
    val hasDub: Boolean = false
)

data class EpisodeNotificationDto(
    val id: String,
    val anilistId: Int,
    val seasonNumber: Int = 1,
    val episodeNumber: Int,
    val animeTitle: String,
    val routeId: String? = null,
    val episodeTitle: String? = null,
    val posterUrl: String? = null,
    val thumbnailUrl: String? = null,
    val airingAt: Long = 0L,
    val availableAt: String? = null,
    val createdAt: String? = null
)

data class WeeklyScheduleResponseDto(
    val start: Long? = null,
    val end: Long? = null,
    val timezone: String? = null,
    val items: List<WeeklyScheduleItemDto>? = null,
    val total: Int? = null
)

data class WeeklyScheduleItemDto(
    val id: Int,
    val anilistId: Int,
    val malId: Int? = null,
    val routeId: String? = null,
    val title: String,
    val romajiTitle: String? = null,
    val nativeTitle: String? = null,
    val episode: Int,
    val airingAt: Long,
    val timeUntilAiring: Long? = null,
    val status: String? = null,
    val poster: String? = null,
    val banner: String? = null,
    val format: String? = null,
    val genres: List<String>? = null,
    val score: Double? = null,
    val totalEpisodes: Int? = null
)

data class AnimeLikeStateDto(
    val animeId: Int,
    val likeCount: Int = 0,
    val userLiked: Boolean = false
)

data class HomepageFeedMediaDto(
    val id: Int,
    val idMal: Int? = null,
    val title: AnimeTitlesDto? = null,
    val format: String? = null,
    val status: String? = null,
    val season: String? = null,
    val seasonYear: Int? = null,
    val episodes: Int? = null,
    val duration: Int? = null,
    val averageScore: Int? = null,
    val genres: List<String>? = null,
    val description: String? = null,
    val bannerImage: String? = null,
    val coverImage: HomepageCoverImageDto? = null,
    val studios: HomepageStudiosDto? = null,
    val nextAiringEpisode: NextAiringEpisodeDto? = null
)

data class HomepageCoverImageDto(
    val extraLarge: String? = null,
    val large: String? = null,
    val medium: String? = null
)

data class HomepageStudiosDto(
    val nodes: List<HomepageStudioNodeDto>? = null
)

data class HomepageStudioNodeDto(
    val name: String? = null
)

data class HomepageFeedDto(
    val spotlight: List<HomepageFeedMediaDto>? = null,
    val trending: List<HomepageFeedMediaDto>? = null,
    val popular: List<HomepageFeedMediaDto>? = null,
    val airing: List<HomepageFeedMediaDto>? = null,
    val topRated: List<HomepageFeedMediaDto>? = null,
    val seasonal: List<HomepageFeedMediaDto>? = null,
    val movies: List<HomepageFeedMediaDto>? = null,
    val upcoming: List<HomepageFeedMediaDto>? = null
)

fun String?.cleanHtmlDescription(): String? {
    if (this.isNullOrBlank()) return null
    return this
        .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
        .replace(Regex("</br>", RegexOption.IGNORE_CASE), "")
        .replace(Regex("<p\\s*/?>", RegexOption.IGNORE_CASE), "\n")
        .replace(Regex("</p>", RegexOption.IGNORE_CASE), "\n")
        .replace(Regex("<[^>]*>"), "")
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#039;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&nbsp;", " ")
        .replace(Regex("\n{3,}"), "\n\n")
        .trim()
        .ifEmpty { null }
}

val Anime.cleanSynopsis: String?
    get() = synopsis.cleanHtmlDescription()
