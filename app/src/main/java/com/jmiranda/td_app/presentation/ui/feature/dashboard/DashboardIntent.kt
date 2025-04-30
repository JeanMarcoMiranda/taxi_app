package com.jmiranda.td_app.presentation.ui.feature.dashboard

sealed class DashboardIntent {
    data class GoOnline(val userId: Int, val token: String) : DashboardIntent()
    data class GoOffline(val userId: Int, val token: String) : DashboardIntent()
}