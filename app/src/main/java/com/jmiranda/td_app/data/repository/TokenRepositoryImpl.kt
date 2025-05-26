package com.jmiranda.td_app.data.repository

import com.jmiranda.td_app.data.source.local.token.TokenLocalDataSource
import com.jmiranda.td_app.domain.repository.TokenRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class TokenRepositoryImpl(
    private val tokenDataSource: TokenLocalDataSource
) : TokenRepository {
    override val authToken: Flow<String?> = tokenDataSource.getAuthToken()
    override val isLoggedIn: Flow<Boolean> = tokenDataSource.getAuthToken().map { it != null }
    override val isTokenValid: Flow<Boolean> = tokenDataSource.isTokenValidFlow

    override suspend fun saveToken(token: String) {
        tokenDataSource.saveToken(token)
    }

    override suspend fun clearToken() {
        tokenDataSource.clearAuthToken()
    }
}