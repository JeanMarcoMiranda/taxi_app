package com.jmiranda.td_app.presentation.state.auth

import com.jmiranda.td_app.domain.model.User

data class AuthState(
    val isLoggedIn: Boolean = false,
    val isLoading: Boolean = false,
    val user: User? = null,
    val error: String? = null
)