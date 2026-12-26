package com.bhimanijay.sevenanime.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bhimanijay.sevenanime.data.local.SessionStore
import kotlinx.coroutines.launch

class LibraryViewModel : ViewModel() {
    fun refresh() {
        viewModelScope.launch {
            SessionStore.hydrateUserData()
        }
    }

    fun removeItem(anilistId: Int) {
        viewModelScope.launch {
            SessionStore.removeFromWatchlist(anilistId)
        }
    }
}
