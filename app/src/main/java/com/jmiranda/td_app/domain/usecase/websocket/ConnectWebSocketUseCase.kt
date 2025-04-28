package com.jmiranda.td_app.domain.usecase.websocket

import com.jmiranda.td_app.domain.repository.WebSocketRepository

class ConnectWebSocketUseCase(private val repository: WebSocketRepository) {
    suspend operator fun invoke() {
        repository.connect()
    }
}