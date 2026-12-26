package com.bhimanijay.sevenanime.data.model

import com.google.gson.annotations.SerializedName

data class UserDto(
    val id: String,
    val username: String,
    val email: String,
    val avatar: String? = null,
    val bannerUrl: String? = null,
    val role: String? = "USER",
    val bio: String? = null,
    val provider: String? = null
)

data class SupabaseUserDto(
    val id: String,
    val email: String? = null,
    @SerializedName("created_at") val createdAtSnake: String? = null,
    val createdAt: String? = null,
    @SerializedName("email_confirmed_at") val emailConfirmedAt: String? = null,
    @SerializedName("user_metadata") val userMetadata: Map<String, Any?>? = null,
    @SerializedName("app_metadata") val appMetadata: Map<String, Any?>? = null
)

data class SupabaseSessionDto(
    @SerializedName("access_token") val accessToken: String? = null,
    @SerializedName("refresh_token") val refreshToken: String? = null,
    @SerializedName("expires_at") val expiresAt: Long? = null,
    @SerializedName("expires_in") val expiresIn: Long? = null,
    @SerializedName("token_type") val tokenType: String? = null,
    val user: SupabaseUserDto? = null
)

data class BackendAuthSessionResponse(
    val success: Boolean = false,
    val session: SupabaseSessionDto? = null,
    val user: SupabaseUserDto? = null,
    val error: String? = null,
    val errorCode: String? = null,
    val message: String? = null
)

data class BackendSimpleResponse(
    val success: Boolean = false,
    val error: String? = null,
    val errorCode: String? = null,
    val message: String? = null
)

data class UserProfileDto(
    val id: String? = null,
    val email: String? = null,
    val username: String? = null,
    val displayName: String? = null,
    val avatarUrl: String? = null,
    val bannerUrl: String? = null,
    val bio: String? = null,
    val level: Int? = null,
    val xp: Int? = null
)

data class MeProfileResponseData(
    val user: SupabaseUserDto? = null,
    val profile: UserProfileDto? = null
)

data class EmailLoginRequest(
    val email: String,
    val password: String
)

data class EmailSignupRequest(
    val email: String,
    val username: String,
    val password: String
)

data class EmailVerifyOtpRequest(
    val email: String,
    val token: String
)

data class EmailResendOtpRequest(
    val email: String
)

data class EmailRecoveryRequest(
    val email: String
)

data class RefreshSessionRequest(
    @SerializedName("refresh_token") val refreshToken: String
)

data class AuthExchangeRequest(
    val code: String,
    val ticket: String? = code
)

data class UpsertWatchlistRequest(
    val animeId: Int,
    val animeTitle: String,
    val posterUrl: String? = null,
    val format: String? = null,
    val status: String
)

data class WatchlistEntryDto(
    val id: String? = null,
    @SerializedName(value = "animeId", alternate = ["anime_id", "mediaId", "media_id"])
    val animeId: Int,
    @SerializedName(value = "animeTitle", alternate = ["anime_title", "title"])
    val animeTitle: String? = null,
    @SerializedName(value = "posterUrl", alternate = ["poster_url", "poster", "coverImage", "cover_image"])
    val posterUrl: String? = null,
    val format: String? = null,
    val status: String,
    @SerializedName(value = "updatedAt", alternate = ["updated_at"])
    val updatedAt: String? = null
)

data class RecordWatchHistoryRequest(
    val animeId: Int,
    val animeTitle: String,
    val routeId: String? = null,
    val coverImage: String? = null,
    val bannerImage: String? = null,
    val episodeNumber: Int,
    val progressSeconds: Int,
    val durationSeconds: Int
)

data class WatchHistoryItemDto(
    @SerializedName(value = "animeId", alternate = ["anime_id", "mediaId", "media_id"])
    val animeId: Int,
    @SerializedName(value = "animeTitle", alternate = ["anime_title", "title"])
    val animeTitle: String? = null,
    @SerializedName(value = "routeId", alternate = ["route_id"])
    val routeId: String? = null,
    val slug: String? = null,
    @SerializedName(value = "coverImage", alternate = ["cover_image"])
    val coverImage: String? = null,
    @SerializedName(value = "bannerImage", alternate = ["banner_image"])
    val bannerImage: String? = null,
    @SerializedName(value = "posterUrl", alternate = ["poster_url", "poster", "image"])
    val posterUrl: String? = null,
    val format: String? = null,
    @SerializedName(value = "episodeNumber", alternate = ["episode_number", "episode"])
    val episodeNumber: Int,
    @SerializedName(value = "progressSeconds", alternate = ["progress_seconds"])
    val progressSeconds: Int = 0,
    @SerializedName(value = "durationSeconds", alternate = ["duration_seconds"])
    val durationSeconds: Int = 0,
    @SerializedName(value = "updatedAt", alternate = ["updated_at"])
    val updatedAt: String? = null
)

// Legacy compatibility models kept for any existing tests/callers
data class AuthResponseData(
    val user: UserDto,
    val token: String? = null,
    val expiresAt: String? = null
)

data class MeResponseData(
    val user: UserDto
)

data class RegisterRequest(
    val email: String,
    val username: String,
    val password: String
)

data class LoginRequest(
    val email: String,
    val password: String
)

data class ForgotPasswordRequest(
    val email: String
)

data class VerifyResetCodeRequest(
    val email: String,
    val code: String
)

data class VerifyResetCodeResponseData(
    val token: String? = null,
    val message: String? = null
)

data class ResetPasswordRequest(
    val token: String,
    val password: String
)

data class UserSession(
    val user: UserDto,
    val token: String
)
