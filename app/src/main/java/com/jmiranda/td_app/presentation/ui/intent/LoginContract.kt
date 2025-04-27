package com.jmiranda.td_app.presentation.ui.intent

import com.jmiranda.td_app.domain.model.User

// General the login view
data class LoginViewState(
    val username: String = "",
    val password: String = "",
    val status: LoginStatus = LoginStatus.Idle,
    val message: String? = null,
    val isPasswordVisible: Boolean = false
)

enum class LoginStatus {
    Idle,              // Estado inicial o reiniciado
    Connecting,        // Conectando al WebSocket
    Connected,         // Conectado, pero no autenticado
    Authenticating,    // Enviando credenciales
    Success,           // Autenticado con éxito
    Error              // Error (conexión o autenticación)
}

// User Intents on or view
sealed class LoginIntent {
    data class UpdateUsername(val username: String) : LoginIntent()
    data class UpdatePassword(val password: String) : LoginIntent()
    object TogglePasswordVisibility : LoginIntent()
    object SubmitLogin : LoginIntent()
    object ResetStatus : LoginIntent() // Para limpiar errores
}

sealed class LoginEffect {
    object NavigateToDashboard : LoginEffect()
    data class ShowToast(val message: String) : LoginEffect()
}