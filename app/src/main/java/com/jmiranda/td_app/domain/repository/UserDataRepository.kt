package com.jmiranda.td_app.domain.repository

import com.jmiranda.td_app.domain.model.User
import kotlinx.coroutines.flow.Flow

interface UserDataRepository {
    val currentUser: Flow<User?>

    suspend fun saveUser(user: User)

    suspend fun clearUser()
}