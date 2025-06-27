package com.jmiranda.td_app.presentation.ui.feature.onboarding

import com.jmiranda.td_app.domain.model.ConnectionState

data class OnboardingUiState(
    val connectionState: ConnectionState = ConnectionState.Disconnected,
    val errorMessage: String? = null,
    val isButtonEnabled: Boolean = false,
    val isLoading: Boolean = false
)