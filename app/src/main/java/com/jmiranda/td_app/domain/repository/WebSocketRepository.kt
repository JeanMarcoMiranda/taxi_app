package com.jmiranda.td_app.domain.repository

import com.jmiranda.td_app.domain.model.ConnectionStatus
import com.jmiranda.td_app.domain.model.Message
import kotlinx.coroutines.flow.Flow

interface WebSocketRepository {
    fun connect(url: String)
    fun disconnect()
    suspend fun sendMessage(message: String)

    // Expone los mensajes y el estado como Flows
    fun observeMessages(): Flow<Message>
    fun observeConnectionStatus(): Flow<ConnectionStatus>

    fun isConnected(): Boolean // Método síncrono simple para verificar el estado actual
}