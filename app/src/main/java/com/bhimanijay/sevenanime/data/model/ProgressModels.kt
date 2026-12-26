package com.bhimanijay.sevenanime.data.model

data class WatchProgressDto(
    val id: String,
    val userId: String,
    val anilistId: Int,
    val episodeNumber: Int,
    val progressSeconds: Int,
    val durationSeconds: Int,
    val completed: Boolean,
    val createdAt: String?,
    val updatedAt: String?,
    val anime: Anime? = null
)

data class ProgressResponseData(
    val progress: List<WatchProgressDto>?
)

data class ProgressSingleResponseData(
    val progress: WatchProgressDto?
)

data class SaveProgressRequest(
    val anilistId: Int,
    val episodeNumber: Int,
    val progressSeconds: Int,
    val durationSeconds: Int,
    val completed: Boolean
)

data class ContinueWatchingItem(
    val watchProgress: WatchProgressDto,
    val anime: Anime,
    val updatedAt: String? = watchProgress.updatedAt
)
