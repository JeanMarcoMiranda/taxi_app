package com.jmiranda.td_app.presentation.ui.feature.dashboard

import com.jmiranda.td_app.domain.model.WebSocketMessage

sealed class DashboardEffect {
    data class ShowToast(val message: String) : DashboardEffect()
    data class ShowErrorToast(val message: String) : DashboardEffect()
    data class ShowServiceBottomSheet(val userService: WebSocketMessage.UserService) : DashboardEffect()
    data class ShowConfirmationDialog(val action: String, val onConfirm: () -> Unit) : DashboardEffect()
    data class ActionConfirmed(val message: String) : DashboardEffect()
    object NavigateToOnboarding : DashboardEffect()
}