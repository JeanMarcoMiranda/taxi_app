package com.jmiranda.td_app.presentation.ui.feature.onboarding

import com.jmiranda.td_app.domain.model.ConnectionState

// Archivo: OnboardingUiState.kt
data class OnboardingUiState(
    val connectionState: ConnectionState = ConnectionState.Disconnected, // Estado actual de la conexión
    val errorMessage: String? = null, // Mensaje de error a mostrar, si lo hay
    val isButtonEnabled: Boolean = false, // Indica si el botón de "Continuar" está habilitado
    // Podríamos añadir aquí cualquier otro dato que la UI necesite
)