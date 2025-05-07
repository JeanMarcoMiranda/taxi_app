package com.jmiranda.td_app.data.repository

import com.jmiranda.td_app.data.source.local.user.UserLocalDataSource
import com.jmiranda.td_app.domain.model.User
import com.jmiranda.td_app.domain.repository.UserDataRepository
import kotlinx.coroutines.flow.Flow

class UserDataRepositoryImpl(
    private val userDataSource: UserLocalDataSource
) : UserDataRepository {
    override val currentUser: Flow<User?> = userDataSource.getUser()

    override suspend fun saveUser(user: User) {
        userDataSource.saveUser(user)
    }

    override suspend fun clearUser() {
        userDataSource.clearUser()
    }
}