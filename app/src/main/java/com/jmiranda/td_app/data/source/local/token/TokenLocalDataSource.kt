package com.jmiranda.td_app.data.source.local.token

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.jsonwebtoken.Claims
import io.jsonwebtoken.Jws
import io.jsonwebtoken.Jwts
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Date

private val Context.tokenDataStore: DataStore<Preferences> by preferencesDataStore(name = "auth_prefs")

class TokenLocalDataSource(private val context: Context) {
    companion object {
        private const val TOKEN_KEY_NAME = "auth_token"
        private val TOKEN_KEY = stringPreferencesKey(TOKEN_KEY_NAME)
    }

    private val tokenFlow: Flow<String?> = context.tokenDataStore.data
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
        context.tokenDataStore.edit { preferences ->
            preferences[TOKEN_KEY] = token
        }
    }

    /**
     * Elimina el token de autenticación
     */
    suspend fun clearAuthToken() {
        context.tokenDataStore.edit { preferences ->
            preferences.remove(TOKEN_KEY)
        }
    }

    /**
     * Valida si el token es vigente
     * @return true si el token existe y no ha expirado, false en caso contrario
     */
    private fun isTokenValid(token: String?): Boolean {
        if (token.isNullOrEmpty()) return false
        return try {
            // Decodificar el token sin verificar la firma (para validación local)
            val jws: Jws<Claims> = Jwts.parser()
                .build()
                .parseSignedClaims(token)
            val expiration: Date? = jws.payload.expiration
            expiration?.after(Date()) ?: false
        } catch (e: Exception) {
            // Maneja errores como token malformado o inválido
            false
        }
    }

    /**
     * Flujo que indica si el token es válido
     */
    val isTokenValidFlow: Flow<Boolean> = tokenFlow
        .map { token ->
            isTokenValid(token)
        }
}

class DataStoreException(message: String, cause: Throwable? = null) : Exception(message, cause)