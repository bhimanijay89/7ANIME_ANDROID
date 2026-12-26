package com.bhimanijay.sevenanime.data.repository

import com.bhimanijay.sevenanime.data.api.AniListAiringScheduleItem
import com.bhimanijay.sevenanime.data.api.AniListAnimeDto
import com.bhimanijay.sevenanime.data.api.AniListApiService
import com.bhimanijay.sevenanime.data.api.AniListCoverImageDto
import com.bhimanijay.sevenanime.data.api.AniListDetailsData
import com.bhimanijay.sevenanime.data.api.AniListDetailsGraphQLResponse
import com.bhimanijay.sevenanime.data.api.AniListGraphQLData
import com.bhimanijay.sevenanime.data.api.AniListGraphQLResponse
import com.bhimanijay.sevenanime.data.api.AniListPage
import com.bhimanijay.sevenanime.data.api.AniListScheduleData
import com.bhimanijay.sevenanime.data.api.AniListScheduleGraphQLResponse
import com.bhimanijay.sevenanime.data.api.AniListSchedulePage
import com.bhimanijay.sevenanime.data.api.AniListTitleDto
import com.bhimanijay.sevenanime.data.api.ApiService
import com.bhimanijay.sevenanime.data.cache.AnimeCacheManager
import com.bhimanijay.sevenanime.data.model.AnimeSearchResultDto
import com.bhimanijay.sevenanime.data.model.ApiResponse
import com.bhimanijay.sevenanime.data.model.WeeklyScheduleResponseDto
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.lang.reflect.Proxy

class SearchAndScheduleRepositoryTest {

    @Before
    fun clearCaches() = runBlocking {
        AnimeCacheManager.clear()
    }

    private fun sampleAniListMedia(id: Int, title: String, episodes: Int = 24) = AniListAnimeDto(
        id = id,
        idMal = id,
        title = AniListTitleDto(romaji = title, english = title, native = title),
        coverImage = AniListCoverImageDto("m.jpg", "l.jpg", "xl.jpg"),
        bannerImage = "banner.jpg",
        description = "Synopsis",
        status = "FINISHED",
        averageScore = 84,
        episodes = episodes,
        duration = 24,
        genres = listOf("Action", "Adventure"),
        format = "TV",
        seasonYear = 2017,
        source = "MANGA",
        nextAiringEpisode = null,
        studios = null
    )

    @Test
    fun searchAnime_returnsAniListResultsWhenBackendSearchEmpty() = runBlocking {
        val backend = Proxy.newProxyInstance(
            ApiService::class.java.classLoader,
            arrayOf(ApiService::class.java)
        ) { _, method, _ ->
            when (method.name) {
                "searchAnime" -> Response.success(
                    ApiResponse(
                        success = true,
                        data = AnimeSearchResultDto(items = emptyList(), total = 0, page = 1, hasMore = false)
                    )
                )
                else -> error("Unexpected ApiService call: ${method.name}")
            }
        } as ApiService

        val aniList = Proxy.newProxyInstance(
            AniListApiService::class.java.classLoader,
            arrayOf(AniListApiService::class.java)
        ) { _, method, _ ->
            when (method.name) {
                "searchAnime" -> Response.success(
                    AniListGraphQLResponse(
                        data = AniListGraphQLData(
                            Page = AniListPage(media = listOf(sampleAniListMedia(21, "One Piece", 1100)))
                        ),
                        errors = null
                    )
                )
                else -> error("Unexpected AniList call: ${method.name}")
            }
        } as AniListApiService

        val repo = SearchRepository(apiService = backend, aniListApi = aniList)
        val result = repo.searchAnime("One Piece")

        assertTrue(result.isSuccess)
        val items = result.getOrThrow()
        assertEquals(1, items.size)
        assertEquals("One Piece", items.first().title)
    }

    @Test
    fun getAiringSchedule_fallsBackToAniListWhenBackendEmpty() = runBlocking {
        val backend = Proxy.newProxyInstance(
            ApiService::class.java.classLoader,
            arrayOf(ApiService::class.java)
        ) { _, method, _ ->
            when (method.name) {
                "getWeeklySchedule" -> Response.success(
                    ApiResponse(
                        success = true,
                        data = WeeklyScheduleResponseDto(items = emptyList(), total = 0)
                    )
                )
                else -> error("Unexpected ApiService call: ${method.name}")
            }
        } as ApiService

        val fridayNoonSec = 1766750400L
        val aniList = Proxy.newProxyInstance(
            AniListApiService::class.java.classLoader,
            arrayOf(AniListApiService::class.java)
        ) { _, method, _ ->
            when (method.name) {
                "getAiringSchedule" -> Response.success(
                    AniListScheduleGraphQLResponse(
                        data = AniListScheduleData(
                            Page = AniListSchedulePage(
                                airingSchedules = listOf(
                                    AniListAiringScheduleItem(
                                        id = 5001,
                                        airingAt = fridayNoonSec,
                                        episode = 12,
                                        timeUntilAiring = 3600L,
                                        media = sampleAniListMedia(154587, "Frieren", 28)
                                    )
                                )
                            )
                        ),
                        errors = null
                    )
                )
                else -> error("Unexpected AniList call: ${method.name}")
            }
        } as AniListApiService

        val repo = ScheduleRepository(apiService = backend, aniListApi = aniList)
        val result = repo.getAiringSchedule(fridayNoonSec - 3600, fridayNoonSec + 86400)

        assertTrue(result.isSuccess)
        val items = result.getOrThrow()
        assertEquals(1, items.size)
        assertEquals("Frieren", items.first().anime.title)
        assertEquals(12, items.first().episode)
    }

    @Test
    fun getAnimeDetails_fallsBackToAniListAndPreservesFullEpisodeCount() = runBlocking {
        val errBody = "upstream error".toResponseBody("application/json".toMediaType())
        val backend = Proxy.newProxyInstance(
            ApiService::class.java.classLoader,
            arrayOf(ApiService::class.java)
        ) { _, method, _ ->
            when (method.name) {
                "getAnime" -> Response.error<Any>(500, errBody)
                "getAnimeEpisodes" -> Response.error<Any>(500, errBody)
                "getAnimeLogo" -> Response.error<Any>(404, errBody)
                else -> error("Unexpected ApiService call: ${method.name}")
            }
        } as ApiService

        val aniList = Proxy.newProxyInstance(
            AniListApiService::class.java.classLoader,
            arrayOf(AniListApiService::class.java)
        ) { _, method, _ ->
            when (method.name) {
                "getAnimeDetails" -> Response.success(
                    AniListDetailsGraphQLResponse(
                        data = AniListDetailsData(Media = sampleAniListMedia(97940, "Black Clover", 170)),
                        errors = null
                    )
                )
                else -> error("Unexpected AniList call: ${method.name}")
            }
        } as AniListApiService

        val repo = HomeRepository(apiService = backend, aniListApi = aniList)
        val result = repo.getAnimeDetails(97940)

        assertTrue(result.isSuccess)
        val anime = result.getOrThrow()
        assertEquals("Black Clover", anime.title)
        assertEquals(170, anime.totalEpisodes)
        assertEquals(170, anime.episodes?.size)
    }
}
