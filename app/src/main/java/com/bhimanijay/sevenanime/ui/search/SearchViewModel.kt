package com.bhimanijay.sevenanime.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bhimanijay.sevenanime.data.model.Anime
import com.bhimanijay.sevenanime.data.repository.SearchRepository
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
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

    init {
        viewModelScope.launch {
            _query
                .debounce(300)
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

    fun onQueryChanged(newQuery: String) {
        _query.value = newQuery
    }

    private suspend fun performSearch(searchQuery: String) {
        _uiState.value = SearchUiState.Loading
        val result = repository.searchAnime(searchQuery)
        _uiState.value = result.fold(
            onSuccess = { list ->
                if (list.isEmpty()) SearchUiState.Empty else SearchUiState.Success(list)
            },
            onFailure = { err ->
                SearchUiState.Error(err.message ?: "Unable to search anime.")
            }
        )
    }
}
