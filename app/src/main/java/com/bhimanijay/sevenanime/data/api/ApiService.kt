package com.bhimanijay.sevenanime.data.api

import com.bhimanijay.sevenanime.data.model.AnimeEpisodeCatalogueDto
import com.bhimanijay.sevenanime.data.model.AnimeExternalIdsDto
import com.bhimanijay.sevenanime.data.model.AnimeLikeStateDto
import com.bhimanijay.sevenanime.data.model.AnimeLogoResultDto
import com.bhimanijay.sevenanime.data.model.AnimeSearchResultDto
import com.bhimanijay.sevenanime.data.model.ApiResponse
import com.bhimanijay.sevenanime.data.model.AuthExchangeRequest
import com.bhimanijay.sevenanime.data.model.BackendAuthSessionResponse
import com.bhimanijay.sevenanime.data.model.BackendSimpleResponse
import com.bhimanijay.sevenanime.data.model.EmailLoginRequest
import com.bhimanijay.sevenanime.data.model.EmailRecoveryRequest
import com.bhimanijay.sevenanime.data.model.EmailResendOtpRequest
import com.bhimanijay.sevenanime.data.model.EmailSignupRequest
import com.bhimanijay.sevenanime.data.model.EmailVerifyOtpRequest
import com.bhimanijay.sevenanime.data.model.EpisodeNotificationDto
import com.bhimanijay.sevenanime.data.model.HomepageFeedDto
import com.bhimanijay.sevenanime.data.model.LibraryFoldersResponse
import com.bhimanijay.sevenanime.data.model.MeProfileResponseData
import com.bhimanijay.sevenanime.data.model.MediaSessionResponseDto
import com.bhimanijay.sevenanime.data.model.RecentAiredEpisodeDto
import com.bhimanijay.sevenanime.data.model.RecordWatchHistoryRequest
import com.bhimanijay.sevenanime.data.model.RefreshSessionRequest
import com.bhimanijay.sevenanime.data.model.ResolvedAnimeDto
import com.bhimanijay.sevenanime.data.model.UpsertLibraryFolderRequest
import com.bhimanijay.sevenanime.data.model.UpsertWatchlistRequest
import com.bhimanijay.sevenanime.data.model.WatchHistoryItemDto
import com.bhimanijay.sevenanime.data.model.WatchlistEntryDto
import com.bhimanijay.sevenanime.data.model.WeeklyScheduleResponseDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {

    @GET("api/health")
    suspend fun getHealth(): Response<Map<String, Any?>>

    // ── Anime Catalog & Metadata ─────────────────────────────────────────────

    @GET("api/anime/feed")
    suspend fun getHomepageFeed(
        @Query("season") season: String? = null,
        @Query("year") year: Int? = null
    ): Response<ApiResponse<HomepageFeedDto>>

    @GET("api/anime/trending")
    suspend fun getTrendingAnime(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20
    ): Response<ApiResponse<List<ResolvedAnimeDto>>>

    @GET("api/anime/search")
    suspend fun searchAnime(
        @Query("q") query: String,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 24
    ): Response<ApiResponse<AnimeSearchResultDto>>

    @GET("api/anime/recent-airing")
    suspend fun getRecentAiring(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20
    ): Response<ApiResponse<List<RecentAiredEpisodeDto>>>

    @GET("api/anime/notifications/recent")
    suspend fun getRecentNotifications(
        @Query("limit") limit: Int = 20
    ): Response<ApiResponse<List<EpisodeNotificationDto>>>

    @GET("api/anime/schedule")
    suspend fun getWeeklySchedule(
        @Query("start") start: Long? = null,
        @Query("end") end: Long? = null,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 50
    ): Response<ApiResponse<WeeklyScheduleResponseDto>>

    @GET("api/anime/logos")
    suspend fun getBatchLogos(
        @Query("ids") ids: String
    ): Response<ApiResponse<Map<String, AnimeLogoResultDto?>>>

    @GET("api/anime/{anilistId}")
    suspend fun getAnime(
        @Path("anilistId") anilistId: Int
    ): Response<ApiResponse<ResolvedAnimeDto>>

    @GET("api/anime/{anilistId}/episodes")
    suspend fun getAnimeEpisodes(
        @Path("anilistId") anilistId: Int
    ): Response<ApiResponse<AnimeEpisodeCatalogueDto>>

    @GET("api/anime/{anilistId}/logo")
    suspend fun getAnimeLogo(
        @Path("anilistId") anilistId: Int
    ): Response<ApiResponse<AnimeLogoResultDto>>

    @GET("api/anime/{anilistId}/external-ids")
    suspend fun getExternalIds(
        @Path("anilistId") anilistId: Int
    ): Response<ApiResponse<AnimeExternalIdsDto>>

    @GET("api/anime/{anilistId}/likes")
    suspend fun getAnimeLikes(
        @Path("anilistId") anilistId: Int
    ): Response<ApiResponse<AnimeLikeStateDto>>

    @POST("api/anime/{anilistId}/like")
    suspend fun likeAnime(
        @Path("anilistId") anilistId: Int
    ): Response<ApiResponse<AnimeLikeStateDto>>

    @DELETE("api/anime/{anilistId}/like")
    suspend fun unlikeAnime(
        @Path("anilistId") anilistId: Int
    ): Response<ApiResponse<AnimeLikeStateDto>>

    // ── Media Session (Native HLS / MP4 Streaming) ───────────────────────────

    @GET("api/media/session")
    suspend fun getMediaSession(
        @Query("server") server: String,
        @Query("anilistId") anilistId: Int,
        @Query("malId") malId: Int? = null,
        @Query("tmdbId") tmdbId: Int? = null,
        @Query("season") season: Int? = null,
        @Query("ep") episode: Int,
        @Query("audio") audio: String = "sub",
        @Query("lang") lang: String? = null
    ): Response<MediaSessionResponseDto>

    // ── Supabase Auth Gateway & User Sync ────────────────────────────────────

    @POST("api/auth/email/login")
    suspend fun emailLogin(
        @Body request: EmailLoginRequest
    ): Response<BackendAuthSessionResponse>

    @POST("api/auth/email/signup")
    suspend fun emailSignup(
        @Body request: EmailSignupRequest
    ): Response<BackendAuthSessionResponse>

    @POST("api/auth/email/verify-otp")
    suspend fun emailVerifyOtp(
        @Body request: EmailVerifyOtpRequest
    ): Response<BackendAuthSessionResponse>

    @POST("api/auth/email/resend")
    suspend fun emailResendOtp(
        @Body request: EmailResendOtpRequest
    ): Response<BackendSimpleResponse>

    @POST("api/auth/email/recovery")
    suspend fun emailRecovery(
        @Body request: EmailRecoveryRequest
    ): Response<BackendSimpleResponse>

    @POST("api/auth/session/refresh")
    suspend fun refreshSession(
        @Body request: RefreshSessionRequest
    ): Response<BackendAuthSessionResponse>

    @POST("api/auth/exchange")
    suspend fun exchangeAuthTicket(
        @Body request: AuthExchangeRequest
    ): Response<BackendAuthSessionResponse>

    @POST("api/auth/logout")
    suspend fun logout(): Response<BackendSimpleResponse>

    @GET("api/auth/me")
    suspend fun getMe(): Response<ApiResponse<MeProfileResponseData>>

    @GET("api/auth/watchlist")
    suspend fun getWatchlist(): Response<ApiResponse<List<WatchlistEntryDto>>>

    @POST("api/auth/watchlist")
    suspend fun updateWatchlist(
        @Body request: UpsertWatchlistRequest
    ): Response<BackendSimpleResponse>

    @DELETE("api/auth/watchlist/{animeId}")
    suspend fun removeFromWatchlist(
        @Path("animeId") animeId: Int
    ): Response<BackendSimpleResponse>

    @GET("api/auth/likes")
    suspend fun getLikedAnimes(): Response<ApiResponse<List<Int>>>

    @GET("api/auth/history")
    suspend fun getWatchHistory(): Response<ApiResponse<List<WatchHistoryItemDto>>>

    @POST("api/auth/history")
    suspend fun recordWatchHistory(
        @Body request: RecordWatchHistoryRequest
    ): Response<BackendSimpleResponse>

    @DELETE("api/auth/history")
    suspend fun clearWatchHistory(): Response<BackendSimpleResponse>

    @GET("api/auth/folders")
    suspend fun getLibraryFolders(): Response<LibraryFoldersResponse>

    @PUT("api/auth/folders/{folderId}")
    suspend fun upsertLibraryFolder(
        @Path("folderId") folderId: String,
        @Body request: UpsertLibraryFolderRequest
    ): Response<BackendSimpleResponse>

    @DELETE("api/auth/folders/{folderId}")
    suspend fun deleteLibraryFolder(
        @Path("folderId") folderId: String
    ): Response<BackendSimpleResponse>
}
