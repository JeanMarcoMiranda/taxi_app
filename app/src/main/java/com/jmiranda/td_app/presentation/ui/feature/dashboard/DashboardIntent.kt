package com.jmiranda.td_app.presentation.ui.feature.dashboard

import android.content.Context

sealed class DashboardIntent {
    data class GoOnline(val userId: Int, val token: String) : DashboardIntent()
    data class GoOffline(val userId: Int, val token: String) : DashboardIntent()
    data class AcceptService(val serviceId: Int, val userId: Int, val token: String) : DashboardIntent()
    data class DeclineService(val serviceId: Int, val userId: Int, val token: String) : DashboardIntent()
    data class ArrivedToPickup(val userId: Int, val token: String) : DashboardIntent()
    data class ConfirmPickup(val userId: Int, val token: String) : DashboardIntent()
    data class CallToClient(val userId: Int, val token: String) : DashboardIntent()
    data class CopyDirectionToClipboard(val context: Context, val direction: String): DashboardIntent()
    data class CompleteService(val userId: Int, val token: String) : DashboardIntent()
}