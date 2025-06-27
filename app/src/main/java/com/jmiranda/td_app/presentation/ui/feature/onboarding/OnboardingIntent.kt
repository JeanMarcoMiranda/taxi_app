package com.jmiranda.td_app.presentation.ui.feature.onboarding

// Archivo: OnboardingIntent.kt
sealed class OnboardingIntent {
    object InitializeConnection : OnboardingIntent()
    object RetryConnection : OnboardingIntent()
    data class Continue(val token: String?) : OnboardingIntent()
}