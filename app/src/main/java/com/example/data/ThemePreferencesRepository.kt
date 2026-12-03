package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.themeDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "kotaro_watch_preferences"
)

enum class ThemePreference {
    SYSTEM,
    LIGHT,
    DARK
}

class ThemePreferencesRepository(private val context: Context) {

    private val themeKey = stringPreferencesKey("theme_preference")

    val themePreference: Flow<ThemePreference> = context.themeDataStore.data.map { prefs ->
        val raw = prefs[themeKey] ?: ThemePreference.SYSTEM.name
        runCatching { ThemePreference.valueOf(raw) }.getOrDefault(ThemePreference.SYSTEM)
    }

    suspend fun setThemePreference(preference: ThemePreference) {
        context.themeDataStore.edit { prefs ->
            prefs[themeKey] = preference.name
        }
    }
}
