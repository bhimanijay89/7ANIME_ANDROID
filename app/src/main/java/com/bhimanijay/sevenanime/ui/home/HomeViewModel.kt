package com.bhimanijay.sevenanime.ui.home

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bhimanijay.sevenanime.data.local.SessionStore
import com.bhimanijay.sevenanime.data.model.Anime
import com.bhimanijay.sevenanime.data.model.ContinueWatchingItem
import com.bhimanijay.sevenanime.data.model.RecentAiredEpisodeDto
import com.bhimanijay.sevenanime.data.model.WatchStatus
import com.bhimanijay.sevenanime.data.repository.HomeRepository
import com.bhimanijay.sevenanime.data.repository.TitleLogoResolver
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface SectionState<out T> {
    data object Loading : SectionState<Nothing>
    data class Success<T>(val data: T) : SectionState<T>
    data class Error(val message: String) : SectionState<Nothing>
    data object Empty : SectionState<Nothing>
}

data class HomeUiState(
    val spotlightState: SectionState<List<Anime>> = SectionState.Loading,
    val trendingState: SectionState<List<Anime>> = SectionState.Loading,
    val popularState: SectionState<List<Anime>> = SectionState.Loading,
    val airingState: SectionState<List<Anime>> = SectionState.Loading,
    val moviesState: SectionState<List<Anime>> = SectionState.Loading,
    val upcomingState: SectionState<List<Anime>> = SectionState.Loading,
    val recentAiringState: SectionState<List<RecentAiredEpisodeDto>> = SectionState.Loading,
    val spotlightLogos: Map<Int, String> = emptyMap(),
    val selectedGenre: String = "Romance",
    val selectedNewFormat: String = "Animes",
    val continueWatchingState: SectionState<List<ContinueWatchingItem>> = SectionState.Empty
)

class HomeViewModel(
    private val repository: HomeRepository = HomeRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        // Reactively mirror Continue Watching from SessionStore so logging in updates Home immediately
        viewModelScope.launch {
            SessionStore.continueWatching.collect { items ->
                _uiState.value = _uiState.value.copy(
                    continueWatchingState = if (items.isEmpty()) SectionState.Empty else SectionState.Success(items)
                )
            }
        }
    }

    fun selectGenre(genre: String) {
        _uiState.value = _uiState.value.copy(selectedGenre = genre)
    }

    fun selectNewFormat(format: String) {
        _uiState.value = _uiState.value.copy(selectedNewFormat = format)
    }

    fun loadHomeData(forceRefresh: Boolean = false) {
        val current = _uiState.value
        if (!forceRefresh && current.spotlightState is SectionState.Success) {
            return
        }

        _uiState.value = current.copy(
            spotlightState = SectionState.Loading,
            trendingState = SectionState.Loading,
            popularState = SectionState.Loading,
            airingState = SectionState.Loading,
            moviesState = SectionState.Loading,
            upcomingState = SectionState.Loading,
            recentAiringState = SectionState.Loading
        )

        viewModelScope.launch {
            repository.getHomeFeedBundle(forceRefresh = forceRefresh).fold(
                onSuccess = { bundle ->
                    _uiState.value = _uiState.value.copy(
                        spotlightState = if (bundle.spotlight.isEmpty()) SectionState.Empty else SectionState.Success(bundle.spotlight),
                        trendingState = if (bundle.trending.isEmpty()) SectionState.Empty else SectionState.Success(bundle.trending),
                        popularState = if (bundle.popular.isEmpty()) SectionState.Empty else SectionState.Success(bundle.popular),
                        airingState = if (bundle.airing.isEmpty()) SectionState.Empty else SectionState.Success(bundle.airing),
                        moviesState = if (bundle.movies.isEmpty()) SectionState.Empty else SectionState.Success(bundle.movies),
                        upcomingState = if (bundle.upcoming.isEmpty()) SectionState.Empty else SectionState.Success(bundle.upcoming),
                        recentAiringState = if (bundle.recentAiring.isEmpty()) SectionState.Empty else SectionState.Success(bundle.recentAiring)
                    )

                    // Batch-resolve stylized transparent Title Logos for Spotlight slides
                    val spotlightIds = bundle.spotlight.map { it.anilistId }
                    if (spotlightIds.isNotEmpty()) {
                        val logos = runCatching { TitleLogoResolver.resolveBatch(spotlightIds) }.getOrDefault(emptyMap())
                        if (logos.isNotEmpty()) {
                            _uiState.value = _uiState.value.copy(spotlightLogos = logos)
                        }
                    }
                },
                onFailure = { err ->
                    val msg = err.message ?: "Unable to load anime catalog."
                    runCatching { Log.e("HomeViewModel", "loadHomeData failed: $msg", err) }
                    _uiState.value = _uiState.value.copy(
                        spotlightState = SectionState.Error(msg),
                        trendingState = SectionState.Error(msg),
                        popularState = SectionState.Error(msg),
                        airingState = SectionState.Empty,
                        moviesState = SectionState.Empty,
                        upcomingState = SectionState.Empty,
                        recentAiringState = SectionState.Empty
                    )
                }
            )
        }
    }

    fun toggleWatchlist(anime: Anime, onAuthRequired: () -> Unit) {
        if (SessionStore.currentUser.value == null) {
            onAuthRequired()
            return
        }
        viewModelScope.launch {
            val isSaved = SessionStore.watchlist.value.any { it.animeId == anime.anilistId }
            if (isSaved) {
                SessionStore.removeFromWatchlist(anime.anilistId)
            } else {
                SessionStore.upsertWatchlistStatus(anime, WatchStatus.PLAN_TO_WATCH)
            }
        }
    }
}
