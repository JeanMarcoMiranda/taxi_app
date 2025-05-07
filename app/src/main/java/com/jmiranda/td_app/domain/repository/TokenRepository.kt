package com.jmiranda.td_app.domain.repository

import kotlinx.coroutines.flow.Flow

interface TokenRepository {
    val isLoggedIn: Flow<Boolean>
    val authToken: Flow<String?>

    suspend fun saveToken(token: String)

    suspend fun clearToken()
}