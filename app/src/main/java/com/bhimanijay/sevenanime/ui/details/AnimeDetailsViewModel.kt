package com.bhimanijay.sevenanime.ui.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bhimanijay.sevenanime.data.local.SessionStore
import com.bhimanijay.sevenanime.data.model.Anime
import com.bhimanijay.sevenanime.data.model.WatchStatus
import com.bhimanijay.sevenanime.data.repository.HomeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface AnimeDetailsUiState {
    data object Loading : AnimeDetailsUiState
    data class Success(val anime: Anime) : AnimeDetailsUiState
    data class Error(val message: String) : AnimeDetailsUiState
}

class AnimeDetailsViewModel(
    private val homeRepository: HomeRepository = HomeRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow<AnimeDetailsUiState>(AnimeDetailsUiState.Loading)
    val uiState: StateFlow<AnimeDetailsUiState> = _uiState.asStateFlow()

    fun loadAnimeDetails(anilistId: Int) {
        viewModelScope.launch {
            _uiState.value = AnimeDetailsUiState.Loading
            homeRepository.getAnimeDetails(anilistId).fold(
                onSuccess = { anime ->
                    _uiState.value = AnimeDetailsUiState.Success(anime)
                },
                onFailure = { err ->
                    _uiState.value = AnimeDetailsUiState.Error(
                        err.message ?: "Unable to load anime details."
                    )
                }
            )
        }
    }

    fun setWatchStatus(anime: Anime, status: WatchStatus?, onAuthRequired: () -> Unit) {
        if (SessionStore.currentUser.value == null) {
            onAuthRequired()
            return
        }
        viewModelScope.launch {
            if (status == null) {
                SessionStore.removeFromWatchlist(anime.anilistId)
            } else {
                SessionStore.upsertWatchlistStatus(anime, status)
            }
        }
    }

    fun toggleLike(anilistId: Int, onAuthRequired: () -> Unit) {
        if (SessionStore.currentUser.value == null) {
            onAuthRequired()
            return
        }
        viewModelScope.launch {
            SessionStore.toggleLike(anilistId)
        }
    }
}
