package com.jmiranda.td_app.presentation.ui.feature.login

import com.jmiranda.td_app.domain.model.ConnectionState

// State
data class LoginViewState(
    val connectionState: ConnectionState = ConnectionState.Disconnected,
    val username: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isLoginButtonEnabled: Boolean = false
)
