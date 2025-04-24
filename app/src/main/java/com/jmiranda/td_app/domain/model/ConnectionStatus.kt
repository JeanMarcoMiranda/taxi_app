package com.jmiranda.td_app.domain.model

sealed class ConnectionStatus {
    object Connecting : ConnectionStatus()
    object Connected : ConnectionStatus()
    data class Disconnected(val code: Short?, val reason: String?) : ConnectionStatus()
    data class Error(val cause: Throwable) : ConnectionStatus()
}

