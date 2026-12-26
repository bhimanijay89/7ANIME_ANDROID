package com.bhimanijay.sevenanime.data.cache

import com.bhimanijay.sevenanime.data.model.Anime
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class AnimeCacheManagerTest {

    private fun createDummyAnime(id: Int, title: String = "Anime $id"): Anime {
        return Anime(
            id = id.toString(),
            anilistId = id,
            title = title,
            alternativeTitle = null,
            nativeTitle = null,
            poster = "https://example.com/poster/$id.jpg",
            cover = null,
            banner = null,
            malId = null,
            status = "Airing",
            rating = 8.5,
            genres = listOf("Action", "Adventure"),
            type = "TV",
            year = 2024,
            synopsis = "Synopsis $id",
            studio = "Studio $id",
            source = "Manga",
            duration = "24m",
            totalEpisodes = 12,
            availableEpisodes = 12,
            subEpisodes = 12,
            dubEpisodes = 12,
            episodes = emptyList()
        )
    }

    @Before
    fun setUp() = runBlocking {
        AnimeCacheManager.clear()
        AnimeCacheManager.cacheTtlMs = AnimeCacheManager.DEFAULT_CACHE_TTL_MS
    }

    @Test
    fun testCachePutAndGet_FreshEntryReturnsSuccess() = runBlocking {
        val anime = createDummyAnime(21, "One Piece")
        AnimeCacheManager.putCachedAnime(anime)

        val retrieved = AnimeCacheManager.getCachedAnime(21)
        assertNotNull(retrieved)
        assertEquals("One Piece", retrieved?.title)
    }

    @Test
    fun testCacheTtlExpiration_ExpiredEntryReturnsNull() = runBlocking {
        val anime = createDummyAnime(21, "One Piece")
        AnimeCacheManager.cacheTtlMs = 50L // 50ms TTL for testing

        AnimeCacheManager.putCachedAnime(anime)
        
        // Immediately should be valid
        assertNotNull(AnimeCacheManager.getCachedAnime(21))

        // Wait for TTL to expire
        Thread.sleep(80L)

        // After TTL expiry, should return null
        val expired = AnimeCacheManager.getCachedAnime(21)
        assertNull(expired)
    }

    @Test
    fun testInFlightDeduplication_ExecutesOnlyOneFetcher() = runBlocking {
        val fetchCount = AtomicInteger(0)

        val deferred1 = async {
            AnimeCacheManager.getOrFetchAnime(21) { id ->
                fetchCount.incrementAndGet()
                kotlinx.coroutines.delay(100)
                Result.success(createDummyAnime(id, "Deduplicated Anime"))
            }
        }

        val deferred2 = async {
            AnimeCacheManager.getOrFetchAnime(21) { id ->
                fetchCount.incrementAndGet()
                kotlinx.coroutines.delay(100)
                Result.success(createDummyAnime(id, "Deduplicated Anime"))
            }
        }

        val res1 = deferred1.await()
        val res2 = deferred2.await()

        assertTrue(res1.isSuccess)
        assertTrue(res2.isSuccess)
        assertEquals(1, fetchCount.get())
        assertEquals("Deduplicated Anime", res1.getOrNull()?.title)
    }

    @Test
    fun testLruEviction_EvictsEldestEntryWhenOverCapacity() = runBlocking {
        // Fill cache with 250 items
        for (i in 1..250) {
            AnimeCacheManager.putCachedAnime(createDummyAnime(i))
        }

        // Verify item 1 exists
        assertNotNull(AnimeCacheManager.getCachedAnime(1))

        // Access item 1 so it becomes most recently used. Item 2 becomes eldest.
        AnimeCacheManager.getCachedAnime(1)

        // Add 251st item
        AnimeCacheManager.putCachedAnime(createDummyAnime(251))

        // Item 2 should have been evicted
        assertNull(AnimeCacheManager.getCachedAnime(2))

        // Item 1 should still exist because it was accessed recently
        assertNotNull(AnimeCacheManager.getCachedAnime(1))
        assertNotNull(AnimeCacheManager.getCachedAnime(251))
    }
}

