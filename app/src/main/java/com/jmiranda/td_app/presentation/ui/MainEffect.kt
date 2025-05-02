package com.jmiranda.td_app.presentation.ui

sealed class MainEffect {
    data class ShowToast(val message: String) : MainEffect()
    data class ShowError(val message: String) : MainEffect()
}