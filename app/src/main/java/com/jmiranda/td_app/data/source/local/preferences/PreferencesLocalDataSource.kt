package com.jmiranda.td_app.data.source.local.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.jmiranda.td_app.domain.model.Language
import com.jmiranda.td_app.domain.model.Theme
import com.jmiranda.td_app.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map


private val Context.appDataStore: DataStore<Preferences> by preferencesDataStore(name = "app_prefs")

class PreferencesLocalDataSource(private val context: Context) {
    companion object {
        private val KEY_THEME = stringPreferencesKey("app_theme")
        private val KEY_LANGUAGE = stringPreferencesKey("app_language")
    }

    private val appPreferencesFlow: Flow<UserPreferences> = context.appDataStore.data
        .map { preferences ->
            val theme = Theme.valueOf(preferences[KEY_THEME] ?: Theme.SYSTEM.name)
            val language = Language.valueOf(preferences[KEY_LANGUAGE] ?: Language.ENGLISH.name)

            UserPreferences(theme = theme, language = language)
        }

    fun getPreferences(): Flow<UserPreferences> = appPreferencesFlow

    suspend fun updateTheme(theme: Theme) {
        context.appDataStore.edit { preferences ->
            preferences[KEY_THEME] = theme.name
        }
    }

    suspend fun updateLanguage(language: Language) {
        context.appDataStore.edit { preferences ->
            preferences[KEY_LANGUAGE] = language.name
        }
    }
}