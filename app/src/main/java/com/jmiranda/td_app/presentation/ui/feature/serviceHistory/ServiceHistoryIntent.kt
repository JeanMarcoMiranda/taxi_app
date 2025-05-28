package com.jmiranda.td_app.presentation.ui.feature.serviceHistory

sealed class ServiceHistoryIntent {
    data class RefreshServiceHistory(val userId: Int, val token: String) : ServiceHistoryIntent()
}