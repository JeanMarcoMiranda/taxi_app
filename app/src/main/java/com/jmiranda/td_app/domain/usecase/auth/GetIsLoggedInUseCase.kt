package com.jmiranda.td_app.domain.usecase.auth

import com.jmiranda.td_app.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow

class GetIsLoggedInUseCase(
    private val authRepository: AuthRepository
) {
    operator fun invoke(): Flow<Boolean> = authRepository.isLoggedIn
}