package com.bhimanijay.sevenanime.data.player

import android.util.Log
import com.bhimanijay.sevenanime.data.api.ApiService
import com.bhimanijay.sevenanime.data.api.RetrofitClient
import com.bhimanijay.sevenanime.data.model.PlaybackSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URI
import java.net.URLDecoder

/**
 * Resolves native HLS (.m3u8) and MP4 streams + subtitles + audio languages + stream skip windows
 * directly from `7anime-backend` (`/api/media/session`), replacing legacy iframe WebView embeds.
 *
 * Servers matching `E:\7ANIME_NEW`:
 * - `server1`: 7animeapi (Japanese / Sub & Dub)
 * - `server2`: 7animeapi (Hindi / Multi-lang)
 * - `server3`: anivaultApi (MegaPlay / ZokoAnime HLS)
 */
object PlaybackResolver {

    private const val TAG = "PlaybackResolver"

    data class ServerDescriptor(
        val id: String,
        val label: String,
        val subtitle: String
    )

    val SERVERS = listOf(
        ServerDescriptor("server1", "Server 1", "7Anime HD"),
        ServerDescriptor("server2", "Server 2", "Hindi / Multi"),
        ServerDescriptor("server3", "Server 3", "AniVault")
    )

    suspend fun resolvePlaybackSource(
        server: String = "server1",
        anilistId: Int,
        malId: Int? = null,
        tmdbId: Int? = null,
        seasonNumber: Int? = null,
        episodeNumber: Int,
        language: String = "sub",
        preferredLangCode: String? = null,
        apiService: ApiService = RetrofitClient.api
    ): PlaybackSource = withContext(Dispatchers.IO) {
        val safeEpisode = episodeNumber.coerceAtLeast(1)
        val safeAudio = if (language.equals("dub", ignoreCase = true)) "dub" else "sub"

        // Support direct stream URL pass-through (used in tests or direct URLs)
        if (server.startsWith("http://", ignoreCase = true) ||
            server.startsWith("https://", ignoreCase = true)
        ) {
            val lower = server.lowercase()
            return@withContext when {
                lower.contains(".mp4") && !lower.contains(".m3u8") ->
                    PlaybackSource.Direct(url = server, mimeType = "video/mp4")
                lower.contains(".m3u8") ->
                    PlaybackSource.Direct(url = server, mimeType = "application/x-mpegURL")
                else ->
                    PlaybackSource.Direct(url = server, mimeType = "application/x-mpegURL")
            }
        }

        val normalizedServer = when (server.lowercase()) {
            "server2", "hindi", "2" -> "server2"
            "server3", "default", "beta", "3" -> "server3"
            else -> "server1"
        }

        val langQuery = if (normalizedServer == "server2") {
            preferredLangCode?.takeIf { it.isNotBlank() } ?: "hin"
        } else {
            null
        }

        try {
            val response = apiService.getMediaSession(
                server = normalizedServer,
                anilistId = anilistId,
                malId = malId?.takeIf { it > 0 },
                tmdbId = tmdbId?.takeIf { it > 0 },
                season = seasonNumber?.takeIf { it > 0 },
                episode = safeEpisode,
                audio = if (normalizedServer == "server2") "sub" else safeAudio,
                lang = langQuery
            )

            val body = response.body()
            if (!response.isSuccessful || body == null) {
                val msg = "Unable to connect to ${serverLabel(normalizedServer)} (HTTP ${response.code()})."
                safeLogE(msg)
                return@withContext PlaybackSource.Unsupported(msg)
            }

            if (!body.ok) {
                val msg = body.errorMessage?.takeIf { it.isNotBlank() }
                    ?: "This episode isn't available on ${body.serverLabel} right now."
                safeLogW("getMediaSession not ok for $normalizedServer ep=$safeEpisode: $msg")
                return@withContext PlaybackSource.Unsupported(msg)
            }

            val rawPrimary = sanitizeUrl(body.primaryUrl ?: body.streamUrl)
                ?: return@withContext PlaybackSource.Unsupported(
                    body.errorMessage ?: "No playable stream URL returned by ${body.serverLabel}."
                )

            val rawFallbacks = body.fallbackUrls.mapNotNull { sanitizeUrl(it) }.distinct()
            val allRawUrls = (listOf(rawPrimary) + rawFallbacks).distinct()

            // Extract embedded upstream `ref=` from proxy URLs (e.g. `embed.settlar.io` or `megaplay.buzz`)
            // so OkHttp sends exact Referer & Origin headers for direct CDN segments and subtitles.
            val effectiveReferer = body.referer?.takeIf { it.isNotBlank() }
                ?: allRawUrls.firstNotNullOfOrNull { extractRefererParam(it) }

            // `7animeapi-production.up.railway.app/proxy/hls` can receive 403 from media.settlar.io on `.ts` segments,
            // whereas direct `media.settlar.io` works reliably with the extracted `Referer` + `Origin` headers.
            val orderedUrls = if (
                rawPrimary.contains("7animeapi-production.up.railway.app/proxy/hls", ignoreCase = true) &&
                !effectiveReferer.isNullOrBlank()
            ) {
                val directFirst = allRawUrls.filterNot {
                    it.contains("7animeapi-production.up.railway.app/proxy/hls", ignoreCase = true)
                }
                val proxyLast = allRawUrls.filter {
                    it.contains("7animeapi-production.up.railway.app/proxy/hls", ignoreCase = true)
                }
                (directFirst + proxyLast).distinct()
            } else {
                allRawUrls
            }

            val primaryUrl = orderedUrls.first()
            val fallbacks = orderedUrls.drop(1)

            val mimeType = if (body.playbackMode.equals("mp4", ignoreCase = true) ||
                (primaryUrl.contains(".mp4", ignoreCase = true) && !primaryUrl.contains(".m3u8", ignoreCase = true))
            ) {
                "video/mp4"
            } else {
                "application/x-mpegURL"
            }

            PlaybackSource.Direct(
                url = primaryUrl,
                mimeType = mimeType,
                fallbackUrls = fallbacks,
                referer = effectiveReferer,
                subtitles = body.subtitles.mapNotNull { sub ->
                    val subUrl = sanitizeUrl(sub.url) ?: return@mapNotNull null
                    sub.copy(url = subUrl)
                },
                languages = body.languages,
                selectedLanguage = body.selectedLanguage,
                intro = body.intro,
                outro = body.outro,
                serverId = normalizedServer,
                serverLabel = body.serverLabel
            )
        } catch (e: Exception) {
            safeLogE("resolvePlaybackSource($normalizedServer) failed: ${e.message}", e)
            PlaybackSource.Unsupported(
                e.message?.takeIf { it.isNotBlank() }
                    ?: "Stream resolution failed. Please try another server."
            )
        }
    }

    internal fun extractRefererParam(url: String): String? {
        return try {
            val query = URI(url).rawQuery ?: return null
            for (pair in query.split("&")) {
                val idx = pair.indexOf('=')
                if (idx <= 0) continue
                val key = pair.substring(0, idx)
                if (key.equals("ref", ignoreCase = true) || key.equals("referer", ignoreCase = true)) {
                    val decoded = URLDecoder.decode(pair.substring(idx + 1), "UTF-8").trim()
                    if (decoded.startsWith("http://") || decoded.startsWith("https://")) {
                        return decoded
                    }
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    internal fun extractOriginFromReferer(referer: String?): String? {
        if (referer.isNullOrBlank()) return null
        return try {
            val uri = URI(referer)
            val scheme = uri.scheme ?: return null
            val host = uri.host ?: return null
            if (uri.port > 0) "$scheme://$host:${uri.port}" else "$scheme://$host"
        } catch (_: Exception) {
            null
        }
    }

    private fun sanitizeUrl(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim()
        if (trimmed.startsWith("/api/")) {
            val base = RetrofitClient.BACKEND_BASE_URL.trimEnd('/')
            return "$base$trimmed"
        }
        return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) trimmed else null
    }

    private fun serverLabel(serverId: String): String = when (serverId) {
        "server2" -> "Server 2"
        "server3" -> "Server 3"
        else -> "Server 1"
    }

    private fun safeLogE(msg: String, tr: Throwable? = null) {
        try {
            if (tr != null) Log.e(TAG, msg, tr) else Log.e(TAG, msg)
        } catch (_: Throwable) {
            System.err.println("$TAG ERROR: $msg")
        }
    }

    private fun safeLogW(msg: String) {
        try {
            Log.w(TAG, msg)
        } catch (_: Throwable) {
            System.err.println("$TAG WARN: $msg")
        }
    }
}
