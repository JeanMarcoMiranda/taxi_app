package com.jmiranda.td_app.domain.usecase.websocket

import com.jmiranda.td_app.domain.model.ConnectionStatus
import com.jmiranda.td_app.domain.repository.WebSocketRepository
import kotlinx.coroutines.flow.Flow

class ObserveWebSocketStatusUseCase(private val repository: WebSocketRepository) {
    operator fun invoke(): Flow<ConnectionStatus> {
        return repository.observeConnectionStatus()
    }
}