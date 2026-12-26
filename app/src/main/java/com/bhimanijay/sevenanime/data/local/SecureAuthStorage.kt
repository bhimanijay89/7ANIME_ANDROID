package com.bhimanijay.sevenanime.data.local

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Secure persistent storage for Supabase Auth session tokens & player preferences.
 * Supports 30-day session persistence across app restarts using EncryptedSharedPreferences
 * (with automatic safe fallback to standard private prefs on older API 21-22 devices).
 */
class SecureAuthStorage(context: Context) {

    companion object {
        private const val TAG = "SecureAuthStorage"
        private const val PREFS_FILENAME = "secure_7anime_auth_prefs"
        private const val KEY_TOKEN = "auth_token"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_EXPIRES_AT = "expires_at"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USER_EMAIL = "user_email"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_USER_AVATAR = "user_avatar"
        private const val KEY_AUTO_SKIP = "player_auto_skip"
        private const val KEY_AUTO_NEXT = "player_auto_next"
        private const val KEY_PREFERRED_SERVER = "player_preferred_server"
        private const val KEY_PREFERRED_AUDIO = "player_preferred_audio"

        @Volatile
        private var INSTANCE: SecureAuthStorage? = null

        fun getInstance(context: Context): SecureAuthStorage {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: SecureAuthStorage(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    private val prefs: SharedPreferences by lazy {
        try {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()

            EncryptedSharedPreferences.create(
                context,
                PREFS_FILENAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (e: Exception) {
            Log.w(TAG, "EncryptedSharedPreferences unavailable on this device, using MODE_PRIVATE fallback", e)
            context.getSharedPreferences(PREFS_FILENAME, Context.MODE_PRIVATE)
        }
    }

    fun saveToken(token: String) {
        prefs.edit().putString(KEY_TOKEN, token).apply()
    }

    fun getToken(): String? {
        return prefs.getString(KEY_TOKEN, null)?.takeIf { it.isNotBlank() }
    }

    fun getRefreshToken(): String? {
        return prefs.getString(KEY_REFRESH_TOKEN, null)?.takeIf { it.isNotBlank() }
    }

    fun getExpiresAtEpochSec(): Long {
        return prefs.getLong(KEY_EXPIRES_AT, 0L)
    }

    fun saveUserSession(
        userId: String,
        email: String,
        username: String,
        token: String,
        refreshToken: String? = null,
        expiresAt: Long? = null,
        avatarUrl: String? = null
    ) {
        val editor = prefs.edit()
            .putString(KEY_TOKEN, token)
            .putString(KEY_USER_ID, userId)
            .putString(KEY_USER_EMAIL, email)
            .putString(KEY_USER_NAME, username)
        if (!refreshToken.isNullOrBlank()) {
            editor.putString(KEY_REFRESH_TOKEN, refreshToken)
        }
        if (expiresAt != null && expiresAt > 0L) {
            editor.putLong(KEY_EXPIRES_AT, expiresAt)
        }
        if (avatarUrl != null) {
            editor.putString(KEY_USER_AVATAR, avatarUrl)
        }
        editor.apply()
    }

    fun updateTokens(accessToken: String, refreshToken: String?, expiresAt: Long?) {
        val editor = prefs.edit().putString(KEY_TOKEN, accessToken)
        if (!refreshToken.isNullOrBlank()) {
            editor.putString(KEY_REFRESH_TOKEN, refreshToken)
        }
        if (expiresAt != null && expiresAt > 0L) {
            editor.putLong(KEY_EXPIRES_AT, expiresAt)
        }
        editor.apply()
    }

    fun getUserId(): String? = prefs.getString(KEY_USER_ID, null)
    fun getUserEmail(): String? = prefs.getString(KEY_USER_EMAIL, null)
    fun getUserName(): String? = prefs.getString(KEY_USER_NAME, null)
    fun getUserAvatar(): String? = prefs.getString(KEY_USER_AVATAR, null)

    fun isLoggedIn(): Boolean = !getToken().isNullOrBlank() || !getRefreshToken().isNullOrBlank()

    fun clearSession() {
        prefs.edit()
            .remove(KEY_TOKEN)
            .remove(KEY_REFRESH_TOKEN)
            .remove(KEY_EXPIRES_AT)
            .remove(KEY_USER_ID)
            .remove(KEY_USER_EMAIL)
            .remove(KEY_USER_NAME)
            .remove(KEY_USER_AVATAR)
            .apply()
    }

    // ── Player Preferences (Persisted Locally) ────────────────────────────────

    fun isAutoSkipEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_SKIP, false)

    fun setAutoSkipEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_SKIP, enabled).apply()
    }

    fun isAutoNextEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_NEXT, true)

    fun setAutoNextEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_NEXT, enabled).apply()
    }

    fun getPreferredServer(): String = prefs.getString(KEY_PREFERRED_SERVER, "server1") ?: "server1"

    fun setPreferredServer(server: String) {
        prefs.edit().putString(KEY_PREFERRED_SERVER, server).apply()
    }

    fun getPreferredAudio(): String = prefs.getString(KEY_PREFERRED_AUDIO, "sub") ?: "sub"

    fun setPreferredAudio(audio: String) {
        prefs.edit().putString(KEY_PREFERRED_AUDIO, audio).apply()
    }
}
