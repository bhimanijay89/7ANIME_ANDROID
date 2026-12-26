package com.bhimanijay.sevenanime.data.repository

import com.bhimanijay.sevenanime.data.api.ApiService
import com.bhimanijay.sevenanime.data.api.RetrofitClient
import com.bhimanijay.sevenanime.data.local.SessionStore
import com.bhimanijay.sevenanime.data.model.Anime
import com.bhimanijay.sevenanime.data.model.LibraryItem
import com.bhimanijay.sevenanime.data.model.WatchStatus

class LibraryRepository(
    private val apiService: ApiService = RetrofitClient.api
) {

    suspend fun getLibrary(): Result<List<LibraryItem>> {
        SessionStore.refreshWatchlist()
        val entries = SessionStore.watchlist.value
        val items = entries.map { entry ->
            LibraryItem(
                id = entry.id ?: entry.animeId.toString(),
                anilistId = entry.animeId,
                status = entry.status,
                updatedAt = entry.updatedAt,
                anime = Anime(
                    id = entry.animeId.toString(),
                    anilistId = entry.animeId,
                    title = entry.animeTitle?.takeIf { it.isNotBlank() } ?: "Anime #${entry.animeId}",
                    poster = entry.posterUrl,
                    cover = entry.posterUrl,
                    type = entry.format ?: "TV"
                )
            )
        }
        return Result.success(items)
    }

    suspend fun isSavedToLibrary(anilistId: Int): Result<Pair<Boolean, String?>> {
        if (SessionStore.currentUser.value == null) return Result.success(false to null)
        if (SessionStore.watchlist.value.isEmpty()) {
            SessionStore.refreshWatchlist()
        }
        val match = SessionStore.watchlist.value.find { it.animeId == anilistId }
        return Result.success((match != null) to match?.status)
    }

    suspend fun setWatchStatus(anime: Anime, status: WatchStatus): Result<Unit> {
        return SessionStore.upsertWatchlistStatus(anime, status)
    }

    suspend fun removeFromLibrary(anilistId: Int): Result<Unit> {
        return SessionStore.removeFromWatchlist(anilistId)
    }
}
