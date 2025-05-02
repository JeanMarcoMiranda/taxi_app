package com.jmiranda.td_app.domain.usecase.auth

import com.jmiranda.td_app.domain.repository.AuthRepository
import com.jmiranda.td_app.domain.repository.WebSocketRepository
import kotlinx.coroutines.flow.Flow

class GetAuthTokenUseCase(
    private val authRepository: AuthRepository
) {
    operator fun invoke(): Flow<String?> = authRepository.authToken
}