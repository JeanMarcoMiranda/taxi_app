package com.jmiranda.td_app.presentation.ui.feature.dashboard

data class DashboardState(
    val isConnected: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)
