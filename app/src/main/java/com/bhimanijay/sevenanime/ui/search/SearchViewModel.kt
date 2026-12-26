package com.bhimanijay.sevenanime.ui.search

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bhimanijay.sevenanime.data.local.PlayerPreferencesStore
import com.bhimanijay.sevenanime.data.model.Anime
import com.bhimanijay.sevenanime.data.repository.SearchRepository
import com.bhimanijay.sevenanime.data.repository.TitleLogoResolver
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

sealed interface SearchUiState {
    data object Idle : SearchUiState
    data object Loading : SearchUiState
    data class Success(val results: List<Anime>) : SearchUiState
    data object Empty : SearchUiState
    data class Error(val message: String) : SearchUiState
}

@OptIn(FlowPreview::class)
class SearchViewModel(
    private val repository: SearchRepository = SearchRepository()
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _uiState = MutableStateFlow<SearchUiState>(SearchUiState.Idle)
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private val _recentSearches = MutableStateFlow<List<String>>(emptyList())
    val recentSearches: StateFlow<List<String>> = _recentSearches.asStateFlow()

    private var prefsStore: PlayerPreferencesStore? = null

    init {
        viewModelScope.launch {
            _query
                .debounce(250)
                .distinctUntilChanged()
                .collect { searchString ->
                    if (searchString.isBlank()) {
                        _uiState.value = SearchUiState.Idle
                    } else {
                        performSearch(searchString)
                    }
                }
        }
    }

    fun initRecentSearches(context: Context) {
        if (prefsStore != null) return
        val store = PlayerPreferencesStore.getInstance(context.applicationContext)
        prefsStore = store
        viewModelScope.launch {
            store.recentSearchesFlow.collect { list ->
                _recentSearches.value = list
            }
        }
    }

    fun onQueryChanged(newQuery: String) {
        _query.value = newQuery
    }

    fun submitCurrentQuery() {
        val clean = _query.value.trim()
        if (clean.length < 2) return
        addRecentSearch(clean)
        viewModelScope.launch {
            performSearch(clean)
        }
    }

    fun addRecentSearch(term: String) {
        val clean = term.trim()
        if (clean.length < 2) return
        viewModelScope.launch {
            prefsStore?.addRecentSearch(clean)
        }
    }

    fun clearRecentSearches() {
        viewModelScope.launch {
            prefsStore?.clearRecentSearches()
        }
    }

    private suspend fun performSearch(searchQuery: String) {
        _uiState.value = SearchUiState.Loading
        val result = repository.searchAnime(searchQuery)
        _uiState.value = result.fold(
            onSuccess = { list ->
                if (list.isEmpty()) {
                    SearchUiState.Empty
                } else {
                    viewModelScope.launch {
                        TitleLogoResolver.resolveBatch(list.take(24).map { it.anilistId })
                    }
                    SearchUiState.Success(list)
                }
            },
            onFailure = { err ->
                SearchUiState.Error(err.message ?: "Unable to search anime.")
            }
        )
    }
}
