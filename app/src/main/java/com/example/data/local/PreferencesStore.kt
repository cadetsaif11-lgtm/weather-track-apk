package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.weatherPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "weather_track_prefs"
)

data class LocalAppPreferences(
    val useCelsius: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM
)

class PreferencesStore(private val context: Context) {

    private val keyUseCelsius = booleanPreferencesKey("use_celsius")
    private val keyThemeMode = stringPreferencesKey("theme_mode")

    val preferencesFlow: Flow<LocalAppPreferences> = context.weatherPrefsDataStore.data.map { prefs ->
        LocalAppPreferences(
            useCelsius = prefs[keyUseCelsius] ?: true,
            themeMode = ThemeMode.fromRaw(prefs[keyThemeMode])
        )
    }

    suspend fun setUseCelsius(useCelsius: Boolean) {
        context.weatherPrefsDataStore.edit { prefs ->
            prefs[keyUseCelsius] = useCelsius
        }
    }

    suspend fun setThemeMode(themeMode: ThemeMode) {
        context.weatherPrefsDataStore.edit { prefs ->
            prefs[keyThemeMode] = themeMode.name
        }
    }
}
