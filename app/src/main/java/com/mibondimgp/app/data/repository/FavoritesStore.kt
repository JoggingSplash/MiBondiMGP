package com.mibondimgp.app.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mibondimgp.app.core.AppConstants
import com.mibondimgp.app.data.model.FavoriteStop
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore by preferencesDataStore(name = AppConstants.Defaults.DATASTORE_NAME)

// Persistencia local en para paradas favoritas y preferencia en demo
class FavoritesStore(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    val favoritesFlow: Flow<List<FavoriteStop>> = context.dataStore.data.map { prefs ->
        val raw = prefs[FAVORITES_KEY].orEmpty()
        if (raw.isBlank()) emptyList()
        else runCatching { json.decodeFromString<List<FavoriteStop>>(raw) }.getOrDefault(emptyList())
    }

    val demoModeFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[DEMO_MODE_KEY] ?: true
    }

    val hasChosenModeFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[HAS_CHOSEN_MODE_KEY] ?: false
    }

    suspend fun toggleFavorite(stop: FavoriteStop) {
        context.dataStore.edit { prefs ->
            val current = prefs[FAVORITES_KEY]
                ?.let { runCatching { json.decodeFromString<List<FavoriteStop>>(it) }.getOrNull() }
                .orEmpty()
                .toMutableList()
            val idx = current.indexOfFirst { it.stopId == stop.stopId && it.lineCode == stop.lineCode }
            if (idx >= 0) {
                current.removeAt(idx)
            } else {
                current.add(0, stop)
            }
            prefs[FAVORITES_KEY] = json.encodeToString(current)
        }
    }

    suspend fun removeFavorite(stopId: String, lineCode: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[FAVORITES_KEY]
                ?.let { runCatching { json.decodeFromString<List<FavoriteStop>>(it) }.getOrNull() }
                .orEmpty()
                .filterNot { it.stopId == stopId && it.lineCode == lineCode }
            prefs[FAVORITES_KEY] = json.encodeToString(current)
        }
    }

    suspend fun setDemoMode(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[DEMO_MODE_KEY] = enabled
            prefs[HAS_CHOSEN_MODE_KEY] = true
        }
    }

    companion object {
        private val FAVORITES_KEY = stringPreferencesKey(AppConstants.Defaults.KEY_FAVORITES_JSON)
        private val DEMO_MODE_KEY = booleanPreferencesKey(AppConstants.Defaults.KEY_DEMO_MODE)
        private val HAS_CHOSEN_MODE_KEY = booleanPreferencesKey(AppConstants.Defaults.KEY_HAS_CHOSEN_MODE)
    }
}
