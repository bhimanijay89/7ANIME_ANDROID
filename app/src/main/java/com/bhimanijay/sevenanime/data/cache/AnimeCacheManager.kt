package com.bhimanijay.sevenanime.data.cache

import com.bhimanijay.sevenanime.data.model.Anime
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.ConcurrentHashMap

/**
 * Internal wrapper for cached anime objects containing monotonic timestamp.
 */
private data class CachedAnimeEntry(
    val anime: Anime,
    val cachedAtMs: Long
)

/**
 * Internal wrapper for cached list of anime objects containing monotonic timestamp.
 */
private data class CachedListEntry(
    val list: List<Anime>,
    val cachedAtMs: Long
)

/**
 * Pure Kotlin thread-safe session-scoped in-memory cache and in-flight request deduplicator
 * with time-based TTL expiration and LRU capacity bounds.
 */
object AnimeCacheManager {

    private const val TAG = "AnimeCache"
    private const val MAX_CACHE_ENTRIES = 250

    /** Default TTL for cached Anime objects in milliseconds (30 minutes) */
    const val DEFAULT_CACHE_TTL_MS = 30 * 60 * 1000L

    /** Configurable TTL in milliseconds. Defaults to 30 minutes. */
    @Volatile
    var cacheTtlMs: Long = DEFAULT_CACHE_TTL_MS

    private val cache = object : LinkedHashMap<Int, CachedAnimeEntry>(MAX_CACHE_ENTRIES, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Int, CachedAnimeEntry>?): Boolean {
            val shouldEvict = size > MAX_CACHE_ENTRIES
            if (shouldEvict && eldest != null) {
                logDebug("EVICT id=${eldest.key} reason=LRU_CAPACITY")
            }
            return shouldEvict
        }
    }

    private val mutex = Mutex()

    private val listCache = ConcurrentHashMap<String, CachedListEntry>()
    private val inFlightAnimeRequests = ConcurrentHashMap<Int, Deferred<Result<Anime>>>()
    private val inFlightListRequests = ConcurrentHashMap<String, Deferred<Result<List<Anime>>>>()

    private fun getCurrentTimeMs(): Long {
        return try {
            android.os.SystemClock.elapsedRealtime()
        } catch (_: Throwable) {
            System.currentTimeMillis()
        }
    }

    private fun logDebug(message: String) {
        try {
            android.util.Log.d(TAG, message)
        } catch (_: Throwable) {
            println("$TAG: $message")
        }
    }

    /**
     * Retrieves cached anime if present in memory cache and not expired.
     */
    suspend fun getCachedAnime(anilistId: Int): Anime? {
        return mutex.withLock {
            val entry = cache[anilistId]
            if (entry == null) {
                logDebug("MISS id=$anilistId")
                return@withLock null
            }

            val now = getCurrentTimeMs()
            val ageMs = now - entry.cachedAtMs

            if (ageMs > cacheTtlMs) {
                cache.remove(anilistId)
                logDebug("EXPIRED id=$anilistId ageMs=$ageMs ttlMs=$cacheTtlMs reason=TTL")
                return@withLock null
            }

            logDebug("HIT id=$anilistId ageMs=$ageMs")
            entry.anime
        }
    }

    /**
     * Stores anime object into memory cache with current timestamp.
     */
    suspend fun putCachedAnime(anime: Anime) {
        mutex.withLock {
            val now = getCurrentTimeMs()
            cache[anime.anilistId] = CachedAnimeEntry(anime, now)
            logDebug("WRITE id=${anime.anilistId}")
        }
    }

    /**
     * Stores a list of anime objects into memory cache with current timestamps.
     */
    suspend fun putCachedAnimeList(animeList: List<Anime>) {
        mutex.withLock {
            val now = getCurrentTimeMs()
            for (anime in animeList) {
                cache[anime.anilistId] = CachedAnimeEntry(anime, now)
                logDebug("WRITE id=${anime.anilistId}")
            }
        }
    }

    /**
     * Thread-safe deduplicated anime fetcher.
     * Guaranteed to execute at most 1 network operation per AniList ID when callers invoke concurrently.
     */
    suspend fun getOrFetchAnime(
        anilistId: Int,
        fetcher: suspend (Int) -> Result<Anime>
    ): Result<Anime> = coroutineScope {
        // 1. Check in-memory cache (handles HIT, MISS, EXPIRED logging internally)
        val cached = getCachedAnime(anilistId)
        if (cached != null) {
            return@coroutineScope Result.success(cached)
        }

        // 2. Check if request is already in-flight
        val existingDeferred = inFlightAnimeRequests[anilistId]
        if (existingDeferred != null) {
            logDebug("INFLIGHT_JOIN id=$anilistId")
            return@coroutineScope existingDeferred.await()
        }

        // 3. Launch new request and register in in-flight map
        logDebug("INFLIGHT_START id=$anilistId")
        val newDeferred = async {
            try {
                val result = fetcher(anilistId)
                result.onSuccess { anime ->
                    putCachedAnime(anime)
                }
                result
            } finally {
                inFlightAnimeRequests.remove(anilistId)
                logDebug("INFLIGHT_COMPLETE id=$anilistId")
            }
        }

        val actualDeferred = inFlightAnimeRequests.putIfAbsent(anilistId, newDeferred) ?: newDeferred
        if (actualDeferred !== newDeferred) {
            logDebug("INFLIGHT_JOIN id=$anilistId")
        }
        actualDeferred.await()
    }

    /**
     * Thread-safe deduplicated list fetcher for category/search requests.
     */
    suspend fun getOrFetchList(
        requestKey: String,
        fetcher: suspend () -> Result<List<Anime>>
    ): Result<List<Anime>> = coroutineScope {
        val cachedList = listCache[requestKey]
        if (cachedList != null) {
            val now = getCurrentTimeMs()
            val ageMs = now - cachedList.cachedAtMs
            if (ageMs <= cacheTtlMs) {
                logDebug("HIT listKey=$requestKey ageMs=$ageMs")
                return@coroutineScope Result.success(cachedList.list)
            } else {
                listCache.remove(requestKey)
                logDebug("EXPIRED listKey=$requestKey ageMs=$ageMs ttlMs=$cacheTtlMs reason=TTL")
            }
        }

        val existingDeferred = inFlightListRequests[requestKey]
        if (existingDeferred != null) {
            logDebug("INFLIGHT_JOIN listKey=$requestKey")
            return@coroutineScope existingDeferred.await()
        }

        logDebug("INFLIGHT_START listKey=$requestKey")
        val newDeferred = async {
            try {
                val result = fetcher()
                result.onSuccess { list ->
                    listCache[requestKey] = CachedListEntry(list, getCurrentTimeMs())
                    putCachedAnimeList(list)
                }
                result
            } finally {
                inFlightListRequests.remove(requestKey)
                logDebug("INFLIGHT_COMPLETE listKey=$requestKey")
            }
        }

        val actualDeferred = inFlightListRequests.putIfAbsent(requestKey, newDeferred) ?: newDeferred
        if (actualDeferred !== newDeferred) {
            logDebug("INFLIGHT_JOIN listKey=$requestKey")
        }
        actualDeferred.await()
    }

    /**
     * Clears in-memory cache for testing or manual refresh.
     */
    suspend fun clear() {
        mutex.withLock {
            val sizeBefore = cache.size
            cache.clear()
            logDebug("CLEAR sizeBefore=$sizeBefore")
        }
        listCache.clear()
        inFlightAnimeRequests.clear()
        inFlightListRequests.clear()
    }
}

