package com.bhimanijay.sevenanime.ui.auth

import android.content.Context
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bhimanijay.sevenanime.data.api.RetrofitClient
import com.bhimanijay.sevenanime.data.local.SecureAuthStorage
import com.bhimanijay.sevenanime.data.local.SessionStore
import com.bhimanijay.sevenanime.data.model.UserDto
import com.bhimanijay.sevenanime.data.repository.AuthRepository
import com.bhimanijay.sevenanime.data.repository.SignupOutcome
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface AuthUiState {
    data object Idle : AuthUiState
    data object Loading : AuthUiState
    data class Authenticated(val user: UserDto) : AuthUiState
    data class Error(val message: String) : AuthUiState
    data class OtpVerificationPending(val email: String, val message: String) : AuthUiState
    data class RecoverySent(val message: String) : AuthUiState
}

class AuthViewModel(
    private var repository: AuthRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun initialize(context: Context) {
        if (repository == null) {
            val storage = SecureAuthStorage.getInstance(context.applicationContext)
            repository = AuthRepository(RetrofitClient.api, storage)
        }
        SessionStore.currentUser.value?.let {
            _uiState.value = AuthUiState.Authenticated(it)
        }
    }

    private fun getRepository(context: Context): AuthRepository {
        var repo = repository
        if (repo == null) {
            val storage = SecureAuthStorage.getInstance(context.applicationContext)
            repo = AuthRepository(RetrofitClient.api, storage)
            repository = repo
        }
        return repo
    }

    fun launchGoogleSignIn(context: Context) {
        launchOAuthProvider(context, SessionStore.buildGoogleOAuthAuthorizeUrl(), "Google")
    }

    fun launchDiscordSignIn(context: Context) {
        launchOAuthProvider(context, SessionStore.buildDiscordOAuthAuthorizeUrl(), "Discord")
    }

    private fun launchOAuthProvider(context: Context, authUrl: String, label: String) {
        try {
            val customTabs = CustomTabsIntent.Builder()
                .setShowTitle(true)
                .build()
            customTabs.launchUrl(context, Uri.parse(authUrl))
        } catch (e: Exception) {
            _uiState.value = AuthUiState.Error(
                "No browser available for $label OAuth. Please use Email & Password below."
            )
        }
    }

    fun login(context: Context, email: String, password: String) {
        val trimmedEmail = email.trim()
        if (trimmedEmail.isBlank() || password.isBlank()) {
            _uiState.value = AuthUiState.Error("Email and password are required.")
            return
        }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
            _uiState.value = AuthUiState.Error("Please enter a valid email address.")
            return
        }

        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            getRepository(context).login(trimmedEmail, password).fold(
                onSuccess = { user ->
                    _uiState.value = AuthUiState.Authenticated(user)
                },
                onFailure = { err ->
                    _uiState.value = AuthUiState.Error(err.message ?: "Invalid email or password.")
                }
            )
        }
    }

    fun register(
        context: Context,
        email: String,
        username: String,
        password: String,
        confirmPassword: String
    ) {
        val trimmedEmail = email.trim()
        val trimmedUsername = username.trim()

        if (trimmedEmail.isBlank() || trimmedUsername.isBlank() || password.isBlank()) {
            _uiState.value = AuthUiState.Error("All fields are required.")
            return
        }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
            _uiState.value = AuthUiState.Error("Please enter a valid email address.")
            return
        }
        if (!trimmedUsername.matches(Regex("^[a-zA-Z0-9_]{3,24}$"))) {
            _uiState.value = AuthUiState.Error("Username must be 3-24 characters (letters, numbers, underscores).")
            return
        }
        if (password.length < 8) {
            _uiState.value = AuthUiState.Error("Password must be at least 8 characters long.")
            return
        }
        if (password != confirmPassword) {
            _uiState.value = AuthUiState.Error("Passwords do not match.")
            return
        }

        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            getRepository(context).register(trimmedEmail, trimmedUsername, password).fold(
                onSuccess = { outcome ->
                    when (outcome) {
                        is SignupOutcome.SignedIn -> {
                            _uiState.value = AuthUiState.Authenticated(outcome.user)
                        }
                        is SignupOutcome.OtpVerificationRequired -> {
                            _uiState.value = AuthUiState.OtpVerificationPending(
                                email = outcome.email,
                                message = "Enter the 6-digit verification code sent to ${outcome.email}."
                            )
                        }
                    }
                },
                onFailure = { err ->
                    _uiState.value = AuthUiState.Error(err.message ?: "Registration failed.")
                }
            )
        }
    }

    fun verifyOtp(context: Context, email: String, code: String) {
        val trimmedCode = code.trim()
        if (trimmedCode.length < 6) {
            _uiState.value = AuthUiState.Error("Please enter the verification code from your email.")
            return
        }
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            getRepository(context).verifyEmailOtp(email, trimmedCode).fold(
                onSuccess = { user ->
                    _uiState.value = AuthUiState.Authenticated(user)
                },
                onFailure = { err ->
                    _uiState.value = AuthUiState.Error(err.message ?: "Invalid or expired code.")
                }
            )
        }
    }

    fun resendOtp(context: Context, email: String) {
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            getRepository(context).resendOtp(email).fold(
                onSuccess = { msg ->
                    _uiState.value = AuthUiState.OtpVerificationPending(email, msg)
                },
                onFailure = { err ->
                    _uiState.value = AuthUiState.Error(err.message ?: "Failed to resend code.")
                }
            )
        }
    }

    fun sendRecovery(context: Context, email: String) {
        val trimmed = email.trim()
        if (trimmed.isBlank() || !android.util.Patterns.EMAIL_ADDRESS.matcher(trimmed).matches()) {
            _uiState.value = AuthUiState.Error("Please enter a valid email address.")
            return
        }
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            getRepository(context).sendPasswordRecovery(trimmed).fold(
                onSuccess = { msg ->
                    _uiState.value = AuthUiState.RecoverySent(msg)
                },
                onFailure = { err ->
                    _uiState.value = AuthUiState.Error(err.message ?: "Failed to send recovery email.")
                }
            )
        }
    }

    fun clearFeedback() {
        _uiState.value = AuthUiState.Idle
    }

    fun logout(context: Context) {
        viewModelScope.launch {
            getRepository(context).logout()
            _uiState.value = AuthUiState.Idle
        }
    }
}
