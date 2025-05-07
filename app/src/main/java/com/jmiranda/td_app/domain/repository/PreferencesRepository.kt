package com.jmiranda.td_app.domain.repository

import com.jmiranda.td_app.domain.model.Language
import com.jmiranda.td_app.domain.model.Theme
import com.jmiranda.td_app.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow

interface PreferencesRepository {
    val userPreferences: Flow<UserPreferences>
    suspend fun updateTheme(theme: Theme)
    suspend fun updateLanguage(language: Language)
}