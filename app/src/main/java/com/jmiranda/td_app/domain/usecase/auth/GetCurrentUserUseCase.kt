package com.jmiranda.td_app.domain.usecase.auth

import com.jmiranda.td_app.domain.model.User
import com.jmiranda.td_app.domain.repository.UserDataRepository
import kotlinx.coroutines.flow.Flow

class GetCurrentUserUseCase(
    private val userDataRepository: UserDataRepository
) {
    operator fun invoke(): Flow<User?> = userDataRepository.currentUser
}