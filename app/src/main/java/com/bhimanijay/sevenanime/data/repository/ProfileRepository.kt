package com.bhimanijay.sevenanime.data.repository

import com.bhimanijay.sevenanime.data.api.ApiService
import com.bhimanijay.sevenanime.data.api.RetrofitClient
import com.bhimanijay.sevenanime.data.local.SessionStore
import com.bhimanijay.sevenanime.data.model.LibraryStatsDto
import com.bhimanijay.sevenanime.data.model.ProfileResponseData
import com.bhimanijay.sevenanime.data.model.WatchStatus

class ProfileRepository(
    private val apiService: ApiService = RetrofitClient.api
) {

    suspend fun getProfile(): Result<ProfileResponseData> {
        val user = SessionStore.currentUser.value
            ?: return Result.failure(Exception("401 UNAUTHORIZED"))

        SessionStore.hydrateUserData()
        val refreshedUser = SessionStore.currentUser.value ?: user
        val entries = SessionStore.watchlist.value
        val history = SessionStore.continueWatching.value

        val watching = entries.count { WatchStatus.fromApi(it.status) == WatchStatus.WATCHING }
        val completed = entries.count { WatchStatus.fromApi(it.status) == WatchStatus.COMPLETED }
        val planning = entries.count { WatchStatus.fromApi(it.status) == WatchStatus.PLAN_TO_WATCH }
        val dropped = entries.count { WatchStatus.fromApi(it.status) == WatchStatus.DROPPED }
        val totalSeconds = history.sumOf { it.watchProgress.progressSeconds }

        return Result.success(
            ProfileResponseData(
                user = refreshedUser,
                xp = history.size * 25,
                level = (history.size / 3).coerceAtLeast(1),
                nextLevelXp = 100,
                coins = entries.size * 10,
                currentStreak = if (history.isNotEmpty()) 1 else 0,
                longestStreak = if (history.isNotEmpty()) 1 else 0,
                totalEpisodesWatched = history.size,
                totalWatchSeconds = totalSeconds,
                topGenre = null,
                achievements = emptyList(),
                recentlyWatched = history.map { it.watchProgress },
                libraryStats = LibraryStatsDto(
                    watching = watching,
                    completed = completed,
                    planning = planning,
                    dropped = dropped,
                    total = entries.size
                )
            )
        )
    }
}
