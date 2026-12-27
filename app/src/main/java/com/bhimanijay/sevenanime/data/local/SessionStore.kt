package com.bhimanijay.sevenanime.data.local

import android.content.Context
import android.net.Uri
import android.util.Base64
import android.util.Log
import com.bhimanijay.sevenanime.BuildConfig
import com.bhimanijay.sevenanime.data.api.AniListGraphQLRequest
import com.bhimanijay.sevenanime.data.api.AniListQueries
import com.bhimanijay.sevenanime.data.api.AniListRetrofitClient
import com.bhimanijay.sevenanime.data.api.RetrofitClient
import com.bhimanijay.sevenanime.data.mapper.AnimeMapper
import com.bhimanijay.sevenanime.data.model.Anime
import com.bhimanijay.sevenanime.data.model.ContinueWatchingItem
import com.bhimanijay.sevenanime.data.model.EpisodeNotificationDto
import com.bhimanijay.sevenanime.data.model.LibraryFolderDto
import com.bhimanijay.sevenanime.data.model.RefreshSessionRequest
import com.bhimanijay.sevenanime.data.model.RecordWatchHistoryRequest
import com.bhimanijay.sevenanime.data.model.SupabaseSessionDto
import com.bhimanijay.sevenanime.data.model.UpsertLibraryFolderRequest
import com.bhimanijay.sevenanime.data.model.UpsertWatchlistRequest
import com.bhimanijay.sevenanime.data.model.UserDto
import com.bhimanijay.sevenanime.data.model.WatchProgressDto
import com.bhimanijay.sevenanime.data.model.WatchStatus
import com.bhimanijay.sevenanime.data.model.WatchlistEntryDto
import com.bhimanijay.sevenanime.ui.theme.MobileFontChoice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/**
 * Reactive application-wide session & user state store.
 *
 * Guarantees:
 * - 30-day persistent Supabase session via refresh_token + EncryptedSharedPreferences.
 * - NEVER clears local session on transient network errors or timeouts (0, >= 500, 504).
 * - Only clears session on explicit user logout or confirmed 401/403 invalid refresh token.
 * - Immediately hydrates Profile, Continue Watching, History, Watchlist, and Likes upon login.
 */
object SessionStore {

    private const val TAG = "SessionStore"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val refreshMutex = Mutex()

    @Volatile
    private var appContext: Context? = null

    private val _currentUser = MutableStateFlow<UserDto?>(null)
    val currentUser: StateFlow<UserDto?> = _currentUser.asStateFlow()

    private val _continueWatching = MutableStateFlow<List<ContinueWatchingItem>>(emptyList())
    val continueWatching: StateFlow<List<ContinueWatchingItem>> = _continueWatching.asStateFlow()

    private val _watchlist = MutableStateFlow<List<WatchlistEntryDto>>(emptyList())
    val watchlist: StateFlow<List<WatchlistEntryDto>> = _watchlist.asStateFlow()

    private val _likedIds = MutableStateFlow<Set<Int>>(emptySet())
    val likedIds: StateFlow<Set<Int>> = _likedIds.asStateFlow()

    private val _folders = MutableStateFlow<List<LibraryFolderDto>>(emptyList())
    val folders: StateFlow<List<LibraryFolderDto>> = _folders.asStateFlow()

    private val _mobileFontChoice = MutableStateFlow(MobileFontChoice.JAKARTA)
    val mobileFontChoice: StateFlow<MobileFontChoice> = _mobileFontChoice.asStateFlow()

    private val _notifications = MutableStateFlow<List<EpisodeNotificationDto>>(emptyList())
    val notifications: StateFlow<List<EpisodeNotificationDto>> = _notifications.asStateFlow()

    private val _lastSeenNotifAt = MutableStateFlow(0L)
    private val _hasUnreadNotifications = MutableStateFlow(false)
    val hasUnreadNotifications: StateFlow<Boolean> = _hasUnreadNotifications.asStateFlow()

    private val _isHydrating = MutableStateFlow(false)
    val isHydrating: StateFlow<Boolean> = _isHydrating.asStateFlow()

    private val _autoSkipEnabled = MutableStateFlow(false)
    val autoSkipEnabled: StateFlow<Boolean> = _autoSkipEnabled.asStateFlow()

    private val _autoNextEnabled = MutableStateFlow(true)
    val autoNextEnabled: StateFlow<Boolean> = _autoNextEnabled.asStateFlow()

    private val _ambientLightEnabled = MutableStateFlow(true)
    val ambientLightEnabled: StateFlow<Boolean> = _ambientLightEnabled.asStateFlow()

    private val hydratedMediaCache = java.util.concurrent.ConcurrentHashMap<Int, Anime>()

    fun getHydratedAnimeSnapshot(anilistId: Int): Anime? = hydratedMediaCache[anilistId]

    fun initialize(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        val storage = SecureAuthStorage.getInstance(ctx)
        val prefsStore = PlayerPreferencesStore.getInstance(ctx)
        _autoSkipEnabled.value = storage.isAutoSkipEnabled()
        _autoNextEnabled.value = storage.isAutoNextEnabled()
        _mobileFontChoice.value = MobileFontChoice.fromId(prefsStore.getMobileFontChoiceSync())

        scope.launch {
            _ambientLightEnabled.value = prefsStore.getAmbientLightEnabled()
            _autoSkipEnabled.value = prefsStore.getAutoSkipOrDefault(_autoSkipEnabled.value)
            _autoNextEnabled.value = prefsStore.getAutoNextOrDefault(_autoNextEnabled.value)
            _lastSeenNotifAt.value = prefsStore.getLastSeenNotifAt()
            _mobileFontChoice.value = MobileFontChoice.fromId(prefsStore.getMobileFontChoice())
            recomputeUnreadNotifications()
        }

        if (storage.isLoggedIn()) {
            val id = storage.getUserId()
            val email = storage.getUserEmail()
            val name = storage.getUserName()
            if (!id.isNullOrBlank() && !email.isNullOrBlank()) {
                _currentUser.value = UserDto(
                    id = id,
                    username = name ?: email.substringBefore("@"),
                    email = email,
                    avatar = storage.getUserAvatar()
                )
            }
            scope.launch {
                restoreAndHydrate()
            }
        }
        scope.launch {
            refreshNotifications()
        }
    }

    fun setMobileFontChoice(choice: MobileFontChoice) {
        _mobileFontChoice.value = choice
        appContext?.let { ctx ->
            scope.launch {
                PlayerPreferencesStore.getInstance(ctx).setMobileFontChoice(choice.id)
            }
        }
    }

    fun setAutoSkipEnabled(enabled: Boolean) {
        _autoSkipEnabled.value = enabled
        appContext?.let { ctx ->
            SecureAuthStorage.getInstance(ctx).setAutoSkipEnabled(enabled)
            scope.launch { PlayerPreferencesStore.getInstance(ctx).setAutoSkipEnabled(enabled) }
        }
    }

    fun setAutoNextEnabled(enabled: Boolean) {
        _autoNextEnabled.value = enabled
        appContext?.let { ctx ->
            SecureAuthStorage.getInstance(ctx).setAutoNextEnabled(enabled)
            scope.launch { PlayerPreferencesStore.getInstance(ctx).setAutoNextEnabled(enabled) }
        }
    }

    fun setAmbientLightEnabled(enabled: Boolean) {
        _ambientLightEnabled.value = enabled
        appContext?.let { ctx ->
            scope.launch { PlayerPreferencesStore.getInstance(ctx).setAmbientLightEnabled(enabled) }
        }
    }

    fun buildGoogleOAuthAuthorizeUrl(): String {
        val base = BuildConfig.SUPABASE_URL.trimEnd('/')
        val redirect = Uri.encode("sevenanime://auth/callback")
        return "$base/auth/v1/authorize?provider=google&redirect_to=$redirect"
    }

    fun buildDiscordOAuthAuthorizeUrl(): String {
        val base = BuildConfig.SUPABASE_URL.trimEnd('/')
        val redirect = Uri.encode("sevenanime://auth/callback")
        return "$base/auth/v1/authorize?provider=discord&redirect_to=$redirect"
    }

    suspend fun handleOAuthDeepLink(uri: Uri): Result<UserDto> {
        val fragmentParams = parseQueryString(uri.fragment)
        val queryParams = mutableMapOf<String, String>()
        for (name in uri.queryParameterNames) {
            uri.getQueryParameter(name)?.let { queryParams[name] = it }
        }

        val errorDesc = fragmentParams["error_description"] ?: queryParams["error_description"]
            ?: fragmentParams["error"] ?: queryParams["error"]
        if (!errorDesc.isNullOrBlank()) {
            return Result.failure(Exception(errorDesc))
        }

        // 1. Implicit flow (#access_token=...&refresh_token=...)
        val accessToken = fragmentParams["access_token"] ?: queryParams["access_token"]
        val refreshToken = fragmentParams["refresh_token"] ?: queryParams["refresh_token"]
        val expiresIn = (fragmentParams["expires_in"] ?: queryParams["expires_in"])?.toLongOrNull() ?: 3600L
        if (!accessToken.isNullOrBlank()) {
            val expiresAt = (System.currentTimeMillis() / 1000L) + expiresIn
            return completeSessionSignIn(
                SupabaseSessionDto(
                    accessToken = accessToken,
                    refreshToken = refreshToken,
                    expiresAt = expiresAt,
                    expiresIn = expiresIn
                )
            )
        }

        // 2. Backend ticket/code exchange (?auth_code=... or ?code=...)
        val authCode = queryParams["auth_code"] ?: queryParams["ticket"] ?: queryParams["code"]
        if (!authCode.isNullOrBlank()) {
            val exchangeResp = RetrofitClient.api.exchangeAuthTicket(
                com.bhimanijay.sevenanime.data.model.AuthExchangeRequest(code = authCode)
            )
            val body = exchangeResp.body()
            if (exchangeResp.isSuccessful && body?.success == true && body.session != null) {
                return completeSessionSignIn(body.session)
            }
            return Result.failure(Exception(body?.error ?: "Failed to complete OAuth sign-in."))
        }

        return Result.failure(Exception("OAuth callback did not contain a valid session."))
    }

    suspend fun completeSessionSignIn(session: SupabaseSessionDto): Result<UserDto> {
        val ctx = appContext ?: RetrofitClient.getAppContext()
            ?: return Result.failure(IllegalStateException("App context not initialized"))
        val token = session.accessToken?.takeIf { it.isNotBlank() }
            ?: return Result.failure(Exception("Missing access token in session."))
        val storage = SecureAuthStorage.getInstance(ctx)

        val userEmail = session.user?.email ?: decodeEmailFromJwt(token) ?: "user@7anime.qd.je"
        val userId = session.user?.id ?: decodeSubFromJwt(token) ?: "user"
        val metaName = session.user?.userMetadata?.let { meta ->
            (meta["username"] as? String)
                ?: (meta["full_name"] as? String)
                ?: (meta["name"] as? String)
        }
        val username = metaName?.takeIf { it.isNotBlank() } ?: userEmail.substringBefore("@")
        val avatar = session.user?.userMetadata?.let { meta ->
            (meta["avatar_url"] as? String) ?: (meta["picture"] as? String)
        }

        storage.saveUserSession(
            userId = userId,
            email = userEmail,
            username = username,
            token = token,
            refreshToken = session.refreshToken,
            expiresAt = session.expiresAt,
            avatarUrl = avatar
        )

        val initialUser = UserDto(
            id = userId,
            username = username,
            email = userEmail,
            avatar = avatar
        )
        _currentUser.value = initialUser

        // Immediately hydrate profile, Continue Watching, Watchlist, and Likes with zero manual refresh
        hydrateUserData()
        return Result.success(_currentUser.value ?: initialUser)
    }

    suspend fun restoreAndHydrate() {
        val ctx = appContext ?: RetrofitClient.getAppContext() ?: return
        val storage = SecureAuthStorage.getInstance(ctx)
        if (!storage.isLoggedIn()) {
            _currentUser.value = null
            return
        }

        val currentToken = storage.getToken()
        val expiresAt = storage.getExpiresAtEpochSec()
        val nowSec = System.currentTimeMillis() / 1000L

        if (currentToken.isNullOrBlank() || isJwtExpiring(currentToken, expiresAt, nowSec)) {
            refreshAccessTokenIfNeeded()
        }

        hydrateUserData()
    }

    /**
     * Refreshes access token using refresh_token.
     * NEVER wipes session on transient network errors or 5xx responses.
     * Only clears session on explicit 401/403 (or 400 invalid_grant) invalid refresh token.
     */
    suspend fun refreshAccessTokenIfNeeded(): Boolean = refreshMutex.withLock {
        val ctx = appContext ?: RetrofitClient.getAppContext() ?: return false
        val storage = SecureAuthStorage.getInstance(ctx)
        val refreshToken = storage.getRefreshToken() ?: return false

        // 1. Try 7anime-backend /api/auth/session/refresh
        try {
            val resp = RetrofitClient.api.refreshSession(RefreshSessionRequest(refreshToken))
            if (resp.isSuccessful && resp.body()?.success == true && resp.body()?.session?.accessToken != null) {
                val s = resp.body()!!.session!!
                storage.updateTokens(s.accessToken!!, s.refreshToken ?: refreshToken, s.expiresAt)
                return true
            }
            if (resp.code() == 401 || resp.code() == 403) {
                // Confirm with Supabase directly before giving up
                val directOk = refreshViaSupabaseDirect(storage, refreshToken)
                if (directOk == RefreshOutcome.SUCCESS) return true
                if (directOk == RefreshOutcome.INVALID_TOKEN) {
                    clearLocalSessionState(storage)
                    return false
                }
                return false
            }
            // 5xx / 504 / transient error -> keep local session intact!
        } catch (e: Exception) {
            Log.w(TAG, "Backend refresh failed transiently (keeping session): ${e.message}")
            val directOk = refreshViaSupabaseDirect(storage, refreshToken)
            if (directOk == RefreshOutcome.SUCCESS) return true
            if (directOk == RefreshOutcome.INVALID_TOKEN) {
                clearLocalSessionState(storage)
                return false
            }
        }
        return false
    }

    private enum class RefreshOutcome { SUCCESS, INVALID_TOKEN, TRANSIENT_ERROR }

    private fun refreshViaSupabaseDirect(
        storage: SecureAuthStorage,
        refreshToken: String
    ): RefreshOutcome {
        return try {
            val url = "${BuildConfig.SUPABASE_URL.trimEnd('/')}/auth/v1/token?grant_type=refresh_token"
            val payload = JSONObject().put("refresh_token", refreshToken).toString()
            val req = Request.Builder()
                .url(url)
                .header("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
                .header("Content-Type", "application/json")
                .post(payload.toRequestBody("application/json".toMediaType()))
                .build()
            RetrofitClient.externalHttpClient.newCall(req).execute().use { res ->
                if (res.isSuccessful) {
                    val body = res.body?.string() ?: return RefreshOutcome.TRANSIENT_ERROR
                    val json = JSONObject(body)
                    val access = json.optString("access_token")
                    val nextRefresh = json.optString("refresh_token").ifBlank { refreshToken }
                    val expiresIn = json.optLong("expires_in", 3600L)
                    if (access.isNotBlank()) {
                        val exp = (System.currentTimeMillis() / 1000L) + expiresIn
                        storage.updateTokens(access, nextRefresh, exp)
                        return RefreshOutcome.SUCCESS
                    }
                }
                if (res.code == 400 || res.code == 401 || res.code == 403) {
                    val errText = res.body?.string().orEmpty().lowercase()
                    if (errText.contains("invalid") || errText.contains("expired") ||
                        errText.contains("not found") || res.code == 401 || res.code == 403
                    ) {
                        return RefreshOutcome.INVALID_TOKEN
                    }
                }
                RefreshOutcome.TRANSIENT_ERROR
            }
        } catch (_: Exception) {
            RefreshOutcome.TRANSIENT_ERROR
        }
    }

    suspend fun hydrateUserData() = coroutineScope {
        val ctx = appContext ?: RetrofitClient.getAppContext() ?: return@coroutineScope
        val storage = SecureAuthStorage.getInstance(ctx)
        if (!storage.isLoggedIn()) return@coroutineScope

        _isHydrating.value = true
        try {
            // Hydrate /api/auth/me first (and retry once on 401 after refresh)
            val meJob = async { fetchAndApplyMe(storage) }
            val historyJob = async { refreshWatchHistory() }
            val watchlistJob = async { refreshWatchlist() }
            val likesJob = async { refreshLikes() }
            val foldersJob = async { refreshFolders() }

            meJob.await()
            historyJob.await()
            watchlistJob.await()
            likesJob.await()
            foldersJob.await()

            hydrateMissingSessionMedia()
        } finally {
            _isHydrating.value = false
        }
    }

    private suspend fun hydrateMissingSessionMedia() {
        val missingHistoryIds = _continueWatching.value
            .filter {
                it.anime.poster.isNullOrBlank() ||
                    it.anime.cover.isNullOrBlank() ||
                    it.anime.title.startsWith("Anime #")
            }
            .map { it.anime.anilistId }

        val missingWatchlistIds = _watchlist.value
            .filter {
                it.posterUrl.isNullOrBlank() ||
                    it.animeTitle.isNullOrBlank() ||
                    it.animeTitle.startsWith("Anime #")
            }
            .map { it.animeId }

        val missingLikedIds = _likedIds.value.filter { id ->
            val inCw = _continueWatching.value.any { it.anime.anilistId == id && !it.anime.poster.isNullOrBlank() }
            val inWl = _watchlist.value.any { it.animeId == id && !it.posterUrl.isNullOrBlank() }
            !inCw && !inWl && hydratedMediaCache[id]?.poster.isNullOrBlank()
        }

        val allMissing = (missingHistoryIds + missingWatchlistIds + missingLikedIds)
            .filter { it > 0 }
            .distinct()

        if (allMissing.isEmpty()) return

        val toFetch = allMissing.filter { hydratedMediaCache[it] == null }
        if (toFetch.isNotEmpty()) {
            for (chunk in toFetch.chunked(50)) {
                try {
                    val resp = AniListRetrofitClient.api.browseAnime(
                        AniListGraphQLRequest(
                            query = AniListQueries.BROWSE_ANIME,
                            variables = mapOf(
                                "page" to 1,
                                "perPage" to chunk.size,
                                "id_in" to chunk
                            )
                        )
                    )
                    if (resp.isSuccessful) {
                        val mapped = resp.body()?.data?.Page?.media.orEmpty()
                            .map { AnimeMapper.mapAniListAnime(it) }
                        for (anime in mapped) {
                            hydratedMediaCache[anime.anilistId] = anime
                        }
                    } else {
                        Log.w(TAG, "hydrateMissingSessionMedia HTTP ${resp.code()}")
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "hydrateMissingSessionMedia failed: ${e.message}", e)
                }
            }
        }

        if (_continueWatching.value.isNotEmpty()) {
            _continueWatching.value = _continueWatching.value.map { item ->
                val rich = hydratedMediaCache[item.anime.anilistId] ?: return@map item
                val mergedAnime = item.anime.copy(
                    title = item.anime.title.takeUnless { it.startsWith("Anime #") } ?: rich.title,
                    poster = item.anime.poster?.takeIf { it.isNotBlank() } ?: rich.poster,
                    cover = item.anime.cover?.takeIf { it.isNotBlank() } ?: rich.cover ?: rich.poster,
                    banner = item.anime.banner?.takeIf { it.isNotBlank() } ?: rich.banner ?: rich.poster,
                    totalEpisodes = item.anime.totalEpisodes ?: rich.totalEpisodes,
                    availableEpisodes = item.anime.availableEpisodes ?: rich.availableEpisodes,
                    genres = item.anime.genres?.takeIf { it.isNotEmpty() } ?: rich.genres,
                    rating = item.anime.rating ?: rich.rating,
                    malId = item.anime.malId ?: rich.malId
                )
                item.copy(
                    anime = mergedAnime,
                    watchProgress = item.watchProgress.copy(anime = mergedAnime)
                )
            }
        }

        if (_watchlist.value.isNotEmpty()) {
            _watchlist.value = _watchlist.value.map { entry ->
                val rich = hydratedMediaCache[entry.animeId] ?: return@map entry
                entry.copy(
                    animeTitle = entry.animeTitle?.takeIf { it.isNotBlank() && !it.startsWith("Anime #") } ?: rich.title,
                    posterUrl = entry.posterUrl?.takeIf { it.isNotBlank() } ?: rich.poster,
                    format = entry.format?.takeIf { it.isNotBlank() } ?: rich.type
                )
            }
        }
    }

    private suspend fun fetchAndApplyMe(storage: SecureAuthStorage) {
        try {
            var resp = RetrofitClient.api.getMe()
            if (resp.code() == 401) {
                if (refreshAccessTokenIfNeeded()) {
                    resp = RetrofitClient.api.getMe()
                } else {
                    return
                }
            }
            if (resp.isSuccessful && resp.body()?.isSuccess == true) {
                val me = resp.body()?.data
                val supaUser = me?.user
                val profile = me?.profile
                if (supaUser != null) {
                    val displayName = profile?.displayName?.takeIf { it.isNotBlank() }
                        ?: profile?.username?.takeIf { it.isNotBlank() }
                        ?: (supaUser.userMetadata?.get("username") as? String)
                        ?: (supaUser.userMetadata?.get("full_name") as? String)
                        ?: supaUser.email?.substringBefore("@")
                        ?: storage.getUserName()
                        ?: "User"
                    val email = supaUser.email ?: profile?.email ?: storage.getUserEmail().orEmpty()
                    val avatar = profile?.avatarUrl
                        ?: (supaUser.userMetadata?.get("avatar_url") as? String)
                        ?: (supaUser.userMetadata?.get("picture") as? String)
                    val token = storage.getToken().orEmpty()
                    storage.saveUserSession(
                        userId = supaUser.id,
                        email = email,
                        username = displayName,
                        token = token,
                        avatarUrl = avatar
                    )
                    _currentUser.value = UserDto(
                        id = supaUser.id,
                        username = displayName,
                        email = email,
                        avatar = avatar,
                        bannerUrl = profile?.bannerUrl,
                        bio = profile?.bio
                    )
                }
            }
        } catch (e: Exception) {
            Log.d(TAG, "Non-fatal /api/auth/me error (keeping cached session): ${e.message}")
        }
    }

    suspend fun refreshWatchHistory() {
        val ctx = appContext ?: RetrofitClient.getAppContext() ?: return
        val storage = SecureAuthStorage.getInstance(ctx)
        if (!storage.isLoggedIn()) return

        try {
            var resp = RetrofitClient.api.getWatchHistory()
            if (resp.code() == 401 && refreshAccessTokenIfNeeded()) {
                resp = RetrofitClient.api.getWatchHistory()
            }
            if (resp.isSuccessful && resp.body()?.isSuccess == true) {
                val raw = resp.body()?.data.orEmpty()
                val mapped = raw.map { item ->
                    val cachedRich = hydratedMediaCache[item.animeId]
                    val resolvedTitle = item.animeTitle?.takeIf { it.isNotBlank() && !it.startsWith("Anime #") }
                        ?: cachedRich?.title
                        ?: "Anime #${item.animeId}"
                    val resolvedPoster = item.posterUrl?.takeIf { it.isNotBlank() }
                        ?: item.coverImage?.takeIf { it.isNotBlank() }
                        ?: cachedRich?.poster
                    val resolvedCover = item.coverImage?.takeIf { it.isNotBlank() }
                        ?: resolvedPoster
                        ?: cachedRich?.cover
                    val resolvedBanner = item.bannerImage?.takeIf { it.isNotBlank() }
                        ?: resolvedCover
                        ?: cachedRich?.banner
                    val anime = Anime(
                        id = item.animeId.toString(),
                        anilistId = item.animeId,
                        title = resolvedTitle,
                        poster = resolvedPoster,
                        cover = resolvedCover,
                        banner = resolvedBanner,
                        routeId = item.routeId ?: item.slug,
                        type = item.format ?: cachedRich?.type ?: "TV",
                        totalEpisodes = cachedRich?.totalEpisodes,
                        availableEpisodes = cachedRich?.availableEpisodes,
                        rating = cachedRich?.rating,
                        genres = cachedRich?.genres,
                        malId = cachedRich?.malId
                    )
                    val completed = item.durationSeconds > 0 &&
                        item.progressSeconds >= (item.durationSeconds * 0.9).toInt()
                    ContinueWatchingItem(
                        watchProgress = WatchProgressDto(
                            id = "${item.animeId}-${item.episodeNumber}",
                            userId = storage.getUserId().orEmpty(),
                            anilistId = item.animeId,
                            episodeNumber = item.episodeNumber,
                            progressSeconds = item.progressSeconds,
                            durationSeconds = item.durationSeconds,
                            completed = completed,
                            createdAt = item.updatedAt,
                            updatedAt = item.updatedAt,
                            anime = anime
                        ),
                        anime = anime,
                        updatedAt = item.updatedAt
                    )
                }
                _continueWatching.value = mapped
                hydrateMissingSessionMedia()
            }
        } catch (e: Exception) {
            Log.d(TAG, "refreshWatchHistory non-fatal error: ${e.message}")
        }
    }

    suspend fun refreshWatchlist() {
        val ctx = appContext ?: RetrofitClient.getAppContext() ?: return
        val storage = SecureAuthStorage.getInstance(ctx)
        if (!storage.isLoggedIn()) return

        try {
            var resp = RetrofitClient.api.getWatchlist()
            if (resp.code() == 401 && refreshAccessTokenIfNeeded()) {
                resp = RetrofitClient.api.getWatchlist()
            }
            if (resp.isSuccessful && resp.body()?.isSuccess == true) {
                _watchlist.value = resp.body()?.data.orEmpty().map { entry ->
                    val cachedRich = hydratedMediaCache[entry.animeId]
                    if (cachedRich == null) entry
                    else entry.copy(
                        animeTitle = entry.animeTitle?.takeIf { it.isNotBlank() && !it.startsWith("Anime #") } ?: cachedRich.title,
                        posterUrl = entry.posterUrl?.takeIf { it.isNotBlank() } ?: cachedRich.poster,
                        format = entry.format?.takeIf { it.isNotBlank() } ?: cachedRich.type
                    )
                }
            }
        } catch (e: Exception) {
            Log.d(TAG, "refreshWatchlist non-fatal error: ${e.message}")
        }
    }

    suspend fun refreshLikes() {
        val ctx = appContext ?: RetrofitClient.getAppContext() ?: return
        val storage = SecureAuthStorage.getInstance(ctx)
        if (!storage.isLoggedIn()) return

        try {
            var resp = RetrofitClient.api.getLikedAnimes()
            if (resp.code() == 401 && refreshAccessTokenIfNeeded()) {
                resp = RetrofitClient.api.getLikedAnimes()
            }
            if (resp.isSuccessful && resp.body()?.isSuccess == true) {
                _likedIds.value = resp.body()?.data.orEmpty().toSet()
            }
        } catch (e: Exception) {
            Log.d(TAG, "refreshLikes non-fatal error: ${e.message}")
        }
    }

    suspend fun refreshNotifications() {
        try {
            val resp = RetrofitClient.api.getRecentNotifications(limit = 20)
            if (resp.isSuccessful && resp.body()?.isSuccess == true) {
                _notifications.value = resp.body()?.data.orEmpty()
                recomputeUnreadNotifications()
            }
        } catch (_: Exception) {
        }
    }

    fun markNotificationsSeen() {
        val latestTs = _notifications.value.maxOfOrNull { notificationTimestampMillis(it) } ?: 0L
        val seenAt = maxOf(System.currentTimeMillis(), latestTs)
        _lastSeenNotifAt.value = seenAt
        _hasUnreadNotifications.value = false
        appContext?.let { ctx ->
            scope.launch {
                PlayerPreferencesStore.getInstance(ctx).setLastSeenNotifAt(seenAt)
            }
        }
    }

    private fun recomputeUnreadNotifications() {
        val list = _notifications.value
        if (list.isEmpty()) {
            _hasUnreadNotifications.value = false
            return
        }
        val lastSeen = _lastSeenNotifAt.value
        _hasUnreadNotifications.value = if (lastSeen <= 0L) {
            true
        } else {
            list.any { notificationTimestampMillis(it) > lastSeen }
        }
    }

    private fun notificationTimestampMillis(item: EpisodeNotificationDto): Long {
        val rawDate = item.availableAt?.takeIf { it.isNotBlank() } ?: item.createdAt?.takeIf { it.isNotBlank() }
        if (rawDate != null) {
            val parsed = parseIsoUtcMillis(rawDate)
            if (parsed > 0L) return parsed
        }
        return if (item.airingAt > 0L) item.airingAt * 1000L else 0L
    }

    private fun parseIsoUtcMillis(raw: String): Long {
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'"
        )
        for (pattern in patterns) {
            try {
                val fmt = java.text.SimpleDateFormat(pattern, java.util.Locale.US).apply {
                    timeZone = java.util.TimeZone.getTimeZone("UTC")
                }
                val date = fmt.parse(raw)
                if (date != null) return date.time
            } catch (_: Exception) {
            }
        }
        return 0L
    }

    suspend fun upsertWatchlistStatus(anime: Anime, status: WatchStatus): Result<Unit> {
        val ctx = appContext ?: RetrofitClient.getAppContext()
            ?: return Result.failure(Exception("Not initialized"))
        if (!SecureAuthStorage.getInstance(ctx).isLoggedIn()) {
            return Result.failure(Exception("AUTH_REQUIRED"))
        }

        return try {
            var resp = RetrofitClient.api.updateWatchlist(
                UpsertWatchlistRequest(
                    animeId = anime.anilistId,
                    animeTitle = anime.title,
                    posterUrl = anime.poster ?: anime.cover,
                    format = anime.type ?: "TV",
                    status = status.apiValue
                )
            )
            if (resp.code() == 401 && refreshAccessTokenIfNeeded()) {
                resp = RetrofitClient.api.updateWatchlist(
                    UpsertWatchlistRequest(
                        animeId = anime.anilistId,
                        animeTitle = anime.title,
                        posterUrl = anime.poster ?: anime.cover,
                        format = anime.type ?: "TV",
                        status = status.apiValue
                    )
                )
            }
            if (resp.isSuccessful && resp.body()?.success == true) {
                val updated = _watchlist.value.filterNot { it.animeId == anime.anilistId } +
                    WatchlistEntryDto(
                        id = "${anime.anilistId}",
                        animeId = anime.anilistId,
                        animeTitle = anime.title,
                        posterUrl = anime.poster ?: anime.cover,
                        format = anime.type,
                        status = status.apiValue
                    )
                _watchlist.value = updated
                Result.success(Unit)
            } else {
                Result.failure(Exception(resp.body()?.error ?: "Failed to update watchlist"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun removeFromWatchlist(anilistId: Int): Result<Unit> {
        val ctx = appContext ?: RetrofitClient.getAppContext()
            ?: return Result.failure(Exception("Not initialized"))
        if (!SecureAuthStorage.getInstance(ctx).isLoggedIn()) {
            return Result.failure(Exception("AUTH_REQUIRED"))
        }
        return try {
            var resp = RetrofitClient.api.removeFromWatchlist(anilistId)
            if (resp.code() == 401 && refreshAccessTokenIfNeeded()) {
                resp = RetrofitClient.api.removeFromWatchlist(anilistId)
            }
            if (resp.isSuccessful) {
                _watchlist.value = _watchlist.value.filterNot { it.animeId == anilistId }
                val affectedFolders = _folders.value.filter { folderContainsAnimeId(it, anilistId) }
                if (affectedFolders.isNotEmpty()) {
                    _folders.value = _folders.value.map { folder ->
                        if (folderContainsAnimeId(folder, anilistId)) {
                            folder.copy(itemIds = removeAnimeIdFromList(folder.itemIds, anilistId))
                        } else {
                            folder
                        }
                    }
                    affectedFolders.forEach { folder ->
                        val updatedIds = removeAnimeIdFromList(folder.itemIds, anilistId)
                        scope.launch {
                            runCatching {
                                RetrofitClient.api.upsertLibraryFolder(
                                    folder.folderId,
                                    UpsertLibraryFolderRequest(folder.folderId, folder.name, updatedIds)
                                )
                            }
                        }
                    }
                }
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to remove from watchlist"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleLike(anilistId: Int): Result<Boolean> {
        val ctx = appContext ?: RetrofitClient.getAppContext()
            ?: return Result.failure(Exception("Not initialized"))
        if (!SecureAuthStorage.getInstance(ctx).isLoggedIn()) {
            return Result.failure(Exception("AUTH_REQUIRED"))
        }
        val currentlyLiked = _likedIds.value.contains(anilistId)
        return try {
            var resp = if (currentlyLiked) {
                RetrofitClient.api.unlikeAnime(anilistId)
            } else {
                RetrofitClient.api.likeAnime(anilistId)
            }
            if (resp.code() == 401 && refreshAccessTokenIfNeeded()) {
                resp = if (currentlyLiked) {
                    RetrofitClient.api.unlikeAnime(anilistId)
                } else {
                    RetrofitClient.api.likeAnime(anilistId)
                }
            }
            if (resp.isSuccessful && resp.body()?.isSuccess == true) {
                val nowLiked = resp.body()?.data?.userLiked ?: !currentlyLiked
                _likedIds.value = if (nowLiked) _likedIds.value + anilistId else _likedIds.value - anilistId
                Result.success(nowLiked)
            } else {
                Result.failure(Exception("Unable to update favorite status"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun recordHistory(
        anime: Anime,
        episodeNumber: Int,
        progressSeconds: Int,
        durationSeconds: Int
    ) {
        val ctx = appContext ?: RetrofitClient.getAppContext() ?: return
        val storage = SecureAuthStorage.getInstance(ctx)
        if (!storage.isLoggedIn()) return

        // Optimistic update so Continue Watching reflects immediately
        val updatedItem = ContinueWatchingItem(
            watchProgress = WatchProgressDto(
                id = "${anime.anilistId}-$episodeNumber",
                userId = storage.getUserId().orEmpty(),
                anilistId = anime.anilistId,
                episodeNumber = episodeNumber,
                progressSeconds = progressSeconds,
                durationSeconds = durationSeconds,
                completed = durationSeconds > 0 && progressSeconds >= (durationSeconds * 0.9).toInt(),
                createdAt = null,
                updatedAt = "Just now",
                anime = anime
            ),
            anime = anime,
            updatedAt = "Just now"
        )
        _continueWatching.value = listOf(updatedItem) +
            _continueWatching.value.filterNot { it.anime.anilistId == anime.anilistId }

        try {
            val req = RecordWatchHistoryRequest(
                animeId = anime.anilistId,
                animeTitle = anime.title,
                routeId = anime.routeId ?: anime.anilistId.toString(),
                coverImage = anime.cover ?: anime.poster,
                bannerImage = anime.banner ?: anime.cover ?: anime.poster,
                episodeNumber = episodeNumber,
                progressSeconds = progressSeconds,
                durationSeconds = durationSeconds
            )
            var resp = RetrofitClient.api.recordWatchHistory(req)
            if (resp.code() == 401 && refreshAccessTokenIfNeeded()) {
                RetrofitClient.api.recordWatchHistory(req)
            }
        } catch (_: Exception) {
        }
    }

    suspend fun clearHistory(): Result<Unit> {
        val ctx = appContext ?: RetrofitClient.getAppContext()
            ?: return Result.failure(Exception("Not initialized"))
        if (!SecureAuthStorage.getInstance(ctx).isLoggedIn()) {
            return Result.failure(Exception("AUTH_REQUIRED"))
        }
        return try {
            var resp = RetrofitClient.api.clearWatchHistory()
            if (resp.code() == 401 && refreshAccessTokenIfNeeded()) {
                resp = RetrofitClient.api.clearWatchHistory()
            }
            if (resp.isSuccessful) {
                _continueWatching.value = emptyList()
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to clear history"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun signOut() {
        val ctx = appContext ?: RetrofitClient.getAppContext()
        try {
            RetrofitClient.api.logout()
        } catch (_: Exception) {
        }
        if (ctx != null) {
            clearLocalSessionState(SecureAuthStorage.getInstance(ctx))
        } else {
            _currentUser.value = null
            _continueWatching.value = emptyList()
            _watchlist.value = emptyList()
            _likedIds.value = emptySet()
            _folders.value = emptyList()
        }
    }

    private fun clearLocalSessionState(storage: SecureAuthStorage) {
        storage.clearSession()
        _currentUser.value = null
        _continueWatching.value = emptyList()
        _watchlist.value = emptyList()
        _likedIds.value = emptySet()
        _folders.value = emptyList()
    }

    private suspend fun refreshFolders() {
        val defaultFav = LibraryFolderDto(
            folderId = "favorites",
            name = "All-Time Favorites",
            itemIds = emptyList()
        )
        try {
            var resp = RetrofitClient.api.getLibraryFolders()
            if (resp.code() == 401 && refreshAccessTokenIfNeeded()) {
                resp = RetrofitClient.api.getLibraryFolders()
            }
            if (resp.isSuccessful && resp.body()?.success == true) {
                val remote = resp.body()?.data.orEmpty()
                _folders.value = if (remote.any { it.folderId == defaultFav.folderId }) {
                    remote
                } else {
                    listOf(defaultFav) + remote
                }
            } else if (_folders.value.isEmpty()) {
                _folders.value = listOf(defaultFav)
            }
        } catch (e: Exception) {
            Log.d(TAG, "refreshFolders non-fatal error: ${e.message}")
            if (_folders.value.isEmpty()) {
                _folders.value = listOf(defaultFav)
            }
        }
    }

    fun folderContainsAnime(folder: LibraryFolderDto, anime: Anime): Boolean {
        return folderContainsAnimeId(folder, anime.anilistId, anime.routeId)
    }

    private fun folderContainsAnimeId(
        folder: LibraryFolderDto,
        anilistId: Int,
        routeId: String? = null
    ): Boolean {
        return folder.itemIds.any { raw ->
            raw == routeId ||
                raw == anilistId.toString() ||
                extractNumericAnimeIdFromRouteId(raw) == anilistId
        }
    }

    private fun removeAnimeIdFromList(
        itemIds: List<String>,
        anilistId: Int,
        routeId: String? = null
    ): List<String> {
        return itemIds.filterNot { raw ->
            raw == routeId ||
                raw == anilistId.toString() ||
                extractNumericAnimeIdFromRouteId(raw) == anilistId
        }
    }

    private fun buildAnimeFolderItemKey(anime: Anime): String {
        val explicit = anime.routeId?.trim()?.takeIf { it.isNotEmpty() }
        if (explicit != null) return explicit
        val slug = anime.title.lowercase()
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
        return if (slug.isNotEmpty() && !anime.title.startsWith("Anime #")) {
            "$slug-${anime.anilistId}"
        } else {
            anime.anilistId.toString()
        }
    }

    private fun extractNumericAnimeIdFromRouteId(raw: String): Int? {
        val clean = raw.trim()
        clean.toIntOrNull()?.takeIf { it > 0 }?.let { return it }
        if (Regex("-(season|part|cour|stage)-\\d+$", RegexOption.IGNORE_CASE).containsMatchIn(clean)) {
            return null
        }
        val suffixed = Regex("-(\\d+)-(?=[a-z0-9]*[a-z])[a-z0-9]{4,10}$", RegexOption.IGNORE_CASE).find(clean)
        if (suffixed != null) return suffixed.groupValues[1].toIntOrNull()?.takeIf { it > 0 }
        val trailing = Regex("-(\\d+)$").find(clean)
        return trailing?.groupValues?.get(1)?.toIntOrNull()?.takeIf { it > 0 }
    }

    suspend fun toggleAnimeInFolder(folderId: String, anime: Anime): Result<Boolean> {
        val ctx = appContext ?: RetrofitClient.getAppContext()
            ?: return Result.failure(Exception("Not initialized"))
        if (!SecureAuthStorage.getInstance(ctx).isLoggedIn()) {
            return Result.failure(Exception("AUTH_REQUIRED"))
        }

        val prevFolders = _folders.value
        val existing = prevFolders.firstOrNull { it.folderId == folderId }
            ?: if (folderId == "favorites") {
                LibraryFolderDto(folderId = "favorites", name = "All-Time Favorites", itemIds = emptyList())
            } else {
                return Result.failure(Exception("Folder not found"))
            }

        val currentlyInFolder = folderContainsAnime(existing, anime)
        val newItemIds = if (currentlyInFolder) {
            removeAnimeIdFromList(existing.itemIds, anime.anilistId, anime.routeId)
        } else {
            (existing.itemIds + buildAnimeFolderItemKey(anime)).distinct()
        }
        val updatedFolder = existing.copy(itemIds = newItemIds)

        _folders.value = if (prevFolders.any { it.folderId == folderId }) {
            prevFolders.map { if (it.folderId == folderId) updatedFolder else it }
        } else {
            listOf(updatedFolder) + prevFolders
        }

        return try {
            val req = UpsertLibraryFolderRequest(
                folderId = updatedFolder.folderId,
                name = updatedFolder.name,
                itemIds = updatedFolder.itemIds
            )
            var resp = RetrofitClient.api.upsertLibraryFolder(updatedFolder.folderId, req)
            if (resp.code() == 401 && refreshAccessTokenIfNeeded()) {
                resp = RetrofitClient.api.upsertLibraryFolder(updatedFolder.folderId, req)
            }
            if (resp.isSuccessful && resp.body()?.success == true) {
                Result.success(!currentlyInFolder)
            } else {
                val errCode = resp.body()?.errorCode
                if (errCode == "FOLDERS_TABLE_NOT_MIGRATED") {
                    Result.success(!currentlyInFolder)
                } else {
                    _folders.value = prevFolders
                    Result.failure(Exception(resp.body()?.error ?: "Unable to update folder"))
                }
            }
        } catch (e: Exception) {
            _folders.value = prevFolders
            Result.failure(e)
        }
    }

    suspend fun createFolder(name: String, initialAnime: Anime? = null): Result<LibraryFolderDto> {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return Result.failure(Exception("Folder name is required"))
        val ctx = appContext ?: RetrofitClient.getAppContext()
            ?: return Result.failure(Exception("Not initialized"))
        if (!SecureAuthStorage.getInstance(ctx).isLoggedIn()) {
            return Result.failure(Exception("AUTH_REQUIRED"))
        }

        val prevFolders = _folders.value
        val folderId = "folder-${java.lang.Long.toString(System.currentTimeMillis(), 36)}"
        val initialItems = if (initialAnime != null) listOf(buildAnimeFolderItemKey(initialAnime)) else emptyList()
        val newFolder = LibraryFolderDto(
            folderId = folderId,
            name = cleanName,
            itemIds = initialItems
        )
        _folders.value = prevFolders + newFolder

        return try {
            val req = UpsertLibraryFolderRequest(
                folderId = newFolder.folderId,
                name = newFolder.name,
                itemIds = newFolder.itemIds
            )
            var resp = RetrofitClient.api.upsertLibraryFolder(newFolder.folderId, req)
            if (resp.code() == 401 && refreshAccessTokenIfNeeded()) {
                resp = RetrofitClient.api.upsertLibraryFolder(newFolder.folderId, req)
            }
            if (resp.isSuccessful && resp.body()?.success == true) {
                Result.success(newFolder)
            } else {
                val errCode = resp.body()?.errorCode
                if (errCode == "FOLDERS_TABLE_NOT_MIGRATED") {
                    Result.success(newFolder)
                } else {
                    _folders.value = prevFolders
                    Result.failure(Exception(resp.body()?.error ?: "Unable to create folder"))
                }
            }
        } catch (e: Exception) {
            _folders.value = prevFolders
            Result.failure(e)
        }
    }

    private fun isJwtExpiring(token: String, storedExpiresAt: Long, nowSec: Long): Boolean {
        if (storedExpiresAt > 0L && storedExpiresAt <= nowSec + 90L) return true
        return try {
            val parts = token.split(".")
            if (parts.size != 3) return false
            val payload = String(Base64.decode(parts[1], Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING))
            val exp = JSONObject(payload).optLong("exp", 0L)
            exp > 0L && exp <= nowSec + 90L
        } catch (_: Exception) {
            false
        }
    }

    private fun decodeEmailFromJwt(token: String): String? = decodeClaim(token, "email")
    private fun decodeSubFromJwt(token: String): String? = decodeClaim(token, "sub")

    private fun decodeClaim(token: String, key: String): String? {
        return try {
            val parts = token.split(".")
            if (parts.size != 3) return null
            val payload = String(Base64.decode(parts[1], Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING))
            JSONObject(payload).optString(key).takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    private fun parseQueryString(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return raw.split("&").mapNotNull { pair ->
            val idx = pair.indexOf('=')
            if (idx <= 0) null
            else Uri.decode(pair.substring(0, idx)) to Uri.decode(pair.substring(idx + 1))
        }.toMap()
    }
}
