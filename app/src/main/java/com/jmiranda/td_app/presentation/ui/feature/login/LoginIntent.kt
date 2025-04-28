package com.jmiranda.td_app.presentation.ui.feature.login

// Intent
sealed interface LoginIntent {
    object InitializeConnection : LoginIntent
    data class UpdateUsername(val username: String) : LoginIntent
    data class UpdatePassword(val password: String) : LoginIntent
    object SubmitLogin : LoginIntent
    object RetryConnection : LoginIntent
}