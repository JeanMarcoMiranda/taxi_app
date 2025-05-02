package com.jmiranda.td_app.domain.usecase.auth

import com.jmiranda.td_app.domain.model.User
import com.jmiranda.td_app.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow

class GetCurrentUserUseCase(
    private val authRepository: AuthRepository
) {
    operator fun invoke(): Flow<User?> = authRepository.currentUser
}