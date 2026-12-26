package com.bhimanijay.sevenanime.data.mapper

import com.bhimanijay.sevenanime.data.api.AniListAnimeDto
import com.bhimanijay.sevenanime.data.api.AniListCoverImageDto
import com.bhimanijay.sevenanime.data.api.AniListTitleDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class AnimeMapperTest {

    @Test
    fun mapAniListAnime_englishTitleFallbackToRomaji() {
        val dto = AniListAnimeDto(
            id = 101,
            idMal = 505,
            title = AniListTitleDto(romaji = "Shingeki no Kyojin", english = null, native = "進撃の巨人"),
            coverImage = AniListCoverImageDto(medium = "med.jpg", large = "large.jpg", extraLarge = "xl.jpg"),
            bannerImage = "banner.jpg",
            description = "<br>Test Description</br>",
            status = "FINISHED",
            averageScore = 85,
            episodes = 24,
            duration = 24,
            genres = listOf("Action", "Fantasy"),
            format = "TV",
            seasonYear = 2013,
            source = "MANGA",
            nextAiringEpisode = null,
            studios = null
        )

        val anime = AnimeMapper.mapAniListAnime(dto)

        assertEquals("101", anime.id)
        assertEquals(101, anime.anilistId)
        assertEquals("Shingeki no Kyojin", anime.title)
        assertEquals("Completed", anime.status)
        assertEquals(8.5, anime.rating!!, 0.01)
        assertEquals("Test Description", anime.synopsis)
        assertNotNull(anime.episodes)
        assertEquals(24, anime.episodes?.size)
    }
}
