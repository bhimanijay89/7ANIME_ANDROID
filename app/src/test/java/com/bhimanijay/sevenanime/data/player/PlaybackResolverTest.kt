package com.bhimanijay.sevenanime.data.player

import com.bhimanijay.sevenanime.data.api.ApiService
import com.bhimanijay.sevenanime.data.model.MediaLanguageOptionDto
import com.bhimanijay.sevenanime.data.model.MediaSessionResponseDto
import com.bhimanijay.sevenanime.data.model.PlaybackSource
import com.bhimanijay.sevenanime.data.model.SkipSegment
import com.bhimanijay.sevenanime.data.model.SkipSegmentSource
import com.bhimanijay.sevenanime.data.model.SkipSegmentType
import com.bhimanijay.sevenanime.data.model.StreamSkipWindowDto
import com.bhimanijay.sevenanime.data.repository.SkipTimesRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

class PlaybackResolverTest {

    @Test
    fun resolveDirectM3u8_returnsDirectSource() = runBlocking {
        val result = PlaybackResolver.resolvePlaybackSource(
            server = "https://cdn.example.com/stream.m3u8",
            anilistId = 21,
            episodeNumber = 1
        )

        assertTrue(result is PlaybackSource.Direct)
        val direct = result as PlaybackSource.Direct
        assertEquals("application/x-mpegURL", direct.mimeType)
    }

    @Test
    fun resolveDirectMp4_returnsMp4MimeType() = runBlocking {
        val result = PlaybackResolver.resolvePlaybackSource(
            server = "https://cdn.example.com/video.mp4",
            anilistId = 21,
            episodeNumber = 1
        )

        assertTrue(result is PlaybackSource.Direct)
        val direct = result as PlaybackSource.Direct
        assertEquals("video/mp4", direct.mimeType)
    }

    @Test
    fun resolveBackendSession_returnsDirectHlsWithSkipWindows() = runBlocking {
        val fakeApi = object : ApiService by unsupportedApiProxy() {
            override suspend fun getMediaSession(
                server: String,
                anilistId: Int,
                malId: Int?,
                tmdbId: Int?,
                season: Int?,
                episode: Int,
                audio: String,
                lang: String?
            ): Response<MediaSessionResponseDto> {
                return Response.success(
                    MediaSessionResponseDto(
                        ok = true,
                        serverId = server,
                        serverLabel = "Server 2",
                        streamUrl = "https://stream.example.com/master.m3u8",
                        primaryUrl = "https://stream.example.com/master.m3u8",
                        fallbackUrls = listOf("https://backup.example.com/master.m3u8"),
                        playbackMode = "hls",
                        referer = "https://provider.example.com/",
                        intro = StreamSkipWindowDto(10.0, 95.0),
                        outro = StreamSkipWindowDto(1300.0, 1390.0),
                        languages = listOf(MediaLanguageOptionDto("hin", "Hindi")),
                        selectedLanguage = "hin"
                    )
                )
            }
        }

        val result = PlaybackResolver.resolvePlaybackSource(
            server = "server2",
            anilistId = 21,
            episodeNumber = 24,
            language = "sub",
            preferredLangCode = "hin",
            apiService = fakeApi
        )

        assertTrue(result is PlaybackSource.Direct)
        val direct = result as PlaybackSource.Direct
        assertEquals("https://stream.example.com/master.m3u8", direct.url)
        assertEquals("https://provider.example.com/", direct.referer)
        assertEquals(95.0, direct.intro!!.end, 0.01)
    }

    @Test
    fun skipTimesMerge_streamTakesPriorityAndPreservesAniSkipOutro() {
        val streamSegments = SkipTimesRepository.buildStreamSegments(
            intro = StreamSkipWindowDto(5.0, 90.0),
            outro = null
        )
        val aniskipSegments = listOf(
            SkipSegment(
                skipId = "as-op",
                skipType = SkipSegmentType.OP,
                startTimeSec = 10.0,
                endTimeSec = 95.0,
                label = "Intro",
                buttonLabel = "Skip Intro",
                source = SkipSegmentSource.ANISKIP
            ),
            SkipSegment(
                skipId = "as-ed",
                skipType = SkipSegmentType.ED,
                startTimeSec = 1320.0,
                endTimeSec = 1410.0,
                label = "Outro",
                buttonLabel = "Skip Outro",
                source = SkipSegmentSource.ANISKIP
            )
        )

        val merged = SkipTimesRepository.mergeSegments(streamSegments, aniskipSegments)
        assertEquals(2, merged.size)
        assertEquals(SkipSegmentSource.STREAM, merged[0].source)
        assertEquals(SkipSegmentSource.ANISKIP, merged[1].source)

        val activeOp = SkipTimesRepository.findActiveSkipSegment(merged, 30.0)
        assertNotNull(activeOp)
        assertEquals("Skip Intro", activeOp?.buttonLabel)

        val pastEnd = SkipTimesRepository.findActiveSkipSegment(merged, 89.5)
        assertNull(pastEnd)
    }

    @Test
    fun resolveBackendSession_extractsRefererFromProxyAndPrioritizesDirectSettlarUrl() = runBlocking {
        val proxyUrl =
            "https://7animeapi-production.up.railway.app/proxy/hls?url=https%3A%2F%2Fmedia.settlar.io%2Fv1%2Fobject%2Fmaster.m3u8&ref=https%3A%2F%2Fembed.settlar.io%2F"
        val directUrl = "https://media.settlar.io/v1/object/master.m3u8"

        val fakeApi = object : ApiService by unsupportedApiProxy() {
            override suspend fun getMediaSession(
                server: String,
                anilistId: Int,
                malId: Int?,
                tmdbId: Int?,
                season: Int?,
                episode: Int,
                audio: String,
                lang: String?
            ): Response<MediaSessionResponseDto> {
                return Response.success(
                    MediaSessionResponseDto(
                        ok = true,
                        serverId = "server1",
                        serverLabel = "Server 1",
                        streamUrl = proxyUrl,
                        primaryUrl = proxyUrl,
                        fallbackUrls = listOf(directUrl),
                        playbackMode = "hls",
                        referer = null
                    )
                )
            }
        }

        val result = PlaybackResolver.resolvePlaybackSource(
            server = "server1",
            anilistId = 125428,
            episodeNumber = 1,
            apiService = fakeApi
        )

        assertTrue(result is PlaybackSource.Direct)
        val direct = result as PlaybackSource.Direct
        assertEquals("https://embed.settlar.io/", direct.referer)
        assertEquals("https://embed.settlar.io", PlaybackResolver.extractOriginFromReferer(direct.referer))
        assertEquals(directUrl, direct.url)
        assertTrue(direct.fallbackUrls.contains(proxyUrl))
    }

    private fun unsupportedApiProxy(): ApiService {
        return java.lang.reflect.Proxy.newProxyInstance(
            ApiService::class.java.classLoader,
            arrayOf(ApiService::class.java)
        ) { _, method, _ ->
            throw UnsupportedOperationException("Unstubbed method: ${method.name}")
        } as ApiService
    }
}
