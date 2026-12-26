package com.bhimanijay.sevenanime.data.repository

import android.util.Log
import com.bhimanijay.sevenanime.BuildConfig
import com.bhimanijay.sevenanime.data.api.RetrofitClient
import com.bhimanijay.sevenanime.data.model.SkipSegment
import com.bhimanijay.sevenanime.data.model.SkipSegmentSource
import com.bhimanijay.sevenanime.data.model.SkipSegmentType
import com.bhimanijay.sevenanime.data.model.StreamSkipWindowDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

/**
 * Multi-Source Intro / Outro / Recap Skip System matching `E:\7ANIME_NEW`:
 *
 * Priority Chain:
 * 1. Stream-provided `intro` / `outro` windows from `7anime-backend` (`SkipSegmentSource.STREAM`).
 * 2. AniSkip v2 API (`https://api.aniskip.com/v2/skip-times/{malId}/{ep}?types=op&types=ed&types=recap&episodeLength={len}`)
 *    with `episodeLength=0` fallback and `api.ani.zip` `mal_id` resolution when `malId` is missing.
 * 3. Anime Skip proxy route (`/api/media/skip-times/anime-skip`) when configured.
 *
 * Partial results are merged cleanly (e.g. `op` from stream + `ed` from AniSkip).
 */
object SkipTimesRepository {

    private const val TAG = "SkipTimesRepository"
    private const val FOUND_TTL_MS = 24L * 60 * 60 * 1000
    private const val EMPTY_TTL_MS = 6L * 60 * 60 * 1000

    private data class CachedSkip(
        val segments: List<SkipSegment>,
        val episodeLengthUsed: Int,
        val expiresAtMs: Long
    )

    private val skipCache = ConcurrentHashMap<String, CachedSkip>()
    private val malIdCache = ConcurrentHashMap<Int, Int>()

    suspend fun resolveSkipSegments(
        anilistId: Int,
        malId: Int?,
        episodeNumber: Int,
        episodeLengthSec: Int = 0,
        streamIntro: StreamSkipWindowDto? = null,
        streamOutro: StreamSkipWindowDto? = null,
        httpClient: OkHttpClient = RetrofitClient.externalHttpClient
    ): List<SkipSegment> {
        val streamSegments = buildStreamSegments(streamIntro, streamOutro)
        val hasStreamOp = streamSegments.any { it.skipType == SkipSegmentType.OP }
        val hasStreamEd = streamSegments.any { it.skipType == SkipSegmentType.ED }

        if (hasStreamOp && hasStreamEd) {
            return streamSegments
        }

        val resolvedMalId = malId?.takeIf { it > 0 } ?: resolveMalIdFromAniZip(anilistId, httpClient)
        val aniSkipSegments = if (resolvedMalId != null && resolvedMalId > 0) {
            fetchAniSkip(resolvedMalId, episodeNumber, episodeLengthSec, httpClient)
        } else {
            emptyList()
        }

        var merged = mergeSegments(streamSegments, aniSkipSegments)

        // Optional Anime Skip proxy fallback if still missing OP or ED and ANIME_SKIP_CLIENT_ID is configured
        val missingOp = merged.none { it.skipType == SkipSegmentType.OP }
        val missingEd = merged.none { it.skipType == SkipSegmentType.ED }
        if ((missingOp || missingEd) && BuildConfig.ANIME_SKIP_CLIENT_ID.isNotBlank()) {
            val animeSkipSegments = fetchAnimeSkipProxy(anilistId, resolvedMalId, episodeNumber)
            merged = mergeSegments(merged, animeSkipSegments)
        }

        return merged
    }

    fun buildStreamSegments(
        intro: StreamSkipWindowDto?,
        outro: StreamSkipWindowDto?
    ): List<SkipSegment> {
        val out = mutableListOf<SkipSegment>()
        if (intro != null && intro.start >= 0.0 && intro.end > intro.start) {
            out.add(
                SkipSegment(
                    skipId = "stream-op-${intro.start.toInt()}-${intro.end.toInt()}",
                    skipType = SkipSegmentType.OP,
                    startTimeSec = intro.start,
                    endTimeSec = intro.end,
                    label = "Intro",
                    buttonLabel = "Skip Intro",
                    source = SkipSegmentSource.STREAM
                )
            )
        }
        if (outro != null && outro.start >= 0.0 && outro.end > outro.start) {
            out.add(
                SkipSegment(
                    skipId = "stream-ed-${outro.start.toInt()}-${outro.end.toInt()}",
                    skipType = SkipSegmentType.ED,
                    startTimeSec = outro.start,
                    endTimeSec = outro.end,
                    label = "Outro",
                    buttonLabel = "Skip Outro",
                    source = SkipSegmentSource.STREAM
                )
            )
        }
        return out.sortedBy { it.startTimeSec }
    }

    fun mergeSegments(
        primary: List<SkipSegment>,
        fallback: List<SkipSegment>
    ): List<SkipSegment> {
        val byType = linkedMapOf<SkipSegmentType, SkipSegment>()
        for (seg in fallback) {
            if (!byType.containsKey(seg.skipType)) {
                byType[seg.skipType] = seg
            }
        }
        for (seg in primary) {
            byType[seg.skipType] = seg
        }
        return byType.values.sortedBy { it.startTimeSec }
    }

    /**
     * Returns the active skip segment when playback position is inside `[startTime, endTime - 1]`.
     */
    fun findActiveSkipSegment(
        segments: List<SkipSegment>,
        currentTimeSec: Double
    ): SkipSegment? {
        if (segments.isEmpty() || !currentTimeSec.isFinite()) return null
        for (seg in segments) {
            val upper = if (seg.endTimeSec - seg.startTimeSec > 1.0) seg.endTimeSec - 1.0 else seg.endTimeSec
            if (currentTimeSec >= seg.startTimeSec && currentTimeSec < upper) {
                return seg
            }
        }
        return null
    }

    suspend fun resolveMalIdFromAniZip(
        anilistId: Int,
        httpClient: OkHttpClient = RetrofitClient.externalHttpClient
    ): Int? = withContext(Dispatchers.IO) {
        if (anilistId <= 0) return@withContext null
        malIdCache[anilistId]?.let { return@withContext it }

        try {
            val req = Request.Builder()
                .url("https://api.ani.zip/mappings?anilist_id=$anilistId")
                .header("Accept", "application/json")
                .build()
            httpClient.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@withContext null
                val body = res.body?.string() ?: return@withContext null
                val malId = JSONObject(body).optJSONObject("mappings")?.optInt("mal_id", 0) ?: 0
                if (malId > 0) {
                    malIdCache[anilistId] = malId
                    return@withContext malId
                }
            }
        } catch (e: Exception) {
            Log.d(TAG, "ani.zip MAL lookup failed for $anilistId: ${e.message}")
        }
        null
    }

    private suspend fun fetchAniSkip(
        malId: Int,
        episodeNumber: Int,
        episodeLengthSec: Int,
        httpClient: OkHttpClient
    ): List<SkipSegment> = withContext(Dispatchers.IO) {
        val safeEp = episodeNumber.coerceAtLeast(1)
        val safeLen = episodeLengthSec.coerceAtLeast(0)
        val key = "$malId:$safeEp"
        val now = System.currentTimeMillis()
        val cached = skipCache[key]
        if (cached != null && now <= cached.expiresAtMs) {
            if (cached.segments.isNotEmpty() || cached.episodeLengthUsed > 0 || safeLen == 0) {
                return@withContext cached.segments
            }
        }

        var segments = queryAniSkipOnce(malId, safeEp, safeLen, httpClient)
        if (segments.isEmpty() && safeLen > 0) {
            segments = queryAniSkipOnce(malId, safeEp, 0, httpClient)
        }

        val ttl = if (segments.isNotEmpty()) FOUND_TTL_MS else EMPTY_TTL_MS
        if (segments.isNotEmpty() || safeLen > 0) {
            skipCache[key] = CachedSkip(segments, safeLen, now + ttl)
        }
        segments
    }

    private fun queryAniSkipOnce(
        malId: Int,
        episodeNumber: Int,
        episodeLengthSec: Int,
        httpClient: OkHttpClient
    ): List<SkipSegment> {
        val url = "https://api.aniskip.com/v2/skip-times/$malId/$episodeNumber" +
            "?types=op&types=ed&types=recap&episodeLength=$episodeLengthSec"
        return try {
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .build()
            httpClient.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return emptyList()
                val raw = res.body?.string() ?: return emptyList()
                parseAniSkipJson(raw)
            }
        } catch (e: Exception) {
            Log.d(TAG, "AniSkip request failed for $malId ep $episodeNumber: ${e.message}")
            emptyList()
        }
    }

    internal fun parseAniSkipJson(raw: String): List<SkipSegment> {
        return try {
            val json = JSONObject(raw)
            if (!json.optBoolean("found", true)) return emptyList()
            val results = json.optJSONArray("results") ?: return emptyList()
            val list = mutableListOf<SkipSegment>()
            for (i in 0 until results.length()) {
                val item = results.optJSONObject(i) ?: continue
                val typeStr = item.optString("skipType").trim().lowercase()
                val type = when (typeStr) {
                    "op", "mixed-op" -> SkipSegmentType.OP
                    "ed", "mixed-ed" -> SkipSegmentType.ED
                    "recap" -> SkipSegmentType.RECAP
                    else -> continue
                }
                val interval = item.optJSONObject("interval") ?: continue
                val start = interval.optDouble("startTime", Double.NaN)
                val end = interval.optDouble("endTime", Double.NaN)
                if (!start.isFinite() || !end.isFinite() || start < 0.0 || end - start <= 1.0) continue

                val (label, buttonLabel) = when (type) {
                    SkipSegmentType.OP -> "Intro" to "Skip Intro"
                    SkipSegmentType.ED -> "Outro" to "Skip Outro"
                    SkipSegmentType.RECAP -> "Recap" to "Skip Recap"
                }
                val skipId = item.optString("skipId").trim().ifBlank {
                    "${type.name.lowercase()}-${start.toInt()}-${end.toInt()}-$i"
                }
                list.add(
                    SkipSegment(
                        skipId = skipId,
                        skipType = type,
                        startTimeSec = start,
                        endTimeSec = end,
                        label = label,
                        buttonLabel = buttonLabel,
                        source = SkipSegmentSource.ANISKIP
                    )
                )
            }
            list.sortedBy { it.startTimeSec }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private suspend fun fetchAnimeSkipProxy(
        anilistId: Int,
        malId: Int?,
        episodeNumber: Int
    ): List<SkipSegment> = withContext(Dispatchers.IO) {
        try {
            val base = BuildConfig.BACKEND_BASE_URL.trimEnd('/')
            val url = buildString {
                append("$base/api/media/skip-times/anime-skip?anilistId=$anilistId&ep=$episodeNumber")
                if (malId != null && malId > 0) append("&malId=$malId")
            }
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .build()
            RetrofitClient.httpClient.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@withContext emptyList()
                val raw = res.body?.string() ?: return@withContext emptyList()
                val json = JSONObject(raw)
                val arr = json.optJSONArray("segments") ?: json.optJSONArray("results") ?: return@withContext emptyList()
                val out = mutableListOf<SkipSegment>()
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val typeStr = item.optString("skipType").ifBlank { item.optString("type") }.lowercase()
                    val type = when (typeStr) {
                        "op", "intro", "opening" -> SkipSegmentType.OP
                        "ed", "outro", "ending" -> SkipSegmentType.ED
                        "recap" -> SkipSegmentType.RECAP
                        else -> continue
                    }
                    val start = item.optDouble("startTime", item.optDouble("start", Double.NaN))
                    val end = item.optDouble("endTime", item.optDouble("end", Double.NaN))
                    if (!start.isFinite() || !end.isFinite() || start < 0.0 || end <= start) continue
                    val (label, btn) = when (type) {
                        SkipSegmentType.OP -> "Intro" to "Skip Intro"
                        SkipSegmentType.ED -> "Outro" to "Skip Outro"
                        SkipSegmentType.RECAP -> "Recap" to "Skip Recap"
                    }
                    out.add(
                        SkipSegment(
                            skipId = "animeskip-${type.name.lowercase()}-${start.toInt()}",
                            skipType = type,
                            startTimeSec = start,
                            endTimeSec = end,
                            label = label,
                            buttonLabel = btn,
                            source = SkipSegmentSource.ANIME_SKIP
                        )
                    )
                }
                out
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
