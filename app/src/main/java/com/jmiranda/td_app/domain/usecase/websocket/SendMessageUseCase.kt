package com.jmiranda.td_app.domain.usecase.websocket

import com.jmiranda.td_app.domain.model.WebSocketMessage
import com.jmiranda.td_app.domain.repository.WebSocketRepository

class SendMessageUseCase(private val repository: WebSocketRepository) {
    suspend operator fun invoke(message: WebSocketMessage.Message): Boolean {
        return repository.sendMessage(message)
    }
}