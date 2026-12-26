package com.bhimanijay.sevenanime.data.repository

import com.bhimanijay.sevenanime.data.api.ApiService
import com.bhimanijay.sevenanime.data.api.RetrofitClient
import com.bhimanijay.sevenanime.data.local.SecureAuthStorage
import com.bhimanijay.sevenanime.data.local.SessionStore
import com.bhimanijay.sevenanime.data.model.EmailLoginRequest
import com.bhimanijay.sevenanime.data.model.EmailRecoveryRequest
import com.bhimanijay.sevenanime.data.model.EmailResendOtpRequest
import com.bhimanijay.sevenanime.data.model.EmailSignupRequest
import com.bhimanijay.sevenanime.data.model.EmailVerifyOtpRequest
import com.bhimanijay.sevenanime.data.model.UserDto
import org.json.JSONObject

class AuthRepository(
    private val apiService: ApiService = RetrofitClient.api,
    private val authStorage: SecureAuthStorage
) {

    fun isLoggedIn(): Boolean = authStorage.isLoggedIn()

    fun getStoredUser(): UserDto? {
        val id = authStorage.getUserId() ?: return null
        val email = authStorage.getUserEmail() ?: return null
        val username = authStorage.getUserName() ?: return null
        return UserDto(
            id = id,
            username = username,
            email = email,
            avatar = authStorage.getUserAvatar(),
            role = "USER"
        )
    }

    suspend fun login(email: String, password: String): Result<UserDto> {
        return try {
            val response = apiService.emailLogin(
                EmailLoginRequest(email = email.trim().lowercase(), password = password)
            )
            val body = response.body()
            if (!response.isSuccessful || body?.success != true || body.session == null) {
                val rawBody = response.errorBody()?.string()
                val msg = body?.error ?: parseErrorMessage(
                    rawBody,
                    if (response.code() == 401) "Invalid email or password." else "Login failed."
                )
                val code = body?.errorCode ?: parseErrorCode(rawBody)
                return Result.failure(AuthException(msg, code))
            }
            SessionStore.completeSessionSignIn(body.session)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun register(email: String, username: String, password: String): Result<SignupOutcome> {
        return try {
            val response = apiService.emailSignup(
                EmailSignupRequest(
                    email = email.trim().lowercase(),
                    username = username.trim(),
                    password = password
                )
            )
            val body = response.body()
            if (!response.isSuccessful || body?.success != true) {
                val rawBody = response.errorBody()?.string()
                val msg = body?.error ?: parseErrorMessage(rawBody, "Registration failed.")
                return Result.failure(Exception(msg))
            }

            if (body.session?.accessToken != null) {
                val userResult = SessionStore.completeSessionSignIn(body.session)
                return userResult.map { SignupOutcome.SignedIn(it) }
            }

            Result.success(SignupOutcome.OtpVerificationRequired(email.trim().lowercase()))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun verifyEmailOtp(email: String, code: String): Result<UserDto> {
        return try {
            val response = apiService.emailVerifyOtp(
                EmailVerifyOtpRequest(email = email.trim().lowercase(), token = code.trim())
            )
            val body = response.body()
            if (!response.isSuccessful || body?.success != true || body.session == null) {
                val rawBody = response.errorBody()?.string()
                val msg = body?.error ?: parseErrorMessage(rawBody, "Invalid or expired verification code.")
                return Result.failure(Exception(msg))
            }
            SessionStore.completeSessionSignIn(body.session)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun resendOtp(email: String): Result<String> {
        return try {
            val response = apiService.emailResendOtp(EmailResendOtpRequest(email = email.trim().lowercase()))
            if (!response.isSuccessful || response.body()?.success != true) {
                val msg = response.body()?.error ?: parseErrorMessage(
                    response.errorBody()?.string(),
                    "Failed to resend verification code."
                )
                return Result.failure(Exception(msg))
            }
            Result.success("Verification code sent to ${email.trim()}.")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendPasswordRecovery(email: String): Result<String> {
        return try {
            val response = apiService.emailRecovery(EmailRecoveryRequest(email = email.trim().lowercase()))
            if (!response.isSuccessful || response.body()?.success != true) {
                val msg = response.body()?.error ?: parseErrorMessage(
                    response.errorBody()?.string(),
                    "Failed to send password reset email."
                )
                return Result.failure(Exception(msg))
            }
            Result.success(
                response.body()?.message
                    ?: "If an account exists for that email, password reset instructions have been sent."
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun restoreSession(): Result<UserDto> {
        if (!authStorage.isLoggedIn()) {
            return Result.failure(Exception("No active session"))
        }
        SessionStore.restoreAndHydrate()
        val user = SessionStore.currentUser.value ?: getStoredUser()
        return if (user != null) Result.success(user) else Result.failure(Exception("Session unavailable"))
    }

    suspend fun logout(): Result<Unit> {
        SessionStore.signOut()
        return Result.success(Unit)
    }

    private fun parseErrorMessage(rawErrorBody: String?, fallbackMessage: String): String {
        if (rawErrorBody.isNullOrBlank()) return fallbackMessage
        return try {
            val json = JSONObject(rawErrorBody)
            json.optString("error").takeIf { it.isNotBlank() }
                ?: json.optString("message").takeIf { it.isNotBlank() }
                ?: fallbackMessage
        } catch (_: Exception) {
            fallbackMessage
        }
    }

    private fun parseErrorCode(rawErrorBody: String?): String? {
        if (rawErrorBody.isNullOrBlank()) return null
        return try {
            JSONObject(rawErrorBody).optString("errorCode").takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }
}

sealed interface SignupOutcome {
    data class SignedIn(val user: UserDto) : SignupOutcome
    data class OtpVerificationRequired(val email: String) : SignupOutcome
}

class AuthException(message: String, val errorCode: String?) : Exception(message)
