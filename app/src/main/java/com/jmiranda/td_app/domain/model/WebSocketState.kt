package com.jmiranda.td_app.domain.model

sealed class WebSocketState {
    object Idle : WebSocketState() // Estado inicial, aún no se intenta conectar
    object Connecting : WebSocketState()
    object Connected : WebSocketState()
    object Reconnecting : WebSocketState()
    data class Error(val message: String, val cause: Throwable? = null) : WebSocketState()
    object Disconnected : WebSocketState() // Desconexión intencional o final
}