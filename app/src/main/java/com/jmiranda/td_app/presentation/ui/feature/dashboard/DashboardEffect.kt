package com.jmiranda.td_app.presentation.ui.feature.dashboard

sealed class DashboardEffect {
    data class ShowToast(val message: String) : DashboardEffect()
    data class ShowErrorToast(val message: String) : DashboardEffect()
}