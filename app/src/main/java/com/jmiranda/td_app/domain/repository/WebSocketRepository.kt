package com.jmiranda.td_app.domain.repository

import com.jmiranda.td_app.data.provider.TokenProvider
import com.jmiranda.td_app.domain.model.ConnectionState
import com.jmiranda.td_app.domain.model.User
import com.jmiranda.td_app.domain.model.WebSocketMessage
import kotlinx.coroutines.flow.Flow

interface WebSocketRepository {
    // User state global variables
    val currentUser: Flow<User?>
    val isLoggedIn: Flow<Boolean>
    val authToken: Flow<String?>

    // Connection state as an observable flow
    val connectionState: Flow<ConnectionState>

    // Messages received from the server
    val messages: Flow<WebSocketMessage.Message>

    // Connect/disconnect methods
    suspend fun connect()
    suspend fun disconnect()

    // Send message to the server
    suspend fun sendMessage(message: WebSocketMessage.Message): Boolean

    // Method to check if connection is active
    fun isConnected(): Boolean

    // Logout method to erase global state
    suspend fun logout(): Result<Unit>
}