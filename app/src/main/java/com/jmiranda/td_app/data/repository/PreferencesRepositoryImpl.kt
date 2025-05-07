package com.jmiranda.td_app.data.repository

import com.jmiranda.td_app.data.source.local.preferences.PreferencesLocalDataSource
import com.jmiranda.td_app.domain.model.Language
import com.jmiranda.td_app.domain.model.Theme
import com.jmiranda.td_app.domain.model.UserPreferences
import com.jmiranda.td_app.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.Flow

class PreferencesRepositoryImpl(
    private val preferencesDataSource: PreferencesLocalDataSource
) : PreferencesRepository {
    override val userPreferences: Flow<UserPreferences> = preferencesDataSource.getPreferences()

    override suspend fun updateLanguage(language: Language) {
        preferencesDataSource.updateLanguage(language)
    }

    override suspend fun updateTheme(theme: Theme) {
        preferencesDataSource.updateTheme(theme)
    }
}