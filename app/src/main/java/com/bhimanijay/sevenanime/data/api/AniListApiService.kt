package com.bhimanijay.sevenanime.data.api

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface AniListApiService {

    @POST(".")
    suspend fun getTrendingAnime(
        @Body request: AniListGraphQLRequest
    ): Response<AniListGraphQLResponse>

    @POST(".")
    suspend fun getPopularAnime(
        @Body request: AniListGraphQLRequest
    ): Response<AniListGraphQLResponse>

    @POST(".")
    suspend fun getUpcomingAnime(
        @Body request: AniListGraphQLRequest
    ): Response<AniListGraphQLResponse>

    @POST(".")
    suspend fun searchAnime(
        @Body request: AniListGraphQLRequest
    ): Response<AniListGraphQLResponse>

    @POST(".")
    suspend fun browseAnime(
        @Body request: AniListGraphQLRequest
    ): Response<AniListGraphQLResponse>

    @POST(".")
    suspend fun getAiringSchedule(
        @Body request: AniListGraphQLRequest
    ): Response<AniListScheduleGraphQLResponse>

    @POST(".")
    suspend fun getAnimeDetails(
        @Body request: AniListGraphQLRequest
    ): Response<AniListDetailsGraphQLResponse>

    @POST(".")
    suspend fun getHomepageFeed(
        @Body request: AniListGraphQLRequest
    ): Response<AniListHomepageFeedResponse>
}

data class AniListGraphQLRequest(
    val query: String,
    val variables: Map<String, Any?>
)

data class AniListQueryVariables(
    val page: Int,
    val perPage: Int
)

typealias AniListTrendingVariables = AniListQueryVariables

data class AniListGraphQLResponse(
    val data: AniListGraphQLData?,
    val errors: List<AniListGraphQLError>?
)

data class AniListScheduleGraphQLResponse(
    val data: AniListScheduleData?,
    val errors: List<AniListGraphQLError>?
)

data class AniListDetailsGraphQLResponse(
    val data: AniListDetailsData?,
    val errors: List<AniListGraphQLError>?
)

data class AniListHomepageFeedResponse(
    val data: AniListHomepageFeedData?,
    val errors: List<AniListGraphQLError>?
)

data class AniListHomepageFeedData(
    val spotlight: AniListPage?,
    val trending: AniListPage?,
    val popular: AniListPage?,
    val airing: AniListPage?,
    val topRated: AniListPage?,
    val seasonal: AniListPage?,
    val movies: AniListPage?,
    val upcoming: AniListPage?
)

data class AniListGraphQLData(
    val Page: AniListPage?
)

data class AniListScheduleData(
    val Page: AniListSchedulePage?
)

data class AniListDetailsData(
    val Media: AniListAnimeDto?
)

data class AniListGraphQLError(
    val message: String?,
    val status: Int?
)

data class AniListPageInfoDto(
    val total: Int? = null,
    val perPage: Int? = null,
    val currentPage: Int? = null,
    val lastPage: Int? = null,
    val hasNextPage: Boolean? = null
)

data class AniListPage(
    val pageInfo: AniListPageInfoDto? = null,
    val media: List<AniListAnimeDto>?
)

data class AniListSchedulePage(
    val pageInfo: AniListPageInfoDto? = null,
    val airingSchedules: List<AniListAiringScheduleItem>?
)

data class AniListAiringScheduleItem(
    val id: Int,
    val airingAt: Long,
    val episode: Int,
    val timeUntilAiring: Long?,
    val media: AniListAnimeDto?
)

data class AniListAnimeDto(
    val id: Int,
    val idMal: Int?,
    val title: AniListTitleDto,
    val coverImage: AniListCoverImageDto?,
    val bannerImage: String?,
    val description: String?,
    val status: String?,
    val averageScore: Int?,
    val episodes: Int?,
    val duration: Int?,
    val genres: List<String>?,
    val format: String?,
    val seasonYear: Int?,
    val source: String?,
    val nextAiringEpisode: AniListNextAiringEpisodeDto?,
    val studios: AniListStudiosDto?
)

data class AniListTitleDto(
    val romaji: String?,
    val english: String?,
    val native: String?
)

data class AniListCoverImageDto(
    val medium: String?,
    val large: String?,
    val extraLarge: String?
)

data class AniListNextAiringEpisodeDto(
    val airingAt: Long? = null,
    val episode: Int?
)

data class AniListStudiosDto(
    val nodes: List<AniListStudioNodeDto>?
)

data class AniListStudioNodeDto(
    val name: String?
)

object AniListQueries {

    private const val MEDIA_FIELDS = """
        id
        idMal
        title { romaji english native }
        coverImage { medium large extraLarge }
        bannerImage
        description(asHtml: false)
        status
        averageScore
        episodes
        duration
        genres
        format
        seasonYear
        source
        nextAiringEpisode { airingAt episode }
        studios(isMain: true) { nodes { name } }
    """

    const val BROWSE_ANIME = """
        query BrowseAnime(
            ${'$'}page: Int,
            ${'$'}perPage: Int,
            ${'$'}search: String,
            ${'$'}id_in: [Int],
            ${'$'}genre_in: [String],
            ${'$'}format: MediaFormat,
            ${'$'}status: MediaStatus,
            ${'$'}season: MediaSeason,
            ${'$'}seasonYear: Int,
            ${'$'}sort: [MediaSort]
        ) {
            Page(page: ${'$'}page, perPage: ${'$'}perPage) {
                pageInfo {
                    total
                    perPage
                    currentPage
                    lastPage
                    hasNextPage
                }
                media(
                    type: ANIME,
                    search: ${'$'}search,
                    id_in: ${'$'}id_in,
                    genre_in: ${'$'}genre_in,
                    format: ${'$'}format,
                    status: ${'$'}status,
                    season: ${'$'}season,
                    seasonYear: ${'$'}seasonYear,
                    sort: ${'$'}sort,
                    isAdult: false
                ) {
                    $MEDIA_FIELDS
                }
            }
        }
    """

    const val TRENDING_ANIME = """
        query TrendingAnime(${'$'}page: Int, ${'$'}perPage: Int) {
            Page(page: ${'$'}page, perPage: ${'$'}perPage) {
                media(type: ANIME, sort: TRENDING_DESC, isAdult: false) {
                    $MEDIA_FIELDS
                }
            }
        }
    """

    const val POPULAR_ANIME = """
        query PopularAnime(${'$'}page: Int, ${'$'}perPage: Int) {
            Page(page: ${'$'}page, perPage: ${'$'}perPage) {
                media(type: ANIME, sort: SCORE_DESC, isAdult: false) {
                    $MEDIA_FIELDS
                }
            }
        }
    """

    const val UPCOMING_ANIME = """
        query UpcomingAnime(${'$'}page: Int, ${'$'}perPage: Int) {
            Page(page: ${'$'}page, perPage: ${'$'}perPage) {
                media(type: ANIME, status: NOT_YET_RELEASED, sort: POPULARITY_DESC, isAdult: false) {
                    $MEDIA_FIELDS
                }
            }
        }
    """

    const val SEARCH_ANIME = """
        query SearchAnime(${'$'}search: String, ${'$'}page: Int, ${'$'}perPage: Int) {
            Page(page: ${'$'}page, perPage: ${'$'}perPage) {
                media(search: ${'$'}search, type: ANIME, sort: SEARCH_MATCH, isAdult: false) {
                    $MEDIA_FIELDS
                }
            }
        }
    """

    const val AIRING_SCHEDULE = """
        query AiringSchedule(${'$'}airingAtGreater: Int, ${'$'}airingAtLesser: Int, ${'$'}page: Int, ${'$'}perPage: Int) {
            Page(page: ${'$'}page, perPage: ${'$'}perPage) {
                pageInfo {
                    total
                    perPage
                    currentPage
                    lastPage
                    hasNextPage
                }
                airingSchedules(airingAt_greater: ${'$'}airingAtGreater, airingAt_lesser: ${'$'}airingAtLesser, sort: TIME) {
                    id
                    airingAt
                    episode
                    timeUntilAiring
                    media {
                        $MEDIA_FIELDS
                    }
                }
            }
        }
    """

    const val RECENT_AIRING_EPISODES = """
        query RecentAiringEpisodes(${'$'}airingAtGreater: Int, ${'$'}airingAtLesser: Int, ${'$'}page: Int, ${'$'}perPage: Int) {
            Page(page: ${'$'}page, perPage: ${'$'}perPage) {
                airingSchedules(airingAt_greater: ${'$'}airingAtGreater, airingAt_lesser: ${'$'}airingAtLesser, sort: TIME_DESC) {
                    id
                    airingAt
                    episode
                    timeUntilAiring
                    media {
                        $MEDIA_FIELDS
                    }
                }
            }
        }
    """

    const val ANIME_DETAILS = """
        query AnimeDetails(${'$'}id: Int!) {
            Media(id: ${'$'}id, type: ANIME) {
                $MEDIA_FIELDS
            }
        }
    """

    const val HOMEPAGE_FEED = """
        query GetHomepageSections(${'$'}season: MediaSeason, ${'$'}seasonYear: Int) {
            spotlight: Page(page: 1, perPage: 10) {
                media(type: ANIME, sort: [TRENDING_DESC, POPULARITY_DESC], isAdult: false) {
                    $MEDIA_FIELDS
                }
            }
            trending: Page(page: 1, perPage: 18) {
                media(type: ANIME, sort: [TRENDING_DESC], isAdult: false) {
                    $MEDIA_FIELDS
                }
            }
            popular: Page(page: 1, perPage: 18) {
                media(type: ANIME, sort: [POPULARITY_DESC], isAdult: false) {
                    $MEDIA_FIELDS
                }
            }
            airing: Page(page: 1, perPage: 18) {
                media(type: ANIME, status: RELEASING, sort: [POPULARITY_DESC], isAdult: false) {
                    $MEDIA_FIELDS
                }
            }
            topRated: Page(page: 1, perPage: 18) {
                media(type: ANIME, sort: [SCORE_DESC], isAdult: false) {
                    $MEDIA_FIELDS
                }
            }
            seasonal: Page(page: 1, perPage: 18) {
                media(type: ANIME, season: ${'$'}season, seasonYear: ${'$'}seasonYear, sort: [POPULARITY_DESC], isAdult: false) {
                    $MEDIA_FIELDS
                }
            }
            movies: Page(page: 1, perPage: 18) {
                media(type: ANIME, format: MOVIE, sort: [POPULARITY_DESC], isAdult: false) {
                    $MEDIA_FIELDS
                }
            }
            upcoming: Page(page: 1, perPage: 18) {
                media(type: ANIME, status: NOT_YET_RELEASED, sort: [POPULARITY_DESC], isAdult: false) {
                    $MEDIA_FIELDS
                }
            }
        }
    """
}
