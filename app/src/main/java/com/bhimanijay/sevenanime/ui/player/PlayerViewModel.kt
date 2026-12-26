package com.bhimanijay.sevenanime.ui.player

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bhimanijay.sevenanime.data.local.SessionStore
import com.bhimanijay.sevenanime.data.model.Anime
import com.bhimanijay.sevenanime.data.model.PlaybackSource
import com.bhimanijay.sevenanime.data.model.SkipSegment
import com.bhimanijay.sevenanime.data.player.PlaybackResolver
import com.bhimanijay.sevenanime.data.repository.HomeRepository
import com.bhimanijay.sevenanime.data.repository.ProgressRepository
import com.bhimanijay.sevenanime.data.repository.SkipTimesRepository
import com.bhimanijay.sevenanime.data.repository.TitleLogoResolver
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class PlayerState(
    val anime: Anime? = null,
    val titleLogoUrl: String? = null,
    val currentEpisodeNumber: Int = 1,
    val currentEpisodeTitle: String? = null,
    val totalEpisodes: Int = 1,
    val server: String = "server1",
    val language: String = "sub", // "sub" or "dub"
    val selectedLangCode: String? = null, // e.g. "hin", "tam", "eng" for Server 2
    val playbackSource: PlaybackSource = PlaybackSource.Unsupported("Connecting to stream..."),
    val skipSegments: List<SkipSegment> = emptyList(),
    val resumePositionSec: Int = 0,
    val progressSeconds: Int = 0,
    val durationSeconds: Int = 0,
    val isLoadingStream: Boolean = true
)

class PlayerViewModel(
    private val homeRepository: HomeRepository = HomeRepository(),
    private val progressRepository: ProgressRepository = ProgressRepository()
) : ViewModel() {

    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    private var playbackJob: Job? = null
    private var skipJob: Job? = null
    private var requestGeneration: Long = 0L

    fun loadPlayback(
        anilistId: Int,
        episodeNumber: Int = 1,
        server: String = _state.value.server,
        language: String = _state.value.language,
        preferredLangCode: String? = _state.value.selectedLangCode,
        preserveResumeSec: Int? = null
    ) {
        val safeEpisode = episodeNumber.coerceAtLeast(1)
        val safeServer = server.ifBlank { "server1" }
        val safeLanguage = if (language.equals("dub", ignoreCase = true)) "dub" else "sub"

        requestGeneration += 1
        val currentRequest = requestGeneration
        playbackJob?.cancel()
        skipJob?.cancel()

        val savedResume = preserveResumeSec ?: findSavedResumeSeconds(anilistId, safeEpisode)
        val cachedSnapshot = _state.value.anime?.takeIf { it.anilistId == anilistId }
            ?: SessionStore.getHydratedAnimeSnapshot(anilistId)
            ?: SessionStore.continueWatching.value.find { it.anime.anilistId == anilistId }?.anime
        val seedEpisodes = maxOf(
            cachedSnapshot?.totalEpisodes ?: 0,
            cachedSnapshot?.availableEpisodes ?: 0,
            cachedSnapshot?.episodes?.size ?: 0,
            safeEpisode
        ).coerceAtLeast(1)

        _state.value = _state.value.copy(
            anime = cachedSnapshot,
            currentEpisodeNumber = safeEpisode,
            totalEpisodes = if (cachedSnapshot != null) seedEpisodes else _state.value.totalEpisodes.coerceAtLeast(safeEpisode),
            server = safeServer,
            language = safeLanguage,
            selectedLangCode = preferredLangCode,
            isLoadingStream = true,
            resumePositionSec = savedResume,
            playbackSource = PlaybackSource.Unsupported("Connecting to ${serverLabel(safeServer)}...")
        )

        playbackJob = viewModelScope.launch {
            try {
                // Fetch details, logo, and stream concurrently so UI updates as soon as details arrive
                val detailsDeferred = async {
                    homeRepository.getAnimeDetails(anilistId).getOrElse { err ->
                        Log.e("PlayerViewModel", "getAnimeDetails($anilistId) failed: ${err.message}", err)
                        null
                    }
                }
                val logoDeferred = async {
                    runCatching { TitleLogoResolver.resolveLogo(anilistId) }.getOrNull()
                }

                // Resolve anime metadata first for malId/tmdbId, while also supporting fast stream resolution
                val anime = detailsDeferred.await() ?: cachedSnapshot
                if (currentRequest != requestGeneration) return@launch

                val totalEpisodes = maxOf(
                    anime?.totalEpisodes ?: 0,
                    anime?.availableEpisodes ?: 0,
                    anime?.episodes?.size ?: 0,
                    safeEpisode
                ).coerceAtLeast(1)

                val matchedEp = anime?.episodes?.find { it.number == safeEpisode }
                val epTitle = matchedEp?.title

                _state.value = _state.value.copy(
                    anime = anime,
                    titleLogoUrl = anime?.logoUrl ?: _state.value.titleLogoUrl,
                    totalEpisodes = totalEpisodes,
                    currentEpisodeTitle = epTitle
                )

                val streamDeferred = async {
                    PlaybackResolver.resolvePlaybackSource(
                        server = safeServer,
                        anilistId = anilistId,
                        malId = anime?.malId,
                        tmdbId = anime?.tmdbId,
                        seasonNumber = matchedEp?.seasonNumber,
                        episodeNumber = safeEpisode,
                        language = safeLanguage,
                        preferredLangCode = preferredLangCode
                    )
                }

                val resolvedLogo = logoDeferred.await() ?: anime?.logoUrl
                if (currentRequest == requestGeneration && !resolvedLogo.isNullOrBlank()) {
                    _state.value = _state.value.copy(titleLogoUrl = resolvedLogo)
                }

                val source = streamDeferred.await()
                if (currentRequest != requestGeneration) return@launch

                val direct = source as? PlaybackSource.Direct
                val initialSkip = if (direct != null) {
                    SkipTimesRepository.buildStreamSegments(direct.intro, direct.outro)
                } else {
                    emptyList()
                }

                _state.value = _state.value.copy(
                    playbackSource = source,
                    selectedLangCode = direct?.selectedLanguage ?: preferredLangCode,
                    skipSegments = initialSkip,
                    isLoadingStream = false
                )

                // 3. Asynchronously resolve AniSkip + AnimeSkip fallback skip-times
                if (direct != null) {
                    resolveSkipSegmentsAsync(
                        generation = currentRequest,
                        anilistId = anilistId,
                        malId = anime?.malId,
                        episodeNumber = safeEpisode,
                        episodeLengthSec = (matchedEp?.durationMinutes ?: 24) * 60,
                        direct = direct
                    )
                }
            } catch (c: CancellationException) {
                throw c
            } catch (e: Exception) {
                if (currentRequest != requestGeneration) return@launch
                _state.value = _state.value.copy(
                    isLoadingStream = false,
                    playbackSource = PlaybackSource.Unsupported(
                        e.message?.takeIf { it.isNotBlank() } ?: "Unable to load playback."
                    )
                )
            }
        }
    }

    fun refreshSkipTimesForDuration(durationSec: Int) {
        val snapshot = _state.value
        val anime = snapshot.anime ?: return
        val direct = snapshot.playbackSource as? PlaybackSource.Direct ?: return
        if (durationSec <= 0) return

        resolveSkipSegmentsAsync(
            generation = requestGeneration,
            anilistId = anime.anilistId,
            malId = anime.malId,
            episodeNumber = snapshot.currentEpisodeNumber,
            episodeLengthSec = durationSec,
            direct = direct
        )
    }

    private fun resolveSkipSegmentsAsync(
        generation: Long,
        anilistId: Int,
        malId: Int?,
        episodeNumber: Int,
        episodeLengthSec: Int,
        direct: PlaybackSource.Direct
    ) {
        skipJob?.cancel()
        skipJob = viewModelScope.launch {
            val segments = SkipTimesRepository.resolveSkipSegments(
                anilistId = anilistId,
                malId = malId,
                episodeNumber = episodeNumber,
                episodeLengthSec = episodeLengthSec,
                streamIntro = direct.intro,
                streamOutro = direct.outro
            )
            if (generation == requestGeneration && segments.isNotEmpty()) {
                _state.value = _state.value.copy(skipSegments = segments)
            }
        }
    }

    fun selectEpisode(episodeNumber: Int) {
        val anime = _state.value.anime ?: return
        loadPlayback(
            anilistId = anime.anilistId,
            episodeNumber = episodeNumber,
            server = _state.value.server,
            language = _state.value.language,
            preferredLangCode = _state.value.selectedLangCode
        )
    }

    fun selectServer(newServer: String, currentPositionSec: Int = 0) {
        val anime = _state.value.anime ?: return
        loadPlayback(
            anilistId = anime.anilistId,
            episodeNumber = _state.value.currentEpisodeNumber,
            server = newServer,
            language = _state.value.language,
            preferredLangCode = if (newServer == "server2") _state.value.selectedLangCode ?: "hin" else null,
            preserveResumeSec = currentPositionSec.takeIf { it > 2 }
        )
    }

    fun selectAudioMode(newLanguage: String, currentPositionSec: Int = 0) {
        val anime = _state.value.anime ?: return
        loadPlayback(
            anilistId = anime.anilistId,
            episodeNumber = _state.value.currentEpisodeNumber,
            server = _state.value.server,
            language = newLanguage,
            preferredLangCode = _state.value.selectedLangCode,
            preserveResumeSec = currentPositionSec.takeIf { it > 2 }
        )
    }

    fun selectServer2Language(langCode: String, currentPositionSec: Int = 0) {
        val anime = _state.value.anime ?: return
        loadPlayback(
            anilistId = anime.anilistId,
            episodeNumber = _state.value.currentEpisodeNumber,
            server = "server2",
            language = "sub",
            preferredLangCode = langCode,
            preserveResumeSec = currentPositionSec.takeIf { it > 2 }
        )
    }

    fun saveProgress(progressSec: Int, durationSec: Int) {
        val snapshot = _state.value
        val anime = snapshot.anime ?: return
        val episodeNumber = snapshot.currentEpisodeNumber
        val safeProgress = progressSec.coerceAtLeast(0)
        val safeDuration = durationSec.coerceAtLeast(0)

        _state.value = snapshot.copy(
            progressSeconds = safeProgress,
            durationSeconds = safeDuration
        )

        viewModelScope.launch {
            progressRepository.saveProgress(
                anime = anime,
                episodeNumber = episodeNumber,
                progressSeconds = safeProgress,
                durationSeconds = safeDuration
            )
        }
    }

    fun clearState() {
        requestGeneration += 1
        playbackJob?.cancel()
        skipJob?.cancel()
    }

    private fun findSavedResumeSeconds(anilistId: Int, episodeNumber: Int): Int {
        val entry = SessionStore.continueWatching.value.find {
            it.anime.anilistId == anilistId && it.watchProgress.episodeNumber == episodeNumber
        } ?: return 0
        val dur = entry.watchProgress.durationSeconds
        val pos = entry.watchProgress.progressSeconds
        return if (dur > 0 && pos in 6 until (dur * 0.92).toInt()) pos else 0
    }

    private fun serverLabel(server: String): String = when (server.lowercase()) {
        "server2" -> "Server 2"
        "server3" -> "Server 3"
        else -> "Server 1"
    }

    override fun onCleared() {
        clearState()
        super.onCleared()
    }
}
