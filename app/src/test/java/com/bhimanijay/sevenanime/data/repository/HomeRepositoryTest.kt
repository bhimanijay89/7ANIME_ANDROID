package com.bhimanijay.sevenanime.data.repository

import com.bhimanijay.sevenanime.data.api.AniListAnimeDto
import com.bhimanijay.sevenanime.data.api.AniListApiService
import com.bhimanijay.sevenanime.data.api.AniListCoverImageDto
import com.bhimanijay.sevenanime.data.api.AniListHomepageFeedData
import com.bhimanijay.sevenanime.data.api.AniListHomepageFeedResponse
import com.bhimanijay.sevenanime.data.api.AniListPage
import com.bhimanijay.sevenanime.data.api.AniListTitleDto
import com.bhimanijay.sevenanime.data.api.ApiService
import com.bhimanijay.sevenanime.data.model.ApiResponse
import com.bhimanijay.sevenanime.data.model.HomepageFeedDto
import com.bhimanijay.sevenanime.data.model.RecentAiredEpisodeDto
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.lang.reflect.Proxy

class HomeRepositoryTest {

    @Before
    fun clearCache() {
        HomeRepository.clearFeedCache()
    }

    @Test
    fun getHomeFeedBundle_usesDirectAniListFeedWhenBackendIsEmpty() = runBlocking {
        val sampleMedia = AniListAnimeDto(
            id = 21,
            idMal = 21,
            title = AniListTitleDto(romaji = "One Piece", english = "One Piece", native = "ONE PIECE"),
            coverImage = AniListCoverImageDto("m.jpg", "l.jpg", "xl.jpg"),
            bannerImage = "banner.jpg",
            description = "Pirates",
            status = "RELEASING",
            averageScore = 88,
            episodes = 1100,
            duration = 24,
            genres = listOf("Action", "Adventure"),
            format = "TV",
            seasonYear = 1999,
            source = "MANGA",
            nextAiringEpisode = null,
            studios = null
        )

        val fakeBackend = proxyApiService(
            feedResponse = Response.success(
                ApiResponse(
                    success = true,
                    data = HomepageFeedDto(
                        spotlight = emptyList(),
                        trending = emptyList(),
                        popular = emptyList(),
                        airing = emptyList(),
                        topRated = emptyList(),
                        seasonal = emptyList(),
                        movies = emptyList(),
                        upcoming = emptyList()
                    )
                )
            ),
            recentResponse = Response.success(ApiResponse(success = true, data = emptyList()))
        )

        val fakeAniList = proxyAniListService(
            feedResponse = Response.success(
                AniListHomepageFeedResponse(
                    data = AniListHomepageFeedData(
                        spotlight = AniListPage(media = listOf(sampleMedia)),
                        trending = AniListPage(media = listOf(sampleMedia)),
                        popular = AniListPage(media = listOf(sampleMedia)),
                        airing = AniListPage(media = listOf(sampleMedia)),
                        topRated = AniListPage(media = listOf(sampleMedia)),
                        seasonal = AniListPage(media = listOf(sampleMedia)),
                        movies = AniListPage(media = emptyList()),
                        upcoming = AniListPage(media = emptyList())
                    ),
                    errors = null
                )
            )
        )

        val repo = HomeRepository(apiService = fakeBackend, aniListApi = fakeAniList)
        val result = repo.getHomeFeedBundle(forceRefresh = true)

        assertTrue(result.isSuccess)
        val bundle = result.getOrThrow()
        assertEquals(1, bundle.spotlight.size)
        assertEquals(1, bundle.trending.size)
        assertEquals(1, bundle.popular.size)
        assertEquals("One Piece", bundle.spotlight.first().title)
        assertTrue(bundle.recentAiring.isNotEmpty())
    }

    @Test
    fun getHomeFeedBundle_doesNotAcceptEmptyFeedWhenAllSourcesEmpty() = runBlocking {
        val fakeBackend = proxyApiService(
            feedResponse = Response.success(
                ApiResponse(
                    success = true,
                    data = HomepageFeedDto(
                        spotlight = emptyList(),
                        trending = emptyList(),
                        popular = emptyList(),
                        airing = emptyList(),
                        topRated = emptyList(),
                        seasonal = emptyList(),
                        movies = emptyList(),
                        upcoming = emptyList()
                    )
                )
            ),
            recentResponse = Response.success(ApiResponse(success = true, data = emptyList()))
        )

        val fakeAniList = proxyAniListService(
            feedResponse = Response.error(500, "err".toResponseBody("application/json".toMediaType()))
        )

        val repo = HomeRepository(apiService = fakeBackend, aniListApi = fakeAniList)
        val result = repo.getHomeFeedBundle(forceRefresh = true)

        assertTrue(result.isFailure)
    }

    private fun proxyApiService(
        feedResponse: Response<ApiResponse<HomepageFeedDto>>,
        recentResponse: Response<ApiResponse<List<RecentAiredEpisodeDto>>>
    ): ApiService {
        return Proxy.newProxyInstance(
            ApiService::class.java.classLoader,
            arrayOf(ApiService::class.java)
        ) { _, method, _ ->
            when (method.name) {
                "getHomepageFeed" -> feedResponse
                "getRecentAiring" -> recentResponse
                "getTrendingAnime" -> Response.success(ApiResponse(success = true, data = emptyList<Any>()))
                else -> error("Unexpected ApiService call: ${method.name}")
            }
        } as ApiService
    }

    private fun proxyAniListService(
        feedResponse: Response<AniListHomepageFeedResponse>
    ): AniListApiService {
        return Proxy.newProxyInstance(
            AniListApiService::class.java.classLoader,
            arrayOf(AniListApiService::class.java)
        ) { _, method, _ ->
            when (method.name) {
                "getHomepageFeed" -> feedResponse
                "getTrendingAnime" -> Response.error<Any>(500, "err".toResponseBody("application/json".toMediaType()))
                else -> error("Unexpected AniListApiService call: ${method.name}")
            }
        } as AniListApiService
    }
}
