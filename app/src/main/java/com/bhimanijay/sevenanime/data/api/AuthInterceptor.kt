package com.bhimanijay.sevenanime.data.api

import com.bhimanijay.sevenanime.data.local.SecureAuthStorage
import okhttp3.Interceptor
import okhttp3.Response

/**
 * OkHttp Interceptor that attaches the Bearer token ONLY to requests heading
 * to the official 7anime backend.
 *
 * Prevents token leakage to AniList, MegaPlay, or third-party hosts.
 */
class AuthInterceptor(
    private val authStorage: SecureAuthStorage,
    private val allowedBackendHost: String = "7anime-backend.bhimanijay89.workers.dev"
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val requestHost = originalRequest.url.host

        // Only attach Authorization header if host matches the 7anime backend
        if (requestHost.equals(allowedBackendHost, ignoreCase = true)) {
            val token = authStorage.getToken()
            if (!token.isNullOrBlank()) {
                val authenticatedRequest = originalRequest.newBuilder()
                    .header("Authorization", "Bearer $token")
                    .build()
                return chain.proceed(authenticatedRequest)
            }
        }

        return chain.proceed(originalRequest)
    }
}
