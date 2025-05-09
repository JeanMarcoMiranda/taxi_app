package com.jmiranda.td_app.presentation.ui.feature.dashboard

import com.jmiranda.td_app.domain.model.WebSocketMessage

data class DashboardState(
    val isConnected: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val userService: WebSocketMessage.UserService? = null,
    val serviceStage: String? = null
)
