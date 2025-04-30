package com.jmiranda.td_app.domain.usecase.auth

import com.jmiranda.td_app.domain.repository.WebSocketRepository
import kotlinx.coroutines.flow.Flow

class GetIsLoggedInUseCase(
    private val webSocketRepository: WebSocketRepository
) {
    operator fun invoke(): Flow<Boolean> = webSocketRepository.isLoggedIn
}