package com.jmiranda.td_app.domain.repository

import com.jmiranda.td_app.domain.model.User
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val currentUser: Flow<User?>
    val isLoggedIn: Flow<Boolean>
    val authToken: Flow<String?>

    suspend fun saveUser(user: User)

    suspend fun saveToken(token: String)

    suspend fun logout(): Result<Unit>
}