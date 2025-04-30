package com.jmiranda.td_app.domain.usecase.auth

import com.jmiranda.td_app.domain.model.User
import com.jmiranda.td_app.domain.repository.WebSocketRepository
import kotlinx.coroutines.flow.Flow

class GetCurrentUserUseCase(
    private val webSocketRepository: WebSocketRepository
) {
    operator fun invoke(): Flow<User?> = webSocketRepository.currentUser
}