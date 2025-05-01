package com.jmiranda.td_app.data.provider

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map


private val Context.dataStore by preferencesDataStore(name = "auth_prefs")
private val TOKEN_KEY = stringPreferencesKey("auth_token")

class TokenProvider(private val context: Context) {
    val token: Flow<String?> = context.dataStore.data
        .map { preferences ->
            preferences[TOKEN_KEY]
        }

    suspend fun saveToken(token: String?) {
        context.dataStore.edit { preferences ->
            if (token == null) {
                preferences.remove(TOKEN_KEY)
            } else {
                preferences[TOKEN_KEY] = token
            }
        }
    }
}