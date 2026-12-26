package com.bhimanijay.sevenanime.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bhimanijay.sevenanime.data.api.RetrofitClient
import com.bhimanijay.sevenanime.data.model.ProfileResponseData
import com.bhimanijay.sevenanime.data.repository.ProfileRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ProfileUiState {
    data object Guest : ProfileUiState
    data object Loading : ProfileUiState
    data class Authenticated(val profile: ProfileResponseData) : ProfileUiState
    data class Error(val message: String) : ProfileUiState
}

class ProfileViewModel(
    private val repository: ProfileRepository = ProfileRepository(RetrofitClient.api)
) : ViewModel() {

    private val _uiState = MutableStateFlow<ProfileUiState>(ProfileUiState.Loading)
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    fun loadProfile() {
        viewModelScope.launch {
            _uiState.value = ProfileUiState.Loading
            val result = repository.getProfile()
            _uiState.value = result.fold(
                onSuccess = { data -> ProfileUiState.Authenticated(data) },
                onFailure = { err ->
                    if (err.message?.contains("401") == true || err.message?.contains("UNAUTHORIZED") == true) {
                        ProfileUiState.Guest
                    } else {
                        ProfileUiState.Error(err.message ?: "Unable to load profile.")
                    }
                }
            )
        }
    }
}
