package com.bhimanijay.sevenanime.data.repository

import com.bhimanijay.sevenanime.data.api.ApiService
import com.bhimanijay.sevenanime.data.api.RetrofitClient
import com.bhimanijay.sevenanime.data.local.SessionStore
import com.bhimanijay.sevenanime.data.model.Anime
import com.bhimanijay.sevenanime.data.model.WatchProgressDto

class ProgressRepository(
    private val apiService: ApiService = RetrofitClient.api
) {

    suspend fun getWatchProgress(): Result<List<WatchProgressDto>> {
        SessionStore.refreshWatchHistory()
        return Result.success(SessionStore.continueWatching.value.map { it.watchProgress })
    }

    suspend fun saveProgress(
        anime: Anime,
        episodeNumber: Int,
        progressSeconds: Int,
        durationSeconds: Int
    ) {
        SessionStore.recordHistory(
            anime = anime,
            episodeNumber = episodeNumber,
            progressSeconds = progressSeconds,
            durationSeconds = durationSeconds
        )
    }
}
