package com.jmiranda.td_app.presentation.ui.feature.onboarding

// Archivo: OnboardingIntent.kt
sealed class OnboardingIntent {
    // Intent para iniciar la conexión cuando la pantalla se muestra por primera vez
    object InitializeConnection : OnboardingIntent()

    // Intent para reintentar la conexión
    object RetryConnection : OnboardingIntent()

    // Podríamos añadir más Intents si la pantalla tuviera más interacciones relevantes para el ViewModel
}