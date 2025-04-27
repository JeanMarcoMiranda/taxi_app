package com.jmiranda.td_app.presentation.ui.intent

import com.jmiranda.td_app.domain.model.User

// General the login view
data class LoginViewState(
    val username: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val connectionInProgress: Boolean = false,
    val connectionMessage: String? = null,
    val error: String? = null,
    val isPasswordVisible: Boolean = false,
    val waitingForLoginResponse: Boolean = false
)

// User Intents on or view
sealed class LoginIntent {
    data class UpdateUsername(val username: String) : LoginIntent()
    data class UpdatePassword(val password: String) : LoginIntent()
    object TogglePasswordVisibility : LoginIntent()
    object SubmitLogin : LoginIntent()
    object ConnectionEstablished : LoginIntent()
    data class ConnectionFailed(val reason: String) : LoginIntent()
}

sealed class LoginEffect {
    object NavigateToDashboard : LoginEffect()
    data class ShowToast(val message: String) : LoginEffect()
}