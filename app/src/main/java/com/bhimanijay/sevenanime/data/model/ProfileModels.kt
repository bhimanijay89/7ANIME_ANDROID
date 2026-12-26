package com.bhimanijay.sevenanime.data.model

data class AchievementDto(
    val id: String,
    val key: String,
    val title: String,
    val description: String,
    val xpReward: Int,
    val coinReward: Int,
    val unlocked: Boolean,
    val unlockedAt: String?
)

data class LibraryStatsDto(
    val watching: Int,
    val completed: Int,
    val planning: Int,
    val dropped: Int,
    val total: Int
)

data class ProfileResponseData(
    val user: UserDto,
    val xp: Int,
    val level: Int,
    val nextLevelXp: Int,
    val coins: Int,
    val currentStreak: Int,
    val longestStreak: Int,
    val totalEpisodesWatched: Int,
    val totalWatchSeconds: Int,
    val topGenre: String?,
    val achievements: List<AchievementDto>?,
    val recentlyWatched: List<WatchProgressDto>?,
    val libraryStats: LibraryStatsDto?
)
