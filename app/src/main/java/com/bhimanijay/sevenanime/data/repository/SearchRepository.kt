package com.bhimanijay.sevenanime.data.repository

import android.util.Log
import com.bhimanijay.sevenanime.data.api.AniListApiService
import com.bhimanijay.sevenanime.data.api.AniListGraphQLRequest
import com.bhimanijay.sevenanime.data.api.AniListQueries
import com.bhimanijay.sevenanime.data.api.AniListRetrofitClient
import com.bhimanijay.sevenanime.data.api.ApiService
import com.bhimanijay.sevenanime.data.api.RetrofitClient
import com.bhimanijay.sevenanime.data.cache.AnimeCacheManager
import com.bhimanijay.sevenanime.data.mapper.AnimeMapper
import com.bhimanijay.sevenanime.data.model.Anime

data class BrowseQueryFilter(
    val query: String = "",
    val genre: String? = null,
    val format: String? = null,   // TV, MOVIE, OVA, ONA, SPECIAL
    val status: String? = null,   // RELEASING, FINISHED, NOT_YET_RELEASED
    val season: String? = null,   // WINTER, SPRING, SUMMER, FALL
    val year: Int? = null,
    val sort: String = "TRENDING_DESC",
    val page: Int = 1,
    val perPage: Int = 24
)

class SearchRepository(
    private val apiService: ApiService = RetrofitClient.api,
    private val aniListApi: AniListApiService = AniListRetrofitClient.api
) {

    companion object {
        private const val TAG = "SearchRepository"
    }

    suspend fun searchAnime(
        query: String,
        page: Int = 1,
        perPage: Int = 24
    ): Result<List<Anime>> {
        val trimmed = query.trim()
        if (trimmed.isBlank()) {
            return Result.success(emptyList())
        }

        val cacheKey = "search_${trimmed.lowercase()}_${page}_${perPage}"

        return AnimeCacheManager.getOrFetchList(cacheKey) {
            // 1. Primary (matching E:\7ANIME_NEW): Direct AniList GraphQL search
            val anilistResult = searchViaAniList(trimmed, page, perPage.coerceIn(1, 30))
            if (anilistResult.isSuccess && anilistResult.getOrNull()?.isNotEmpty() == true) {
                return@getOrFetchList anilistResult
            }

            // 2. Secondary: 7anime-backend /api/anime/search (only accept if non-empty)
            try {
                val response = apiService.searchAnime(trimmed, page, perPage.coerceAtMost(50))
                if (response.isSuccessful && response.body()?.isSuccess == true) {
                    val items = response.body()?.data?.items.orEmpty()
                        .map { AnimeMapper.mapResolvedAnime(it) }
                    if (items.isNotEmpty()) {
                        return@getOrFetchList Result.success(items)
                    }
                    safeLogW("Backend search returned 0 items for query='$trimmed'")
                } else {
                    safeLogE("Backend search HTTP ${response.code()} for query='$trimmed'")
                }
            } catch (e: Exception) {
                safeLogE("Backend search failed for query='$trimmed': ${e.message}", e)
            }

            // Preserve explicit AniList error if AniList itself failed, else return empty list cleanly
            if (anilistResult.isFailure) anilistResult else Result.success(emptyList())
        }
    }

    private suspend fun searchViaAniList(
        query: String,
        page: Int,
        perPage: Int
    ): Result<List<Anime>> {
        return try {
            val resp = aniListApi.searchAnime(
                AniListGraphQLRequest(
                    query = AniListQueries.SEARCH_ANIME,
                    variables = mapOf("search" to query, "page" to page, "perPage" to perPage)
                )
            )
            if (!resp.isSuccessful) {
                val msg = "AniList search HTTP ${resp.code()}"
                safeLogE(msg)
                return Result.failure(Exception(msg))
            }
            val mapped = resp.body()?.data?.Page?.media.orEmpty()
                .map { AnimeMapper.mapAniListAnime(it) }
            Result.success(mapped)
        } catch (e: Exception) {
            safeLogE("AniList search failed for query='$query': ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun browseAnime(filter: BrowseQueryFilter): Result<Pair<List<Anime>, Boolean>> {
        return try {
            val vars = mutableMapOf<String, Any?>(
                "page" to filter.page.coerceAtLeast(1),
                "perPage" to filter.perPage.coerceIn(1, 30),
                "sort" to listOf(filter.sort)
            )
            if (filter.query.isNotBlank()) vars["search"] = filter.query.trim()
            if (!filter.genre.isNullOrBlank()) vars["genre_in"] = listOf(filter.genre)
            if (!filter.format.isNullOrBlank()) vars["format"] = filter.format
            if (!filter.status.isNullOrBlank()) vars["status"] = filter.status
            if (!filter.season.isNullOrBlank()) vars["season"] = filter.season
            if (filter.year != null && filter.year > 1960) vars["seasonYear"] = filter.year

            val resp = aniListApi.browseAnime(
                AniListGraphQLRequest(AniListQueries.BROWSE_ANIME, vars)
            )
            if (!resp.isSuccessful) {
                safeLogE("AniList browse HTTP ${resp.code()}")
                return Result.failure(Exception("Browse HTTP ${resp.code()}"))
            }
            val page = resp.body()?.data?.Page
            val mapped = page?.media.orEmpty().map { AnimeMapper.mapAniListAnime(it) }
            val hasNext = page?.pageInfo?.hasNextPage == true
            Result.success(mapped to hasNext)
        } catch (e: Exception) {
            safeLogE("AniList browse failed: ${e.message}", e)
            if (filter.query.isNotBlank()) {
                searchAnime(filter.query, filter.page, filter.perPage).map { it to false }
            } else {
                Result.failure(e)
            }
        }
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
