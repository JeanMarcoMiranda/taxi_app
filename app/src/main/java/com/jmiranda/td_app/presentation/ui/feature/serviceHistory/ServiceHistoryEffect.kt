package com.jmiranda.td_app.presentation.ui.feature.serviceHistory

sealed class ServiceHistoryEffect {
    data class ShowToast(val message: String) : ServiceHistoryEffect()
    data class ShowErrorToast(val message: String) : ServiceHistoryEffect()
}