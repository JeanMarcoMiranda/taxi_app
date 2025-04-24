package com.jmiranda.td_app.domain.usecase.websocket

import com.jmiranda.td_app.domain.repository.WebSocketRepository

class ConnectToWebSocketUseCase(private val repository: WebSocketRepository) {
    operator fun invoke(url: String) {
        repository.connect(url)
    }
}