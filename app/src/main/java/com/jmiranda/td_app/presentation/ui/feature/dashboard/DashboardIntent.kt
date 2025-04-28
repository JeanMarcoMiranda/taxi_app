package com.jmiranda.td_app.presentation.ui.feature.dashboard

sealed class DashboardIntent {
    object GoOnline : DashboardIntent()
    object GoOffline : DashboardIntent()
}