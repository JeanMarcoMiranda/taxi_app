package com.jmiranda.td_app.domain.usecase.websocket

import com.jmiranda.td_app.domain.model.Message
import com.jmiranda.td_app.domain.repository.WebSocketRepository
import kotlinx.coroutines.flow.Flow

class ObserveWebSocketMessagesUseCase(private val repository: WebSocketRepository) {
    operator fun invoke(): Flow<Message> {
        return repository.observeMessages()
    }
}