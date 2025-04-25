package com.jmiranda.td_app.domain.repository

import com.jmiranda.td_app.domain.model.ConnectionStatus
import com.jmiranda.td_app.domain.model.LoginRequestPayload
import com.jmiranda.td_app.domain.model.Message
import kotlinx.coroutines.flow.Flow

interface WebSocketRepository {
    fun connect(url: String)
    fun disconnect()
    // Método para enviar mensajes generales (quizás renombrar a sendTextMessage) -- POSIBLE BORRAR
    suspend fun sendMessage(message: String)

    // Nuevo método para enviar el payload de login
    suspend fun sendLoginMessage(loginPayload: LoginRequestPayload)

    // Expone los mensajes y el estado como Flows
    fun observeMessages(): Flow<Message>
    fun observeConnectionStatus(): Flow<ConnectionStatus>

    fun isConnected(): Boolean // Método síncrono simple para verificar el estado actual
}