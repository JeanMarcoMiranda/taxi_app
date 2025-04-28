package com.jmiranda.td_app.presentation.ui.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class DashboardViewModel : ViewModel() {
    private val _state = MutableStateFlow(DashboardState())
    val state: StateFlow<DashboardState> = _state

    fun handleIntent(intent: DashboardIntent) {
        viewModelScope.launch {
            when (intent) {
                is DashboardIntent.GoOnline -> {
                    _state.value = _state.value.copy(isConnected = true)
                }
                is DashboardIntent.GoOffline -> {
                    _state.value = _state.value.copy(isConnected = false)
                }
            }
        }
    }
}