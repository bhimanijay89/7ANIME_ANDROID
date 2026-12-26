package com.bhimanijay.sevenanime.data.repository

import android.util.Log
import com.bhimanijay.sevenanime.data.api.ApiService
import com.bhimanijay.sevenanime.data.api.RetrofitClient
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

/**
 * Catalog-wide transparent Title Logo Resolver supporting both TV and MOVIE formats.
 *
 * Resolution chain:
 * 1. Backend batch/single endpoint (`/api/anime/logos` & `/api/anime/{id}/logo`)
 *    which queries TMDB `/movie/{id}/images` & `/tv/{id}/images` (with cross-format fallback)
 *    with language priority `en -> null -> ja -> highest-voted`, plus Fanart & Metahub.
 * 2. Client-side `api.ani.zip/mappings?anilist_id={id}` fallback for `clearlogo` or `imdb_id` -> Metahub CDN.
 *
 * Caches positive hits for 4 days and negative misses for 3 minutes so transient outages recover fast.
 */
object TitleLogoResolver {

    private const val TAG = "TitleLogoResolver"
    private const val HIT_TTL_MS = 4L * 24 * 60 * 60 * 1000 // 4 days
    private const val MISS_TTL_MS = 3L * 60 * 1000 // 3 minutes

    private data class CacheEntry(
        val logoUrl: String?,
        val expiresAtMs: Long
    )

    private val cache = ConcurrentHashMap<Int, CacheEntry>()
    private val inFlight = ConcurrentHashMap<Int, Deferred<String?>>()

    private val _logos = MutableStateFlow<Map<Int, String>>(emptyMap())
    val logos: StateFlow<Map<Int, String>> = _logos.asStateFlow()

    fun getCachedLogo(anilistId: Int): String? {
        val entry = cache[anilistId] ?: return null
        if (System.currentTimeMillis() > entry.expiresAtMs) {
            cache.remove(anilistId)
            return null
        }
        return entry.logoUrl
    }

    private fun storeResult(anilistId: Int, url: String?) {
        val cleanUrl = url?.trim()?.takeIf { it.startsWith("http") }
        val ttl = if (cleanUrl != null) HIT_TTL_MS else MISS_TTL_MS
        cache[anilistId] = CacheEntry(cleanUrl, System.currentTimeMillis() + ttl)
        if (cleanUrl != null) {
            _logos.value = _logos.value + (anilistId to cleanUrl)
        }
    }

    /**
     * Batch-resolves transparent logos for hero slides and carousels in a single request.
     */
    suspend fun resolveBatch(
        anilistIds: List<Int>,
        apiService: ApiService = RetrofitClient.api
    ): Map<Int, String> = coroutineScope {
        val unique = anilistIds.filter { it > 0 }.distinct()
        if (unique.isEmpty()) return@coroutineScope emptyMap()

        val result = mutableMapOf<Int, String>()
        val missing = mutableListOf<Int>()

        val now = System.currentTimeMillis()
        for (id in unique) {
            val cached = cache[id]
            if (cached != null && now <= cached.expiresAtMs) {
                cached.logoUrl?.let { result[id] = it }
            } else {
                missing.add(id)
            }
        }

        if (missing.isEmpty()) return@coroutineScope result

        for (chunk in missing.chunked(50)) {
            try {
                val resp = apiService.getBatchLogos(chunk.joinToString(","))
                if (resp.isSuccessful && resp.body()?.isSuccess == true) {
                    val map = resp.body()?.data.orEmpty()
                    for (id in chunk) {
                        val dto = map[id.toString()]
                        val url = dto?.logoUrl?.takeIf {
                            it.startsWith("http") && dto.verificationStatus != "rejected"
                        }
                        if (url != null) {
                            storeResult(id, url)
                            result[id] = url
                        } else {
                            // Try ani.zip fallback for spotlight/important misses without blocking batch
                            val fallback = fetchAniZipLogoFallback(id)
                            storeResult(id, fallback)
                            if (fallback != null) result[id] = fallback
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Batch logo resolution error: ${e.message}")
            }
        }

        result
    }

    /**
     * Resolves a single anime's transparent title logo (for Detail & Player screens).
     */
    suspend fun resolveLogo(
        anilistId: Int,
        apiService: ApiService = RetrofitClient.api,
        httpClient: OkHttpClient = RetrofitClient.externalHttpClient
    ): String? = coroutineScope {
        if (anilistId <= 0) return@coroutineScope null
        val now = System.currentTimeMillis()
        val cached = cache[anilistId]
        if (cached != null && now <= cached.expiresAtMs) {
            return@coroutineScope cached.logoUrl
        }

        val existing = inFlight[anilistId]
        if (existing != null && existing.isActive) {
            return@coroutineScope existing.await()
        }

        val deferred = async(Dispatchers.IO) {
            try {
                // 1. Primary: 7anime-backend (TMDB MOVIE/TV cross-fallback + Fanart + ani.zip + Metahub)
                val backendRes = runCatching { apiService.getAnimeLogo(anilistId) }.getOrNull()
                val dto = backendRes?.body()?.data
                val backendUrl = dto?.logoUrl?.takeIf {
                    backendRes.isSuccessful &&
                        it.startsWith("http") &&
                        dto.verificationStatus != "rejected"
                }
                if (backendUrl != null) {
                    storeResult(anilistId, backendUrl)
                    return@async backendUrl
                }

                // 2. Fallback: api.ani.zip mappings -> clearlogo or Metahub IMDb logo
                val aniZipUrl = fetchAniZipLogoFallback(anilistId, httpClient)
                storeResult(anilistId, aniZipUrl)
                aniZipUrl
            } finally {
                inFlight.remove(anilistId)
            }
        }

        inFlight[anilistId] = deferred
        deferred.await()
    }

    private suspend fun fetchAniZipLogoFallback(
        anilistId: Int,
        httpClient: OkHttpClient = RetrofitClient.externalHttpClient
    ): String? = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder()
                .url("https://api.ani.zip/mappings?anilist_id=$anilistId")
                .header("Accept", "application/json")
                .build()

            httpClient.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@withContext null
                val body = res.body?.string() ?: return@withContext null
                val json = JSONObject(body)

                // Check ani.zip images array for clearlogo / logo
                val images = json.optJSONArray("images")
                if (images != null) {
                    for (i in 0 until images.length()) {
                        val img = images.optJSONObject(i) ?: continue
                        val coverType = img.optString("coverType").lowercase()
                        val url = img.optString("url").trim()
                        if ((coverType == "clearlogo" || coverType == "logo") &&
                            url.startsWith("http") &&
                            url.contains(Regex("\\.(png|svg|webp)(\\?|$)", RegexOption.IGNORE_CASE))
                        ) {
                            return@withContext url
                        }
                    }
                }

                // Fallback to keyless Metahub IMDb clearlogo CDN
                val imdbId = json.optJSONObject("mappings")?.optString("imdb_id")?.trim()
                if (!imdbId.isNullOrBlank() && Regex("^tt\\d{6,9}$").matches(imdbId)) {
                    val metahubUrl = "https://images.metahub.space/logo/medium/$imdbId/img"
                    val headReq = Request.Builder().url(metahubUrl).head().build()
                    httpClient.newCall(headReq).execute().use { headRes ->
                        if (headRes.isSuccessful) {
                            return@withContext metahubUrl
                        }
                    }
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }
}
