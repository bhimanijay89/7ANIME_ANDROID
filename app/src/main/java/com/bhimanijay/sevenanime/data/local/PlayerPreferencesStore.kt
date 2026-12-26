package com.bhimanijay.sevenanime.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.playerPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "sevenanime_player_prefs"
)

/**
 * Jetpack DataStore Preferences persistence for player settings (Ambient Light Mode,
 * Auto-Skip, Autoplay Next) so toggles stick reliably across Mobile and Android TV restarts.
 */
class PlayerPreferencesStore private constructor(private val context: Context) {

    companion object {
        private val KEY_AMBIENT_LIGHT = booleanPreferencesKey("ambient_light_enabled")
        private val KEY_AUTO_SKIP = booleanPreferencesKey("auto_skip_enabled")
        private val KEY_AUTO_NEXT = booleanPreferencesKey("auto_next_enabled")
        private val KEY_LAST_SEEN_NOTIF_AT = longPreferencesKey("last_seen_notif_at")

        @Volatile
        private var INSTANCE: PlayerPreferencesStore? = null

        fun getInstance(context: Context): PlayerPreferencesStore {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: PlayerPreferencesStore(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    val ambientLightFlow: Flow<Boolean> = context.playerPreferencesDataStore.data
        .catch { err ->
            if (err is IOException) emit(emptyPreferences()) else throw err
        }
        .map { prefs -> prefs[KEY_AMBIENT_LIGHT] ?: true }

    suspend fun getAmbientLightEnabled(): Boolean = ambientLightFlow.first()

    suspend fun setAmbientLightEnabled(enabled: Boolean) {
        context.playerPreferencesDataStore.edit { prefs ->
            prefs[KEY_AMBIENT_LIGHT] = enabled
        }
    }

    suspend fun getAutoSkipOrDefault(defaultValue: Boolean): Boolean {
        val prefs = context.playerPreferencesDataStore.data
            .catch { emit(emptyPreferences()) }
            .first()
        return prefs[KEY_AUTO_SKIP] ?: defaultValue
    }

    suspend fun setAutoSkipEnabled(enabled: Boolean) {
        context.playerPreferencesDataStore.edit { prefs ->
            prefs[KEY_AUTO_SKIP] = enabled
        }
    }

    suspend fun getAutoNextOrDefault(defaultValue: Boolean): Boolean {
        val prefs = context.playerPreferencesDataStore.data
            .catch { emit(emptyPreferences()) }
            .first()
        return prefs[KEY_AUTO_NEXT] ?: defaultValue
    }

    suspend fun setAutoNextEnabled(enabled: Boolean) {
        context.playerPreferencesDataStore.edit { prefs ->
            prefs[KEY_AUTO_NEXT] = enabled
        }
    }

    suspend fun getLastSeenNotifAt(): Long {
        val prefs = context.playerPreferencesDataStore.data
            .catch { emit(emptyPreferences()) }
            .first()
        return prefs[KEY_LAST_SEEN_NOTIF_AT] ?: 0L
    }

    suspend fun setLastSeenNotifAt(epochMillis: Long) {
        context.playerPreferencesDataStore.edit { prefs ->
            prefs[KEY_LAST_SEEN_NOTIF_AT] = epochMillis
        }
    }
}
