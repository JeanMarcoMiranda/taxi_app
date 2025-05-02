package com.jmiranda.td_app.data.repository

import com.jmiranda.td_app.data.source.local.token.TokenLocalDataSource
import com.jmiranda.td_app.data.source.local.user.UserLocalDataSource
import com.jmiranda.td_app.domain.model.User
import com.jmiranda.td_app.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class AuthRepositoryImpl(
    private val tokenDataSource: TokenLocalDataSource,
    private val userDataSource: UserLocalDataSource
) : AuthRepository {
    override val authToken: Flow<String?> = tokenDataSource.getAuthToken()
    override val currentUser: Flow<User?> = userDataSource.getUser()
    override val isLoggedIn: Flow<Boolean> = tokenDataSource.getAuthToken().map { it != null }

    override suspend fun logout(): Result<Unit> = runCatching {
        tokenDataSource.clearAuthToken()
        userDataSource.clearUser()
    }

    override suspend fun saveUser(user: User) {
        userDataSource.saveUser(user)
    }

    override suspend fun saveToken(token: String) {
        tokenDataSource.saveToken(token)
    }

}