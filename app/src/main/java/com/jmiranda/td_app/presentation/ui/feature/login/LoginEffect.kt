package com.jmiranda.td_app.presentation.ui.feature.login

// Effect
//sealed interface LoginEffect {
//    object NavigateToDashboard : LoginEffect
//    data class ShowErrorToast(val message: String) : LoginEffect
//}

sealed class LoginEffect {
    object NavigateToDashboard : LoginEffect()
    data class ShowErrorToast(val message: String) : LoginEffect()
    data class ShowToast(val message: String) : LoginEffect()
}