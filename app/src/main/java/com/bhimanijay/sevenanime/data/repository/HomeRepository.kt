package com.bhimanijay.sevenanime.data.repository

import android.util.Log
import com.bhimanijay.sevenanime.data.api.AniListApiService
import com.bhimanijay.sevenanime.data.api.AniListGraphQLRequest
import com.bhimanijay.sevenanime.data.api.AniListQueries
import com.bhimanijay.sevenanime.data.api.AniListRetrofitClient
import com.bhimanijay.sevenanime.data.api.ApiService
import com.bhimanijay.sevenanime.data.api.RetrofitClient
import com.bhimanijay.sevenanime.data.cache.AnimeCacheManager
import com.bhimanijay.sevenanime.data.local.SessionStore
import com.bhimanijay.sevenanime.data.mapper.AnimeMapper
import com.bhimanijay.sevenanime.data.model.Anime
import com.bhimanijay.sevenanime.data.model.ContinueWatchingItem
import com.bhimanijay.sevenanime.data.model.RecentAiredEpisodeDto
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import java.util.Calendar

data class HomeFeedBundle(
    val spotlight: List<Anime>,
    val trending: List<Anime>,
    val popular: List<Anime>,
    val airing: List<Anime>,
    val topRated: List<Anime>,
    val movies: List<Anime>,
    val upcoming: List<Anime>,
    val recentAiring: List<RecentAiredEpisodeDto>
)

class HomeRepository(
    private val apiService: ApiService = RetrofitClient.api,
    private val aniListApi: AniListApiService = AniListRetrofitClient.api
) {

    companion object {
        private const val TAG = "HomeRepository"
        private const val FEED_CACHE_TTL_MS = 15 * 60 * 1000L

        @Volatile
        private var cachedBundle: HomeFeedBundle? = null

        @Volatile
        private var cachedAtMs: Long = 0L

        fun clearFeedCache() {
            cachedBundle = null
            cachedAtMs = 0L
        }
    }

    suspend fun getHomeFeedBundle(forceRefresh: Boolean = false): Result<HomeFeedBundle> = coroutineScope {
        val now = System.currentTimeMillis()
        val warm = cachedBundle
        if (!forceRefresh && warm != null && (now - cachedAtMs) <= FEED_CACHE_TTL_MS && warm.trending.isNotEmpty()) {
            return@coroutineScope Result.success(warm)
        }

        val (season, year) = currentSeasonAndYear()

        // Non-blocking recent-airing enrichment from 7anime-backend
        val recentDeferred = async {
            try {
                val resp = apiService.getRecentAiring(1, 12)
                if (resp.isSuccessful && resp.body()?.isSuccess == true) {
                    resp.body()?.data.orEmpty()
                } else {
                    safeLogW("getRecentAiring non-success HTTP ${resp.code()} err=${resp.body()?.error}")
                    emptyList()
                }
            } catch (e: Exception) {
                safeLogE("getRecentAiring failed: ${e.message}", e)
                emptyList()
            }
        }

        // Primary Source (matching E:\7ANIME_NEW HomePage.tsx): Direct batched AniList GraphQL
        val anilistFeed = fetchFromAniList(season, year)
        val recentFromBackend = recentDeferred.await()

        if (anilistFeed != null && (anilistFeed.trending.isNotEmpty() || anilistFeed.popular.isNotEmpty())) {
            val resolvedRecent = recentFromBackend.ifEmpty { buildFallbackRecentAiring(anilistFeed.airing) }
            val bundle = anilistFeed.copy(recentAiring = resolvedRecent)
            cachedBundle = bundle
            cachedAtMs = System.currentTimeMillis()
            return@coroutineScope Result.success(bundle)
        }

        // Secondary Source: 7anime-backend /api/anime/feed (only accepted if non-empty!)
        val backendFeed = fetchFromBackendFeed(season, year)
        if (backendFeed != null && (backendFeed.trending.isNotEmpty() || backendFeed.popular.isNotEmpty())) {
            val resolvedRecent = recentFromBackend.ifEmpty { buildFallbackRecentAiring(backendFeed.airing) }
            val bundle = backendFeed.copy(recentAiring = resolvedRecent)
            cachedBundle = bundle
            cachedAtMs = System.currentTimeMillis()
            return@coroutineScope Result.success(bundle)
        }

        // Tertiary Fallback: single trending page from backend or AniList
        val trendingFallback = getTrendingAnime(1, 20).getOrElse {
            fetchAniListTrendingFallback()
        }
        if (trendingFallback.isNotEmpty()) {
            val fallbackBundle = HomeFeedBundle(
                spotlight = trendingFallback.take(10),
                trending = trendingFallback,
                popular = trendingFallback,
                airing = trendingFallback.filter { it.status == "Airing" }.ifEmpty { trendingFallback },
                topRated = trendingFallback,
                movies = trendingFallback.filter { it.type.equals("Movie", true) },
                upcoming = emptyList(),
                recentAiring = recentFromBackend.ifEmpty { buildFallbackRecentAiring(trendingFallback) }
            )
            cachedBundle = fallbackBundle
            cachedAtMs = System.currentTimeMillis()
            Result.success(fallbackBundle)
        } else {
            val msg = "Unable to load anime catalog from AniList or 7Anime backend. Check your internet connection."
            safeLogE(msg)
            Result.failure(Exception(msg))
        }
    }

    private suspend fun fetchFromAniList(season: String, year: Int): HomeFeedBundle? {
        return try {
            val request = AniListGraphQLRequest(
                query = AniListQueries.HOMEPAGE_FEED,
                variables = mapOf("season" to season, "seasonYear" to year)
            )
            val response = aniListApi.getHomepageFeed(request)
            if (!response.isSuccessful) {
                safeLogE("AniList HOMEPAGE_FEED HTTP ${response.code()}: ${response.errorBody()?.string()?.take(240)}")
                return null
            }
            val body = response.body()
            val errors = body?.errors
            if (!errors.isNullOrEmpty()) {
                safeLogW("AniList HOMEPAGE_FEED GraphQL errors: ${errors.joinToString { it.message.orEmpty() }}")
            }
            val data = body?.data
            if (data == null) {
                safeLogE("AniList HOMEPAGE_FEED returned null data")
                return null
            }

            val spotlight = data.spotlight?.media.orEmpty().map { AnimeMapper.mapAniListAnime(it) }
            val trending = data.trending?.media.orEmpty().map { AnimeMapper.mapAniListAnime(it) }
            val popular = data.popular?.media.orEmpty().map { AnimeMapper.mapAniListAnime(it) }
            val airing = data.airing?.media.orEmpty().map { AnimeMapper.mapAniListAnime(it) }
            val topRated = data.topRated?.media.orEmpty().map { AnimeMapper.mapAniListAnime(it) }
            val movies = data.movies?.media.orEmpty().map { AnimeMapper.mapAniListAnime(it) }
            val upcoming = data.upcoming?.media.orEmpty().map { AnimeMapper.mapAniListAnime(it) }

            HomeFeedBundle(
                spotlight = spotlight.ifEmpty { trending.take(10) },
                trending = trending,
                popular = popular,
                airing = airing,
                topRated = topRated,
                movies = movies,
                upcoming = upcoming,
                recentAiring = emptyList()
            )
        } catch (e: Exception) {
            safeLogE("AniList HOMEPAGE_FEED failed: ${e.message}", e)
            null
        }
    }

    private suspend fun fetchFromBackendFeed(season: String, year: Int): HomeFeedBundle? {
        return try {
            val response = apiService.getHomepageFeed(season, year)
            if (!response.isSuccessful) {
                safeLogE("Backend /api/anime/feed HTTP ${response.code()}: ${response.errorBody()?.string()?.take(240)}")
                return null
            }
            val dto = response.body()?.takeIf { it.isSuccess }?.data
            if (dto == null) {
                safeLogE("Backend /api/anime/feed returned unsuccessful/null body")
                return null
            }

            val spotlight = dto.spotlight.orEmpty().map { AnimeMapper.mapFeedMedia(it) }
            val trending = dto.trending.orEmpty().map { AnimeMapper.mapFeedMedia(it) }
            val popular = dto.popular.orEmpty().map { AnimeMapper.mapFeedMedia(it) }
            val airing = dto.airing.orEmpty().map { AnimeMapper.mapFeedMedia(it) }
            val topRated = dto.topRated.orEmpty().map { AnimeMapper.mapFeedMedia(it) }
            val movies = dto.movies.orEmpty().map { AnimeMapper.mapFeedMedia(it) }
            val upcoming = dto.upcoming.orEmpty().map { AnimeMapper.mapFeedMedia(it) }

            if (spotlight.isEmpty() && trending.isEmpty() && popular.isEmpty()) {
                safeLogW("Backend /api/anime/feed returned empty lists (worker upstream cache/rate-limit); falling back.")
                return null
            }

            HomeFeedBundle(
                spotlight = spotlight.ifEmpty { trending.take(10) },
                trending = trending,
                popular = popular,
                airing = airing,
                topRated = topRated,
                movies = movies,
                upcoming = upcoming,
                recentAiring = emptyList()
            )
        } catch (e: Exception) {
            safeLogE("Backend /api/anime/feed failed: ${e.message}", e)
            null
        }
    }

    private suspend fun fetchAniListTrendingFallback(): List<Anime> {
        return try {
            val req = AniListGraphQLRequest(
                query = AniListQueries.TRENDING_ANIME,
                variables = mapOf("page" to 1, "perPage" to 20)
            )
            val resp = aniListApi.getTrendingAnime(req)
            if (resp.isSuccessful) {
                resp.body()?.data?.Page?.media.orEmpty().map { AnimeMapper.mapAniListAnime(it) }
            } else {
                safeLogE("AniList TRENDING_ANIME fallback HTTP ${resp.code()}")
                emptyList()
            }
        } catch (e: Exception) {
            safeLogE("AniList TRENDING_ANIME fallback failed: ${e.message}", e)
            emptyList()
        }
    }

    private fun buildFallbackRecentAiring(airingList: List<Anime>): List<RecentAiredEpisodeDto> {
        return airingList.take(12).mapIndexed { index, anime ->
            RecentAiredEpisodeDto(
                id = (anime.anilistId.toLong() * 1000L) + index,
                anilistId = anime.anilistId,
                routeId = anime.routeId,
                title = anime.title,
                episode = (anime.availableEpisodes ?: anime.subEpisodes ?: 1).coerceAtLeast(1),
                airingAt = anime.nextAiringAt ?: 0L,
                timeAgoText = "Recently",
                thumbnail = anime.banner ?: anime.poster,
                poster = anime.poster,
                duration = anime.duration ?: "24m",
                hasSub = true,
                hasDub = (anime.dubEpisodes ?: 0) > 0
            )
        }
    }

    suspend fun getTrendingAnime(page: Int = 1, perPage: Int = 20): Result<List<Anime>> {
        return AnimeCacheManager.getOrFetchList("trending_${page}_${perPage}") {
            try {
                val response = apiService.getTrendingAnime(page, perPage.coerceAtMost(30))
                if (response.isSuccessful && response.body()?.isSuccess == true) {
                    val mapped = response.body()?.data.orEmpty().map { AnimeMapper.mapResolvedAnime(it) }
                    if (mapped.isNotEmpty()) return@getOrFetchList Result.success(mapped)
                }
                safeLogW("Backend /api/anime/trending returned empty or HTTP ${response.code()}; trying AniList.")
                val aniFallback = fetchAniListTrendingFallback()
                if (aniFallback.isNotEmpty()) {
                    Result.success(aniFallback)
                } else {
                    Result.failure(Exception("Backend HTTP ${response.code()}"))
                }
            } catch (e: Exception) {
                safeLogE("getTrendingAnime failed: ${e.message}", e)
                val aniFallback = fetchAniListTrendingFallback()
                if (aniFallback.isNotEmpty()) Result.success(aniFallback) else Result.failure(e)
            }
        }
    }

    suspend fun getContinueWatching(): Result<List<ContinueWatchingItem>> {
        SessionStore.refreshWatchHistory()
        return Result.success(SessionStore.continueWatching.value)
    }

    suspend fun getAnimeDetails(anilistId: Int): Result<Anime> = coroutineScope {
        AnimeCacheManager.getOrFetchAnime(anilistId) { id ->
            try {
                val animeDeferred = async { runCatching { apiService.getAnime(id) }.getOrNull() }
                val episodesDeferred = async { runCatching { apiService.getAnimeEpisodes(id) }.getOrNull() }
                val aniListDeferred = async {
                    try {
                        val req = AniListGraphQLRequest(
                            query = AniListQueries.ANIME_DETAILS,
                            variables = mapOf("id" to id)
                        )
                        val resp = aniListApi.getAnimeDetails(req)
                        if (resp.isSuccessful) resp.body()?.data?.Media else null
                    } catch (e: Exception) {
                        safeLogW("AniList ANIME_DETAILS($id) fallback failed: ${e.message}")
                        null
                    }
                }
                val logoDeferred = async { runCatching { TitleLogoResolver.resolveLogo(id) }.getOrNull() }

                val response = animeDeferred.await()
                val aniDto = aniListDeferred.await()

                val backendAnime = if (response?.isSuccessful == true && response.body()?.isSuccess == true && response.body()?.data != null) {
                    AnimeMapper.mapResolvedAnime(response.body()!!.data!!)
                } else {
                    if (response != null && !response.isSuccessful) {
                        safeLogW("Backend /api/anime/$id HTTP ${response.code()}; using AniList fallback.")
                    }
                    null
                }

                val anilistAnime = aniDto?.let { AnimeMapper.mapAniListAnime(it) }
                var anime = backendAnime ?: anilistAnime
                    ?: return@getOrFetchAnime Result.failure(
                        Exception("Unable to load anime details (HTTP ${response?.code() ?: 0})")
                    )

                val epCat = episodesDeferred.await()
                val verifiedEpisodes = if (epCat?.isSuccessful == true && epCat.body()?.isSuccess == true) {
                    epCat.body()?.data?.episodes.orEmpty()
                } else {
                    emptyList()
                }

                val epCatalogue = epCat?.body()?.data
                val knownTotal = maxOf(
                    epCatalogue?.totalAnnouncedEpisodes ?: 0,
                    epCatalogue?.airedEpisodeCount ?: 0,
                    backendAnime?.totalEpisodes ?: 0,
                    anilistAnime?.totalEpisodes ?: 0,
                    anilistAnime?.availableEpisodes ?: 0,
                    verifiedEpisodes.size
                ).coerceAtLeast(1)

                val mappedEpisodes = if (verifiedEpisodes.isNotEmpty()) {
                    AnimeMapper.mapVerifiedEpisodes(id, verifiedEpisodes)
                } else {
                    AnimeMapper.generateFallbackEpisodes(id, knownTotal)
                }

                val resolvedLogo = logoDeferred.await() ?: anime.logoUrl
                anime = anime.copy(
                    logoUrl = resolvedLogo,
                    malId = anime.malId ?: anilistAnime?.malId,
                    genres = anime.genres?.takeIf { it.isNotEmpty() } ?: anilistAnime?.genres,
                    rating = anime.rating ?: anilistAnime?.rating,
                    year = anime.year ?: anilistAnime?.year,
                    poster = anime.poster?.takeIf { it.isNotBlank() } ?: anilistAnime?.poster,
                    cover = anime.cover?.takeIf { it.isNotBlank() } ?: anilistAnime?.cover,
                    banner = anime.banner?.takeIf { it.isNotBlank() } ?: anilistAnime?.banner,
                    totalEpisodes = maxOf(knownTotal, mappedEpisodes.size),
                    availableEpisodes = epCatalogue?.airedEpisodeCount
                        ?: anime.availableEpisodes
                        ?: anilistAnime?.availableEpisodes
                        ?: mappedEpisodes.size,
                    episodes = mappedEpisodes
                )
                Result.success(anime)
            } catch (e: Exception) {
                safeLogE("getAnimeDetails($id) failed: ${e.message}", e)
                Result.failure(e)
            }
        }
    }

    private fun currentSeasonAndYear(): Pair<String, Int> {
        val cal = Calendar.getInstance()
        val month = cal.get(Calendar.MONTH)
        val year = cal.get(Calendar.YEAR)
        val season = when {
            month < 3 -> "WINTER"
            month < 6 -> "SPRING"
            month < 9 -> "SUMMER"
            else -> "FALL"
        }
        return season to year
    }

    private fun safeLogE(msg: String, tr: Throwable? = null) {
        try {
            if (tr != null) Log.e(TAG, msg, tr) else Log.e(TAG, msg)
        } catch (_: Throwable) {
            System.err.println("$TAG ERROR: $msg")
        }
    }

    private fun safeLogW(msg: String) {
        try {
            Log.w(TAG, msg)
        } catch (_: Throwable) {
            System.err.println("$TAG WARN: $msg")
        }
    }
}
