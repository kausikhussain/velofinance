package com.example.data.security

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.veloUiPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "velofinance_ui_prefs")

/**
 * Persists non-sensitive UI preferences (Dark / Light / System theme mode) locally
 * across app launches and logouts.
 */
class ThemePreferences(private val context: Context) {

    companion object {
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
    }

    val themeModeFlow: Flow<ThemeMode> = context.veloUiPrefsDataStore.data.map { prefs ->
        ThemeMode.fromStorage(prefs[KEY_THEME_MODE])
    }

    suspend fun getThemeMode(): ThemeMode {
        val prefs = context.veloUiPrefsDataStore.data.first()
        return ThemeMode.fromStorage(prefs[KEY_THEME_MODE])
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.veloUiPrefsDataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = mode.storageValue
        }
    }
}
