package com.jmiranda.td_app.domain.repository

import kotlinx.coroutines.flow.Flow

interface TokenRepository {
    val authToken: Flow<String?>
    val isLoggedIn: Flow<Boolean>
    val isTokenValid: Flow<Boolean>

    suspend fun saveToken(token: String)

    suspend fun clearToken()
}