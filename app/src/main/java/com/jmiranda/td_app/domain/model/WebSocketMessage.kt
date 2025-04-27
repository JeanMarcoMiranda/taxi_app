package com.jmiranda.td_app.domain.model

import kotlinx.serialization.Serializable

sealed class WebSocketMessage {
    @Serializable // Necesitarás anotaciones de serialización si usas kotlinx.serialization
    data class LocationUpdate(val latitude: Double, val longitude: Double) : WebSocketMessage()

    @Serializable
    data class AuthRequest(val token: String) : WebSocketMessage()

    @Serializable
    data class AuthResponse(val success: Boolean, val message: String? = null) : WebSocketMessage()

    @Serializable
    data class ErrorMessage(val code: Int, val description: String) : WebSocketMessage()

    // Añade más tipos de mensajes según tu protocolo
}