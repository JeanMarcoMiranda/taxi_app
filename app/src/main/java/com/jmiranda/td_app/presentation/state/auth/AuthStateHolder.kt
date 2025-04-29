package com.jmiranda.td_app.presentation.state.auth

import kotlinx.coroutines.flow.StateFlow

interface AuthStateHolder {
    val authState: StateFlow<AuthState>

    suspend fun login(email: String, password: String)
    suspend fun logout()
    fun clearError()
}