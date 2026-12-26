package com.bhimanijay.sevenanime.data.repository

import android.util.Log
import com.bhimanijay.sevenanime.data.api.AniListApiService
import com.bhimanijay.sevenanime.data.api.AniListGraphQLRequest
import com.bhimanijay.sevenanime.data.api.AniListQueries
import com.bhimanijay.sevenanime.data.api.AniListRetrofitClient
import com.bhimanijay.sevenanime.data.api.ApiService
import com.bhimanijay.sevenanime.data.api.RetrofitClient
import com.bhimanijay.sevenanime.data.mapper.AnimeMapper
import com.bhimanijay.sevenanime.data.model.Anime
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class ScheduleWeekday(val shortLabel: String, val fullName: String, val calendarDay: Int) {
    MONDAY("MON", "Monday", Calendar.MONDAY),
    TUESDAY("TUE", "Tuesday", Calendar.TUESDAY),
    WEDNESDAY("WED", "Wednesday", Calendar.WEDNESDAY),
    THURSDAY("THU", "Thursday", Calendar.THURSDAY),
    FRIDAY("FRI", "Friday", Calendar.FRIDAY),
    SATURDAY("SAT", "Saturday", Calendar.SATURDAY),
    SUNDAY("SUN", "Sunday", Calendar.SUNDAY);

    companion object {
        fun today(): ScheduleWeekday {
            val day = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
            return entries.firstOrNull { it.calendarDay == day } ?: MONDAY
        }

        fun fromCalendarDay(calendarDay: Int): ScheduleWeekday {
            return entries.firstOrNull { it.calendarDay == calendarDay } ?: MONDAY
        }
    }
}

data class ScheduleItem(
    val id: Int,
    val airingAt: Long,
    val episode: Int,
    val localTimeFormatted: String,
    val localDayOfWeek: String,
    val anime: Anime
)

class ScheduleRepository(
    private val apiService: ApiService = RetrofitClient.api,
    private val aniListApi: AniListApiService = AniListRetrofitClient.api
) {

    companion object {
        private const val TAG = "ScheduleRepository"
    }

    suspend fun getAiringSchedule(
        startUnix: Long,
        endUnix: Long,
        page: Int = 1,
        perPage: Int = 50
    ): Result<List<ScheduleItem>> {
        // 1. Primary (matching E:\7ANIME_NEW ScheduleService): Direct AniList GraphQL
        val anilistResult = fetchScheduleFromAniList(startUnix, endUnix, maxPages = 3)
        if (anilistResult.isSuccess && anilistResult.getOrNull()?.isNotEmpty() == true) {
            return anilistResult
        }

        // 2. Fallback: 7anime-backend /api/anime/schedule (only accepted if non-empty)
        try {
            val response = apiService.getWeeklySchedule(startUnix, endUnix, page, perPage.coerceAtMost(50))
            if (response.isSuccessful && response.body()?.isSuccess == true) {
                val itemsRaw = response.body()?.data?.items.orEmpty()
                if (itemsRaw.isNotEmpty()) {
                    val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
                    val cal = Calendar.getInstance()
                    val items = itemsRaw.map { dto ->
                        val anime = Anime(
                            id = dto.anilistId.toString(),
                            anilistId = dto.anilistId,
                            title = dto.title,
                            alternativeTitle = dto.romajiTitle,
                            nativeTitle = dto.nativeTitle,
                            poster = dto.poster,
                            cover = dto.banner ?: dto.poster,
                            banner = dto.banner ?: dto.poster,
                            routeId = dto.routeId,
                            malId = dto.malId,
                            rating = dto.score,
                            genres = dto.genres,
                            type = dto.format ?: "TV",
                            totalEpisodes = dto.totalEpisodes
                        )
                        val date = Date(dto.airingAt * 1000L)
                        cal.time = date
                        val weekday = ScheduleWeekday.fromCalendarDay(cal.get(Calendar.DAY_OF_WEEK))
                        ScheduleItem(
                            id = dto.id,
                            airingAt = dto.airingAt,
                            episode = dto.episode,
                            localTimeFormatted = timeFormat.format(date),
                            localDayOfWeek = weekday.name,
                            anime = anime
                        )
                    }
                    return Result.success(items)
                }
                safeLogW("Backend /api/anime/schedule returned 0 items.")
            } else {
                safeLogE("Backend /api/anime/schedule HTTP ${response.code()}")
            }
        } catch (e: Exception) {
            safeLogE("Backend /api/anime/schedule failed: ${e.message}", e)
        }

        return anilistResult
    }

    private suspend fun fetchScheduleFromAniList(
        startUnix: Long,
        endUnix: Long,
        maxPages: Int
    ): Result<List<ScheduleItem>> {
        return try {
            val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
            val cal = Calendar.getInstance()
            val accumulated = mutableListOf<ScheduleItem>()

            for (p in 1..maxPages) {
                val resp = aniListApi.getAiringSchedule(
                    AniListGraphQLRequest(
                        query = AniListQueries.AIRING_SCHEDULE,
                        variables = mapOf(
                            "airingAtGreater" to startUnix.toInt(),
                            "airingAtLesser" to endUnix.toInt(),
                            "page" to p,
                            "perPage" to 50
                        )
                    )
                )
                if (!resp.isSuccessful) {
                    val msg = "AniList schedule HTTP ${resp.code()} on page $p"
                    safeLogE(msg)
                    if (accumulated.isNotEmpty()) break else return Result.failure(Exception(msg))
                }
                val schedulePage = resp.body()?.data?.Page
                val rawItems = schedulePage?.airingSchedules.orEmpty()
                if (rawItems.isEmpty()) break

                rawItems.mapNotNull { entry ->
                    val media = entry.media ?: return@mapNotNull null
                    val anime = AnimeMapper.mapAniListAnime(media)
                    val date = Date(entry.airingAt * 1000L)
                    cal.time = date
                    val weekday = ScheduleWeekday.fromCalendarDay(cal.get(Calendar.DAY_OF_WEEK))
                    ScheduleItem(
                        id = entry.id,
                        airingAt = entry.airingAt,
                        episode = entry.episode,
                        localTimeFormatted = timeFormat.format(date),
                        localDayOfWeek = weekday.name,
                        anime = anime
                    )
                }.let { accumulated.addAll(it) }

                val hasNext = schedulePage?.pageInfo?.hasNextPage == true
                if (!hasNext && rawItems.size < 50) break
            }

            Result.success(accumulated.distinctBy { it.id })
        } catch (e: Exception) {
            safeLogE("AniList schedule query failed: ${e.message}", e)
            Result.failure(e)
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
