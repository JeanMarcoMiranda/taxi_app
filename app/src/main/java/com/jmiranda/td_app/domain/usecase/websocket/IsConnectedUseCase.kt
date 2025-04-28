package com.jmiranda.td_app.domain.usecase.websocket

import com.jmiranda.td_app.domain.repository.WebSocketRepository

class IsConnectedUseCase(
    private val webSocketRepository: WebSocketRepository
) {
    operator fun invoke(): Boolean {
        return webSocketRepository.isConnected()
    }
}