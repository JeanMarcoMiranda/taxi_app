package com.jmiranda.td_app.domain.model

sealed class ConnectionState {
    object Connecting : ConnectionState()
    object Connected : ConnectionState()
    object Reconnecting : ConnectionState()
    object Disconnected : ConnectionState()
    data class Error(val message: String, val throwable: Throwable? = null) : ConnectionState()
}

