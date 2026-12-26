package com.bhimanijay.sevenanime.data.repository

import com.bhimanijay.sevenanime.data.api.ApiService
import com.bhimanijay.sevenanime.data.api.RetrofitClient
import com.bhimanijay.sevenanime.data.cache.AnimeCacheManager
import com.bhimanijay.sevenanime.data.mapper.AnimeMapper
import com.bhimanijay.sevenanime.data.model.Anime

class AnimeRepository(
    private val apiService: ApiService = RetrofitClient.api
) {

    suspend fun getAnime(anilistId: Int): Result<Anime> {
        if (anilistId <= 0) {
            return Result.failure(IllegalArgumentException("Invalid AniList ID."))
        }
        return HomeRepository(apiService).getAnimeDetails(anilistId)
    }

    suspend fun getTrendingAnime(page: Int = 1, perPage: Int = 20): Result<List<Anime>> {
        val safePage = page.coerceAtLeast(1)
        val safePerPage = perPage.coerceIn(1, 30)

        return AnimeCacheManager.getOrFetchList("trending_${safePage}_${safePerPage}") {
            try {
                val response = apiService.getTrendingAnime(safePage, safePerPage)
                if (!response.isSuccessful) {
                    return@getOrFetchList Result.failure(Exception("Backend HTTP ${response.code()}"))
                }
                val body = response.body()
                if (body?.isSuccess != true || body.data == null) {
                    return@getOrFetchList Result.failure(Exception("Backend error"))
                }
                Result.success(body.data.map { AnimeMapper.mapResolvedAnime(it) })
            } catch (error: Exception) {
                Result.failure(error)
            }
        }
    }
}
