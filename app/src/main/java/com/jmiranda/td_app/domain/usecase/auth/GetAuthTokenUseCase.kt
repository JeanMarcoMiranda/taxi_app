package com.jmiranda.td_app.domain.usecase.auth

import com.jmiranda.td_app.domain.repository.WebSocketRepository
import kotlinx.coroutines.flow.Flow

class GetAuthTokenUseCase(
    private val webSocketRepository: WebSocketRepository
) {
    operator fun invoke(): Flow<String?> = webSocketRepository.authToken
}