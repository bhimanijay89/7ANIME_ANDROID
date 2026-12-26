package com.bhimanijay.sevenanime.data.mapper

import com.bhimanijay.sevenanime.data.api.AniListAnimeDto
import com.bhimanijay.sevenanime.data.model.Anime
import com.bhimanijay.sevenanime.data.model.AnimeEpisode
import com.bhimanijay.sevenanime.data.model.EpisodeProvider
import com.bhimanijay.sevenanime.data.model.HomepageFeedMediaDto
import com.bhimanijay.sevenanime.data.model.ResolvedAnimeDto
import com.bhimanijay.sevenanime.data.model.VerifiedEpisodeDto
import com.bhimanijay.sevenanime.data.model.cleanHtmlDescription

object AnimeMapper {

    fun mapAniListAnime(source: AniListAnimeDto): Anime {
        val title = source.title.english?.trim()?.takeIf { it.isNotEmpty() }
            ?: source.title.romaji?.trim()?.takeIf { it.isNotEmpty() }
            ?: source.title.native?.trim()?.takeIf { it.isNotEmpty() }
            ?: "Untitled Anime"

        val poster = source.coverImage?.extraLarge
            ?: source.coverImage?.large
            ?: source.coverImage?.medium
            ?: ""

        val banner = source.bannerImage?.takeIf { it.isNotBlank() } ?: poster

        val status = mapStatusLabel(source.status)
        val type = mapFormatLabel(source.format)
        val availableEpisodes = resolveAvailableEpisodes(source)
        val studio = source.studios?.nodes?.firstOrNull()?.name
        val rating = source.averageScore?.let { it / 10.0 }
        val duration = source.duration?.let { "${it}m" }

        val episodeList = generateEpisodes(
            anilistId = source.id,
            totalEpisodes = availableEpisodes ?: source.episodes ?: 1
        )

        return Anime(
            id = source.id.toString(),
            anilistId = source.id,
            title = title,
            alternativeTitle = source.title.romaji,
            nativeTitle = source.title.native,
            poster = poster,
            cover = banner,
            banner = banner,
            malId = source.idMal,
            mediaType = if (source.format.equals("MOVIE", ignoreCase = true)) "movie" else "tv",
            status = status,
            rating = rating,
            genres = source.genres ?: emptyList(),
            type = type,
            year = source.seasonYear,
            synopsis = source.description.cleanHtmlDescription(),
            studio = studio,
            source = source.source,
            duration = duration,
            totalEpisodes = availableEpisodes ?: source.episodes,
            availableEpisodes = availableEpisodes,
            subEpisodes = availableEpisodes,
            dubEpisodes = availableEpisodes,
            nextAiringAt = source.nextAiringEpisode?.airingAt,
            nextAiringEpisode = source.nextAiringEpisode?.episode,
            episodes = episodeList
        )
    }

    fun mapFeedMedia(source: HomepageFeedMediaDto): Anime {
        val title = source.title?.english?.trim()?.takeIf { it.isNotEmpty() }
            ?: source.title?.romaji?.trim()?.takeIf { it.isNotEmpty() }
            ?: source.title?.native?.trim()?.takeIf { it.isNotEmpty() }
            ?: "Untitled Anime"

        val poster = source.coverImage?.extraLarge
            ?: source.coverImage?.large
            ?: source.coverImage?.medium
            ?: ""

        val banner = source.bannerImage?.takeIf { it.isNotBlank() } ?: poster
        val nextEp = source.nextAiringEpisode?.episode
        val availableEpisodes = when {
            nextEp != null && nextEp > 0 -> (nextEp - 1).coerceAtLeast(0)
            source.status == "NOT_YET_RELEASED" -> 0
            source.format == "MOVIE" || source.format == "SPECIAL" -> 1
            else -> source.episodes?.takeIf { it > 0 }
        }

        return Anime(
            id = source.id.toString(),
            anilistId = source.id,
            title = title,
            alternativeTitle = source.title?.romaji,
            nativeTitle = source.title?.native,
            poster = poster,
            cover = banner,
            banner = banner,
            malId = source.idMal,
            mediaType = if (source.format.equals("MOVIE", ignoreCase = true)) "movie" else "tv",
            status = mapStatusLabel(source.status),
            rating = source.averageScore?.let { it / 10.0 },
            genres = source.genres ?: emptyList(),
            type = mapFormatLabel(source.format),
            year = source.seasonYear,
            synopsis = source.description.cleanHtmlDescription(),
            studio = source.studios?.nodes?.firstOrNull()?.name,
            duration = source.duration?.let { "${it}m" },
            totalEpisodes = source.episodes ?: availableEpisodes,
            availableEpisodes = availableEpisodes,
            subEpisodes = availableEpisodes,
            dubEpisodes = 0,
            nextAiringAt = source.nextAiringEpisode?.airingAt,
            nextAiringEpisode = nextEp,
            episodes = null
        )
    }

    fun mapResolvedAnime(source: ResolvedAnimeDto): Anime {
        val anilistId = source.externalIds?.anilistId ?: source.id.toIntOrNull() ?: 0
        val title = source.titles?.english?.trim()?.takeIf { it.isNotEmpty() }
            ?: source.titles?.romaji?.trim()?.takeIf { it.isNotEmpty() }
            ?: source.titles?.native?.trim()?.takeIf { it.isNotEmpty() }
            ?: "Untitled Anime"

        val poster = source.artwork?.poster?.takeIf { it.isNotBlank() }
            ?: source.artwork?.cover?.takeIf { it.isNotBlank() }
            ?: ""
        val banner = source.artwork?.backdrop?.takeIf { it.isNotBlank() }
            ?: source.artwork?.banner?.takeIf { it.isNotBlank() }
            ?: source.artwork?.cover?.takeIf { it.isNotBlank() }
            ?: poster

        val rating = source.ratings?.tmdb?.takeIf { it > 0.0 }
            ?: source.ratings?.anilist?.let { if (it > 10.0) it / 10.0 else it }
            ?: source.ratings?.mal

        val nextEp = source.nextAiringEpisode?.episode
        val aired = when {
            nextEp != null && nextEp > 0 -> (nextEp - 1).coerceAtLeast(1)
            source.format.equals("MOVIE", ignoreCase = true) -> 1
            else -> source.episodes?.takeIf { it > 0 }
        }

        return Anime(
            id = source.id,
            anilistId = anilistId,
            title = title,
            alternativeTitle = source.titles?.romaji,
            nativeTitle = source.titles?.native,
            poster = poster,
            cover = source.artwork?.cover ?: banner,
            banner = banner,
            logoUrl = source.artwork?.logo?.takeIf { it.isNotBlank() },
            routeId = source.routeId,
            malId = source.externalIds?.malId,
            tmdbId = source.externalIds?.tmdbId,
            mediaType = source.externalIds?.mediaType
                ?: if (source.format.equals("MOVIE", ignoreCase = true)) "movie" else "tv",
            status = mapStatusLabel(source.status),
            rating = rating,
            genres = source.genres ?: emptyList(),
            type = mapFormatLabel(source.format),
            year = source.seasonYear,
            synopsis = source.description.cleanHtmlDescription(),
            studio = source.studios?.firstOrNull(),
            duration = source.duration?.let { "${it}m" },
            totalEpisodes = source.episodes ?: aired,
            availableEpisodes = aired,
            subEpisodes = aired,
            dubEpisodes = 0,
            nextAiringAt = source.nextAiringEpisode?.airingAt,
            nextAiringEpisode = nextEp,
            episodes = null
        )
    }

    fun mapVerifiedEpisodes(anilistId: Int, verified: List<VerifiedEpisodeDto>): List<AnimeEpisode> {
        return verified
            .distinctBy { it.number }
            .sortedBy { it.number }
            .map { ep ->
                val canon = when {
                    ep.canonType?.equals("mixed", true) == true || ep.isMixed == true ||
                        ep.classification?.equals("MIXED", true) == true -> "mixed"
                    ep.canonType?.equals("filler", true) == true || ep.isFiller == true ||
                        ep.classification?.equals("FILLER", true) == true -> "filler"
                    else -> "canon"
                }
                AnimeEpisode(
                    id = "$anilistId-${ep.number}",
                    number = ep.number,
                    title = ep.title?.takeIf { it.isNotBlank() } ?: "Episode ${ep.number}",
                    overview = ep.overview.cleanHtmlDescription(),
                    airDate = ep.airDate,
                    durationMinutes = ep.duration,
                    thumbnail = ep.thumbnail?.takeIf { it.isNotBlank() },
                    canonType = canon,
                    isFiller = canon == "filler",
                    isMixed = canon == "mixed",
                    hasSub = ep.hasSub ?: true,
                    hasDub = ep.hasDub ?: false,
                    seasonNumber = ep.seasonNumber ?: ep.tmdbSeasonNumber
                )
            }
    }

    fun generateFallbackEpisodes(anilistId: Int, count: Int): List<AnimeEpisode> =
        generateEpisodes(anilistId, count)

    private fun mapStatusLabel(raw: String?): String {
        return when (raw?.uppercase()) {
            "FINISHED", "CANCELLED" -> "Completed"
            "RELEASING", "HIATUS" -> "Airing"
            "NOT_YET_RELEASED" -> "Upcoming"
            else -> raw ?: "Upcoming"
        }
    }

    private fun mapFormatLabel(raw: String?): String {
        return when (raw?.uppercase()) {
            "TV" -> "TV"
            "TV_SHORT" -> "TV Short"
            "MOVIE" -> "Movie"
            "SPECIAL" -> "Special"
            "OVA" -> "OVA"
            "ONA" -> "ONA"
            else -> raw ?: "TV"
        }
    }

    private fun generateEpisodes(anilistId: Int, totalEpisodes: Int): List<AnimeEpisode> {
        val safeCount = totalEpisodes.coerceIn(1, 2000)
        return (1..safeCount).map { epNum ->
            AnimeEpisode(
                id = "$anilistId-$epNum",
                number = epNum,
                title = "Episode $epNum",
                japaneseTitle = null,
                canonType = "canon",
                hasSub = true,
                hasDub = false,
                provider = EpisodeProvider(name = "7Anime", episodeId = epNum.toString(), embedId = null),
                streams = null,
                updatedAt = null
            )
        }
    }

    private fun resolveAvailableEpisodes(source: AniListAnimeDto): Int? {
        val nextAiringEpisode = source.nextAiringEpisode?.episode
        if (nextAiringEpisode != null && nextAiringEpisode > 0) {
            return (nextAiringEpisode - 1).coerceAtLeast(0)
        }
        if (source.status == "NOT_YET_RELEASED") return 0
        if (source.status == "FINISHED" || source.status == "CANCELLED") {
            return source.episodes?.takeIf { it > 0 }
        }
        if (source.format == "MOVIE" || source.format == "SPECIAL") return 1
        return source.episodes?.takeIf { it > 0 }
    }
}
