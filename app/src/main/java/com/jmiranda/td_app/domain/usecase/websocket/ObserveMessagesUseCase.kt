package com.jmiranda.td_app.domain.usecase.websocket

import com.jmiranda.td_app.domain.model.WebSocketMessage
import com.jmiranda.td_app.domain.repository.WebSocketRepository
import kotlinx.coroutines.flow.Flow

class ObserveMessagesUseCase(
    private val webSocketRepository: WebSocketRepository
) {
    operator fun invoke(): Flow<WebSocketMessage.Message> {
        return webSocketRepository.messages
    }
}