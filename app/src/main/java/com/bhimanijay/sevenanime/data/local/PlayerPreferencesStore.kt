package com.bhimanijay.sevenanime.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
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
        private val KEY_RECENT_SEARCHES = stringPreferencesKey("recent_searches_json")
        private val KEY_MOBILE_FONT = stringPreferencesKey("mobile_font_choice")
        private const val UI_PREFS_NAME = "sevenanime_ui_prefs"
        private const val KEY_MOBILE_FONT_SYNC = "mobile_font_choice"
        private const val MAX_RECENT_SEARCHES = 10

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

    val recentSearchesFlow: Flow<List<String>> = context.playerPreferencesDataStore.data
        .catch { err ->
            if (err is IOException) emit(emptyPreferences()) else throw err
        }
        .map { prefs -> decodeSearchList(prefs[KEY_RECENT_SEARCHES]) }

    suspend fun getRecentSearches(): List<String> = recentSearchesFlow.first()

    suspend fun addRecentSearch(term: String): List<String> {
        val clean = term.trim()
        if (clean.length < 2) return getRecentSearches()
        var updated: List<String> = emptyList()
        context.playerPreferencesDataStore.edit { prefs ->
            val current = decodeSearchList(prefs[KEY_RECENT_SEARCHES])
            updated = listOf(clean) + current.filterNot { it.equals(clean, ignoreCase = true) }
            if (updated.size > MAX_RECENT_SEARCHES) {
                updated = updated.take(MAX_RECENT_SEARCHES)
            }
            prefs[KEY_RECENT_SEARCHES] = encodeSearchList(updated)
        }
        return updated
    }

    suspend fun clearRecentSearches() {
        context.playerPreferencesDataStore.edit { prefs ->
            prefs.remove(KEY_RECENT_SEARCHES)
        }
    }

    private fun decodeSearchList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val s = arr.optString(i).trim()
                    if (s.isNotEmpty()) add(s)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun encodeSearchList(items: List<String>): String {
        val arr = JSONArray()
        items.forEach { arr.put(it) }
        return arr.toString()
    }

    fun getMobileFontChoiceSync(): String {
        return context.getSharedPreferences(UI_PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_MOBILE_FONT_SYNC, null)
            ?: "jakarta"
    }

    suspend fun getMobileFontChoice(): String {
        val prefs = context.playerPreferencesDataStore.data
            .catch { emit(emptyPreferences()) }
            .first()
        return prefs[KEY_MOBILE_FONT] ?: getMobileFontChoiceSync()
    }

    suspend fun setMobileFontChoice(choiceId: String) {
        context.getSharedPreferences(UI_PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_MOBILE_FONT_SYNC, choiceId)
            .apply()
        context.playerPreferencesDataStore.edit { prefs ->
            prefs[KEY_MOBILE_FONT] = choiceId
        }
    }
}
