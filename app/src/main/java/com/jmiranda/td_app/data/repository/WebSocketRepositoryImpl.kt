package com.jmiranda.td_app.data.repository

import com.jmiranda.td_app.data.source.remote.WebSocketDataSource
import com.jmiranda.td_app.domain.model.ConnectionState
import com.jmiranda.td_app.domain.model.User
import com.jmiranda.td_app.domain.model.WebSocketMessage
import com.jmiranda.td_app.domain.repository.WebSocketRepository
import kotlinx.coroutines.flow.Flow

class WebSocketRepositoryImpl(
    private val webSocketDataSource: WebSocketDataSource,
) : WebSocketRepository {
    // -- Global state
    override val currentUser: Flow<User?> = webSocketDataSource.currentUser
    override val isLoggedIn: Flow<Boolean> = webSocketDataSource.isLoggedIn
    override val authToken: Flow<String?> = webSocketDataSource.authToken

    // -- Websocket
    override val connectionState: Flow<ConnectionState> = webSocketDataSource.connectionState
    override val messages: Flow<WebSocketMessage.Message> = webSocketDataSource.messages

    override suspend fun connect() {
        webSocketDataSource.connect()
    }

    override suspend fun disconnect() {
        webSocketDataSource.disconnect()
    }

    override suspend fun sendMessage(message: WebSocketMessage.Message): Boolean {
        return webSocketDataSource.sendMessage(message)
    }

    override fun isConnected(): Boolean {
        return webSocketDataSource.isConnected()
    }

    override suspend fun logout(): Result<Unit> {
       return webSocketDataSource.logout()
    }
}