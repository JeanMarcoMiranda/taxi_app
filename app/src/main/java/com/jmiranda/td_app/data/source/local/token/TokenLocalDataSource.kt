package com.jmiranda.td_app.data.source.local.token

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "auth_prefs")

class TokenLocalDataSource(private val context: Context) {
    companion object {
        private const val TOKEN_KEY_NAME = "auth_token"
        private val TOKEN_KEY = stringPreferencesKey(TOKEN_KEY_NAME)
    }

    private val tokenFlow: Flow<String?> = context.dataStore.data
        .map { preferences ->
            preferences[TOKEN_KEY]
        }

    /**
     * Obtiene el flujo del token de autenticación
     */
    fun getAuthToken(): Flow<String?> = tokenFlow

    /**
     * Guarda el token de autenticación
     */
    suspend fun saveToken(token: String) {
        context.dataStore.edit { preferences ->
            preferences[TOKEN_KEY] = token
        }
    }

    /**
     * Elimina el token de autenticación
     */
    suspend fun clearAuthToken() {
        context.dataStore.edit { preferences ->
            preferences.remove(TOKEN_KEY)
        }
    }
}

class DataStoreException(message: String, cause: Throwable? = null) : Exception(message, cause)