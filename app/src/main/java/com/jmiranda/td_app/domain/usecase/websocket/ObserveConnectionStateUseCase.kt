package com.jmiranda.td_app.domain.usecase.websocket

import com.jmiranda.td_app.domain.model.ConnectionState
import com.jmiranda.td_app.domain.repository.WebSocketRepository
import kotlinx.coroutines.flow.Flow

open class ObserveConnectionStateUseCase(
    private val webSocketRepository: WebSocketRepository
) {
    open operator fun invoke(): Flow<ConnectionState> {
        return webSocketRepository.connectionState
    }
}